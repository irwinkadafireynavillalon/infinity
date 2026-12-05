import json
import os
import urllib.error
import urllib.request
import uuid
from pathlib import Path
from fastapi import FastAPI, Header, HTTPException, Request
from pydantic import BaseModel, Field
from fastapi.responses import HTMLResponse

app = FastAPI(title="Infinity MCP Catalog", version="1.0.0")

MCP_URL = os.getenv("TERMUX_MCP_URL", "http://127.0.0.1:8080/mcp")
MODULOS_DIR = Path(__file__).resolve().parent.parent

class ToolCallRequest(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    arguments: dict = {}
    confirm: bool = False


def _get_local_mcp_token() -> str:
    token = os.getenv("TERMUX_MCP_TOKEN", "").strip()
    if token:
        return token
    env_file = Path.home() / ".env"
    if env_file.exists():
        for line in env_file.read_text(encoding="utf-8", errors="ignore").splitlines():
            if line.startswith("TERMUX_MCP_TOKEN="):
                return line.split("=", 1)[1].strip().strip('"').strip("'")
    return ""


def _requires_confirmation(tool: dict) -> bool:
    annotations = tool.get("annotations", {}) if isinstance(tool, dict) else {}
    # Solo una anotación explícita readOnlyHint=true se considera lectura.
    return not (isinstance(annotations, dict) and annotations.get("readOnlyHint") is True)


def _mcp_rpc(method: str, params: dict) -> dict:
    payload = json.dumps({"jsonrpc": "2.0", "id": str(uuid.uuid4()), "method": method, "params": params}).encode("utf-8")
    headers = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
    token = _get_local_mcp_token()
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(MCP_URL, data=payload, headers=headers, method="POST")
    with urllib.request.urlopen(req, timeout=8) as response:
        raw = response.read().decode("utf-8", "replace")
        content_type = response.headers.get("Content-Type", "")
    if "text/event-stream" in content_type:
        data_lines = [line[5:].strip() for line in raw.splitlines() if line.startswith("data:")]
        if not data_lines:
            raise RuntimeError("La respuesta SSE de MCP no contiene datos JSON.")
        raw = data_lines[-1]
    data = json.loads(raw)
    if data.get("error"):
        raise RuntimeError(data["error"].get("message", "Error RPC de MCP"))
    return data.get("result", {})


def _fetch_termux_mcp_tools() -> list[dict]:
    try:
        result = _mcp_rpc("tools/list", {})
        items = result.get("tools", [])
        return [{
            "name": item.get("name", ""),
            "origin": "termux",
            "active": True,
            "requires_confirmation": _requires_confirmation(item),
            "description": item.get("description", ""),
            "input_schema": item.get("inputSchema", {}),
            "annotations": item.get("annotations", {}),
            "callable": True,
        } for item in items if isinstance(item, dict) and item.get("name")]
    except Exception:
        return []


def _call_termux_mcp_tool(name: str, arguments: dict) -> dict:
    return _mcp_rpc("tools/call", {"name": name, "arguments": arguments})

def _get_infinity_tools() -> list[dict]:
    items = [
        {"name": "media_generate_image", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Generar imagen local (4447)"},
        {"name": "media_local_stable_diffusion", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Generar o editar imágenes con Stable Diffusion local si está disponible (4447)"},
        {"name": "media_provider_status", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Consultar disponibilidad de Gemini, OpenAI, Stable Diffusion y Veo (4447)"},
        {"name": "media_edit_image", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Editar imagen local sin tocar original (4447)"},
        {"name": "media_analyze_image", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Analizar imagen local (4447)"},
        {"name": "media_generate_video", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Generar video procedural local (4447)"},
        {"name": "media_edit_video", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Editar video local (4447)"},
        {"name": "memory_search", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Buscar en memoria interna de Infinity (4445)"},
        {"name": "memory_add", "origin": "Infinity", "active": True, "requires_confirmation": True, "description": "Guardar nota en memoria interna de Infinity (4445)"},
        {"name": "files_browse", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Explorar carpetas permitidas (4450)"},
        {"name": "files_read", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Leer vista previa de archivos de texto (4450)"},
        {"name": "security_audit", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Consultar auditoría y estado de servicios (4448)"},
        {"name": "system_list_tasks", "origin": "Infinity", "active": True, "requires_confirmation": False, "description": "Consultar automatizaciones disponibles (4449)"},
        {"name": "system_run_task", "origin": "Infinity", "active": True, "requires_confirmation": True, "description": "Ejecutar una automatización de Infinity (4449)"},
        {"name": "inference_load_model", "origin": "Infinity", "active": True, "requires_confirmation": True, "description": "Cargar un modelo local en el motor de inferencia (4444)"},
    ]
    skills_dir = MODULOS_DIR / "Infinity" / "skills"
    if skills_dir.exists():
        for p in sorted(skills_dir.glob("*.py")):
            if p.name.startswith("_"):
                continue
            items.append({
                "name": f"skill_{p.stem}",
                "origin": "Infinity",
                "active": True,
                "requires_confirmation": _requires_confirmation(p.stem),
                "description": f"Skill local: {p.stem}",
            })
    return items


@app.get("/health")
def health():
    return {"status": "ok", "service": "mcp_catalog", "port": 4451}


@app.get("/api/catalog")
def get_catalog():
    seen = set()
    merged = []
    for item in _fetch_termux_mcp_tools() + _get_infinity_tools():
        key = item["name"].strip().lower()
        if key and key not in seen:
            seen.add(key)
            merged.append(item)
    return {"tools": merged, "total": len(merged)}


@app.get("/", response_class=HTMLResponse)
def catalog_page():
    return """<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8">
<title>Infinity · Catálogo MCP (4451)</title>
<style>
  body { font-family: system-ui, sans-serif; background: #0f1115; color: #e6edf3; margin: 24px; }
  h1 { font-size: 1.3rem; margin-bottom: 12px; }
  table { width: 100%; border-collapse: collapse; background: #161b22; border-radius: 8px; overflow: hidden; }
  th, td { padding: 10px 12px; border-bottom: 1px solid #262c36; text-align: left; font-size: 0.92rem; }
  th { background: #1f2630; color: #9fb1c6; }
  .badge { padding: 2px 8px; border-radius: 999px; font-size: 0.8rem; }
  .termux { background: #1f3a5f; color: #79c0ff; }
  .Infinity { background: #2d1f4e; color: #d2a8ff; }
  .on { color: #3fb950; font-weight: 600; }
  .off { color: #f85149; font-weight: 600; }
</style>
</head>
<body>
<nav style="display:flex;flex-wrap:wrap;gap:8px;margin:14px 0;"><a href="http://127.0.0.1:4445/">✦ Chat Infinity</a><a href="http://127.0.0.1:4442/">🔧 Taller</a><a href="http://127.0.0.1:4443/">📱 Studio</a><a href="http://127.0.0.1:4447/">🎨 Media</a></nav>
  <h1>Catálogo Único MCP · Skills &amp; Tools (4451)</h1>
  <table>
    <thead><tr><th>Nombre</th><th>Origen</th><th>Estado</th></tr></thead>
    <tbody id="rows"><tr><td colspan="3">Cargando...</td></tr></tbody>
  </table>
<script>
fetch('/api/catalog').then(r => r.json()).then(d => {
  const tb = document.getElementById('rows');
  tb.innerHTML = (d.tools || []).map(t => `
    <tr>
      <td>${t.name}</td>
      <td><span class="badge ${t.origin}">${t.origin}</span></td>
      <td class="${t.active ? 'on' : 'off'}">${t.active ? 'Activa' : 'Inactiva'}</td>
    </tr>`).join('') || '<tr><td colspan="3">Sin herramientas</td></tr>';
});
</script>
<script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="mcp";s.dataset.label="MCP · Skills · Tools";document.head.appendChild(s)})();</script>
</body>
</html>"""
