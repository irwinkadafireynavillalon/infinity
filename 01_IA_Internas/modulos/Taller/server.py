import os
import shutil
from pathlib import Path
from fastapi import FastAPI
from fastapi.responses import HTMLResponse
from pydantic import BaseModel

app = FastAPI(title="Infinity Taller")

TALLER_TOOLS = ["adb", "fastboot", "python", "curl", "git", "ffmpeg"]
TOOLS_DIR = Path(__file__).resolve().parent / "tools"


class DeviceRequest(BaseModel):
    device_id: str = "auto"
    action: str = "info"


@app.get("/", response_class=HTMLResponse)
def home():
    tools_status = "".join(
        f"<li><span>{t}</span><span class='badge'>{'Disponible' if shutil.which(t) else 'No instalado'}</span></li>"
        for t in TALLER_TOOLS
    )
    scripts = list(TOOLS_DIR.glob("*")) if TOOLS_DIR.exists() else []
    return f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8"><title>Infinity Taller (4442)</title>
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
  <h1>Infinity Taller — Reparación, ADB &amp; Fastboot (Puerto 4442)</h1>
  <p>Modo actual: <strong>{os.getenv("KDF_AI_MODE", "offline")}</strong> | Scripts en carpeta tools: <strong>{len(scripts)}</strong></p>
  <h3>Herramientas de reparación detectadas en este dispositivo:</h3>
  <ul>{tools_status}</ul>
  <a class="btn" href="http://localhost:4445">← Volver al Chatbot Infinity (4445)</a>
  <a class="btn" style="background:#c0c0c0" href="http://localhost:4443">Ir a Studio (4443)</a>
</div>
</body></html>"""


@app.get("/tools")
def list_tools():
    return {t: bool(shutil.which(t)) for t in TALLER_TOOLS}


@app.post("/flash-device")
async def flash_device(req: DeviceRequest):
    return {"status": "ready", "device_id": req.device_id, "action": req.action}


@app.get("/health")
def health():
    return {"status": "ok", "mode": os.getenv("KDF_AI_MODE", "offline")}
