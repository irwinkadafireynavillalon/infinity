#!/usr/bin/env python3
"""
KDF AI Photo Enhancer & Gemini Studio v6.0 — Servidor HTTP Local (127.0.0.1:8460)
=================================================================================
"""

import os
import json
import base64
import uuid
from pathlib import Path
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs

from engine.media_engine import (
    MAX_MEDIA_FILES,
    text_to_image,
    text_to_video,
    edit_images_from_media,
    create_video_from_media,
    extend_existing_video,
    generate_sequential_character_scenes,
    save_direct_reference,
    chat_assistant_process,
    enhance_prompt_with_ai,
    load_api_keys,
    save_api_keys,
    get_output_dir,
)

HOST = "127.0.0.1"
PORT = int(os.getenv("KDF_MEDIA_PORT", "8460"))
UPLOAD_DIR = Path("/data/data/com.termux/files/usr/tmp/kdf_media_uploads")
UPLOAD_DIR.mkdir(parents=True, exist_ok=True)


class MediaStudioHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        pass

    def _send_json(self, data: dict, status: int = 200):
        raw = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()
        self.wfile.write(raw)

    def do_OPTIONS(self):
        self._send_json({"ok": True})

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path == "/api/status":
            keys = load_api_keys()
            self._send_json({
                "ok": True,
                "service": "KDF-AI-PhotoEnhancer-Gemini-v6",
                "max_files": MAX_MEDIA_FILES,
                "output_dir": str(get_output_dir()),
                "configured_apis": {
                    k: bool(v and len(str(v)) > 4)
                    for k, v in keys.items()
                },
            })
            return

        if parsed.path == "/api/file":
            qs = parse_qs(parsed.query)
            file_path = qs.get("path", [""])[0]
            p = Path(file_path)
            if not p.exists() or not p.is_file():
                self._send_json({"ok": False, "error": "Archivo no encontrado"}, 404)
                return
            mime = "application/octet-stream"
            suf = p.suffix.lower()
            if suf == ".png":
                mime = "image/png"
            elif suf in (".jpg", ".jpeg"):
                mime = "image/jpeg"
            elif suf == ".mp4":
                mime = "video/mp4"
            data = p.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", mime)
            self.send_header("Content-Length", str(len(data)))
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()
            self.wfile.write(data)
            return

        self._send_json({"ok": True, "message": "KDF AI Photo Enhancer & Gemini Studio v6.0 activa en 127.0.0.1:8460"})

    def _extract_uploaded_files(self, payload: dict) -> list:
        limit = MAX_MEDIA_FILES or 50
        files_list = list(payload.get("files", []))
        b64_files = payload.get("b64_files", [])
        if b64_files:
            for item in b64_files[:limit]:
                name = item.get("name", f"upload_{uuid.uuid4().hex[:6]}.png")
                safe_name = f"{uuid.uuid4().hex[:6]}_{Path(name).name}"
                dest = UPLOAD_DIR / safe_name
                raw_b64 = item.get("data", "")
                if "," in raw_b64:
                    raw_b64 = raw_b64.split(",", 1)[1]
                dest.write_bytes(base64.b64decode(raw_b64))
                files_list.append(str(dest))
        return files_list[:limit]

    def do_POST(self):
        parsed = urlparse(self.path)
        length = int(self.headers.get("Content-Length", "0"))
        body_raw = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
        try:
            payload = json.loads(body_raw)
        except Exception as e:
            self._send_json({"ok": False, "error": f"JSON inválido: {e}"}, 400)
            return

        try:
            if parsed.path == "/api/enhance-prompt":
                prompt = payload.get("prompt", "")
                mode = payload.get("mode", "auto")
                enhanced = enhance_prompt_with_ai(prompt, mode=mode)
                self._send_json({"ok": True, "prompt": prompt, "enhanced_prompt": enhanced})
                return

            if parsed.path == "/api/save-reference":
                files_list = self._extract_uploaded_files(payload)
                tag = payload.get("tag", "@sujeto")
                if not files_list:
                    self._send_json({"ok": False, "error": "No se envió archivo de referencia"}, 400)
                    return
                res = save_direct_reference(tag, files_list[0])
                self._send_json(res, 200 if res.get("ok") else 400)
                return

            if parsed.path == "/api/config-keys":
                saved_path = save_api_keys(payload.get("keys", {}))
                self._send_json({"ok": True, "config_path": str(saved_path)})
                return

            if parsed.path == "/api/chat":
                files_list = self._extract_uploaded_files(payload)
                message = payload.get("message") or payload.get("prompt") or ""
                aspect_ratio = payload.get("aspect_ratio", "16:9")
                tool_hint = payload.get("tool_hint", "auto")
                res = chat_assistant_process(
                    message=message,
                    files=files_list,
                    aspect_ratio=aspect_ratio,
                    tool_hint=tool_hint,
                )
                self._send_json(res, 200 if res.get("ok") else 400)
                return

            if parsed.path == "/api/edit-media":
                files_list = self._extract_uploaded_files(payload)
                prompt = payload.get("prompt", "")
                remove_prompt = payload.get("remove_prompt", "")
                add_prompt = payload.get("add_prompt", "")
                engine_mode = payload.get("engine_mode", "auto")
                aspect_ratio = payload.get("aspect_ratio", "16:9")
                effect = payload.get("effect") or payload.get("ai_mode") or "ai_edit"
                title_text = payload.get("title_text", "")
                duration_per_clip = float(payload.get("duration_per_clip", 3.5))
                speed = float(payload.get("speed", 1.0))
                collage_mode = payload.get("collage_mode", None)
                action = payload.get("action", "edit_images")

                if action in ("media_to_video", "create_video"):
                    res = create_video_from_media(
                        files=files_list,
                        prompt=prompt,
                        remove_prompt=remove_prompt,
                        add_prompt=add_prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        duration_per_clip=duration_per_clip,
                        speed=speed,
                        title_text=title_text,
                    )
                elif action == "extend_video":
                    res = extend_existing_video(
                        video_file=files_list[0] if files_list else "",
                        extension_prompt=prompt,
                        extra_seconds=duration_per_clip,
                        aspect_ratio=aspect_ratio,
                    )
                else:
                    res = edit_images_from_media(
                        files=files_list,
                        prompt=prompt,
                        remove_prompt=remove_prompt,
                        add_prompt=add_prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        collage_mode=collage_mode,
                        title_text=title_text,
                    )
                if isinstance(res, dict):
                    res["saved_output_dir"] = str(get_output_dir())
                self._send_json(res, 200 if res.get("ok") else 400)
                return

            if parsed.path == "/api/process":
                action = payload.get("action", "chat")
                prompt = payload.get("prompt", "")
                remove_prompt = payload.get("remove_prompt", "")
                add_prompt = payload.get("add_prompt", "")
                engine_mode = payload.get("engine_mode", "auto")
                aspect_ratio = payload.get("aspect_ratio", "16:9")
                effect = payload.get("effect") or payload.get("ai_mode") or "ai_edit"
                title_text = payload.get("title_text", "")
                duration_per_clip = float(payload.get("duration_per_clip", 3.5))
                speed = float(payload.get("speed", 1.0))
                collage_mode = payload.get("collage_mode", None)
                files_list = self._extract_uploaded_files(payload)

                if action == "chat":
                    res = chat_assistant_process(
                        message=prompt,
                        files=files_list,
                        aspect_ratio=aspect_ratio,
                        tool_hint=effect,
                    )
                elif action == "extend_video":
                    res = extend_existing_video(
                        video_file=files_list[0] if files_list else "",
                        extension_prompt=prompt,
                        extra_seconds=duration_per_clip,
                        aspect_ratio=aspect_ratio,
                    )
                elif action == "sequential_character":
                    scenes = payload.get("scenes") or [s.strip() for s in prompt.split("|") if s.strip()]
                    res = generate_sequential_character_scenes(
                        reference_file=files_list[0] if files_list else "",
                        scene_prompts=scenes or [prompt],
                        aspect_ratio=aspect_ratio,
                    )
                elif action == "text_to_image":
                    res = text_to_image(
                        prompt=prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        title_text=title_text,
                    )
                elif action == "text_to_video":
                    res = text_to_video(
                        prompt=prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        scenes_count=int(payload.get("scenes_count", 3)),
                        duration_per_scene=duration_per_clip,
                        title_text=title_text,
                    )
                elif action == "edit_images":
                    res = edit_images_from_media(
                        files=files_list,
                        prompt=prompt,
                        remove_prompt=remove_prompt,
                        add_prompt=add_prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        collage_mode=collage_mode,
                        title_text=title_text,
                    )
                elif action == "media_to_video":
                    res = create_video_from_media(
                        files=files_list,
                        prompt=prompt,
                        remove_prompt=remove_prompt,
                        add_prompt=add_prompt,
                        engine_mode=engine_mode,
                        aspect_ratio=aspect_ratio,
                        effect=effect,
                        duration_per_clip=duration_per_clip,
                        speed=speed,
                        title_text=title_text,
                    )
                else:
                    res = {"ok": False, "error": f"Acción desconocida: {action}"}

                self._send_json(res, 200 if res.get("ok") else 400)
                return

            self._send_json({"ok": False, "error": "Ruta no encontrada"}, 404)
        except Exception as e:
            self._send_json({"ok": False, "error": str(e)}, 500)


def run_server():
    try:
        server = HTTPServer((HOST, PORT), MediaStudioHandler)
    except OSError:
        print(f"[✓] Puerto {PORT} ya en uso; respetando servicio activo.")
        return
    print(f"[⚡] KDF AI Photo Enhancer & Gemini Studio v6.0 escuchando en http://{HOST}:{PORT}")
    server.serve_forever()


if __name__ == "__main__":
    run_server()
