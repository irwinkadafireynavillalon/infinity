import os
import shutil
from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

app = FastAPI(title="Infinity Studio")

STUDIO_TOOLS = ["javac", "kotlinc", "adb", "antigravity-cli", "gemini", "copilot", "claude", "git"]


class AndroidAppRequest(BaseModel):
    name: str
    package: str = "com.infinity.app"
    kotlin_code: str | None = None
    java_code: str | None = None


@app.get("/", response_class=HTMLResponse)
def home():
    tools_status = "".join(
        f"<li><span>{t}</span><span class='badge'>{'Disponible' if shutil.which(t) else 'No instalado'}</span></li>"
        for t in STUDIO_TOOLS
    )
    return f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8"><title>Infinity Studio (4443)</title>
<style>
body{{background:linear-gradient(135deg,#1d002b,#3a0057);color:#f0f0f0;font-family:Arial,sans-serif;margin:0;padding:24px;}}
.card{{max-width:780px;margin:auto;background:#260038;border:2px solid #ffd700;border-radius:14px;padding:24px;box-shadow:0 0 20px rgba(255,215,0,.35);}}
h1{{color:#ffd700;margin-top:0;}}
ul{{list-style:none;padding:0;}}
li{{display:flex;justify-content:space-between;padding:8px 12px;margin:6px 0;background:#180024;border:1px solid #c0c0c0;border-radius:8px;}}
.badge{{color:#ffd700;font-weight:bold;}}
.btn{{display:inline-block;margin-top:14px;padding:10px 16px;background:#ffd700;color:#260038;text-decoration:none;border-radius:8px;font-weight:bold;}}
</style>
</head>
<body>
<div class="card"><nav style="display:flex;flex-wrap:wrap;gap:8px;margin:12px 0 18px;"><a class="btn" href="http://127.0.0.1:4445/">✦ Chat Infinity</a><a class="btn" href="http://127.0.0.1:4442/">🔧 Taller</a><a class="btn" href="http://127.0.0.1:4443/">📱 Studio</a><a class="btn" href="http://127.0.0.1:4447/">🎨 Media</a><a class="btn" href="http://127.0.0.1:4451/">🔌 MCP</a><a class="btn" href="http://127.0.0.1:3333/">🛍️ Servidor</a></nav>
  <h1>Infinity Studio — Desarrollo Android &amp; CLIs (Puerto 4443)</h1>
  <p>Modo actual: <strong>{os.getenv("KDF_AI_MODE", "offline")}</strong></p>
  <h3>Herramientas detectadas en este dispositivo:</h3>
  <ul>{tools_status}</ul>
  <a class="btn" href="http://localhost:4445">← Volver al Chatbot Infinity (4445)</a>
  <a class="btn" style="background:#c0c0c0" href="http://localhost:4442">Ir a Taller (4442)</a>
</div>
</body></html>"""


@app.get("/tools")
def list_tools():
    return {t: bool(shutil.which(t)) for t in STUDIO_TOOLS}


@app.post("/create-android-app")
async def create_app(req: AndroidAppRequest):
    return {
        "status": "ok",
        "message": f"Proyecto '{req.name}' ({req.package}) preparado en Studio.",
        "mode": os.getenv("KDF_AI_MODE", "offline"),
    }


@app.get("/health")
def health():
    return {"status": "ok", "mode": os.getenv("KDF_AI_MODE", "offline")}
