import json
import os
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

try:
    from fastapi import FastAPI, HTTPException
    from pydantic import BaseModel

    app = FastAPI(title="LLaMA Placeholder Server (4444)")

    class ChatRequest(BaseModel):
        model: str | None = None
        messages: list

    @app.get("/health")
    def health():
        return {"status": "ok", "mode": "placeholder", "port": 4444}

    @app.get("/v1/models")
    def models():
        m = os.getenv("LLAMA_MODEL", "")
        return {"data": [{"id": Path(m).name}] if m else []}

    @app.post("/v1/chat/completions")
    async def chat(req: ChatRequest):
        if not req.messages:
            raise HTTPException(status_code=400, detail="No messages provided")
        last = req.messages[-1].get("content", "")
        return {"choices": [{"message": {"role": "assistant", "content": f"Echo: {last}"}}]}
except ImportError:
    app = None


class _FallbackHandler(BaseHTTPRequestHandler):
    def _send(self, code: int, body: dict):
        raw = json.dumps(body, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path == "/health":
            self._send(200, {"status": "ok", "mode": "stdlib-placeholder", "port": 4444})
        elif self.path == "/v1/models":
            m = os.getenv("LLAMA_MODEL", "")
            self._send(200, {"data": [{"id": Path(m).name}] if m else []})
        else:
            self._send(404, {"error": "not found"})

    def do_POST(self):
        if self.path == "/v1/chat/completions":
            length = int(self.headers.get("Content-Length", "0") or 0)
            data = json.loads(self.rfile.read(length).decode("utf-8") or "{}")
            msgs = data.get("messages") or []
            if not msgs:
                self._send(400, {"detail": "No messages provided"})
                return
            last = msgs[-1].get("content", "")
            self._send(200, {"choices": [{"message": {"role": "assistant", "content": f"Echo: {last}"}}]})
        else:
            self._send(404, {"error": "not found"})

    def log_message(self, format, *args):
        return


if __name__ == "__main__":
    if app is not None:
        try:
            import uvicorn

            uvicorn.run(app, host="127.0.0.1", port=4444)
        except ImportError:
            HTTPServer(("127.0.0.1", 4444), _FallbackHandler).serve_forever()
    else:
        HTTPServer(("127.0.0.1", 4444), _FallbackHandler).serve_forever()
