import json
import os
import urllib.error
import urllib.request
import uuid
from pathlib import Path
from fastapi import FastAPI, Header, HTTPException, Request
from pydantic import BaseModel, Field
from fastapi.responses import HTMLResponse

from modulos.Infinity.agent_runtime import AgentToolRuntime

app = FastAPI(title="Infinity MCP Catalog", version="1.0.0")

MCP_URL = os.getenv("TERMUX_MCP_URL", "http://127.0.0.1:8080/mcp")
MODULOS_DIR = Path(__file__).resolve().parent.parent

class ToolCallRequest(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    origin: str = Field(default="termux", max_length=20)
    arguments: dict = Field(default_factory=dict)
    confirm: bool = False


_AGENT_RUNTIME: AgentToolRuntime | None = None
_LOCAL_CONFIRMATION_TOOLS = {
    "offline.cache_file",
    "studio.create_android_app", "studio.build_android_app", "studio.write_project_file",
    "media.generate_image", "media.edit_image", "media.generate_video", "media.edit_video",
    "estudios.create_session", "estudios.add_note", "estudios.complete_session", "estudios.add_rule",
}


def _agent_runtime() -> AgentToolRuntime:
    global _AGENT_RUNTIME
    if _AGENT_RUNTIME is None:
        _AGENT_RUNTIME = AgentToolRuntime()
    return _AGENT_RUNTIME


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
    runtime = _agent_runtime()
    service_by_module = {
        "Studio": "studio", "Taller": "taller", "Media": "media",
        "Seguridad": "security", "Sistema": "system", "Archivos": "files",
        "Memoria": "memory", "Estudios": "estudios", "Inferencia": "inference",
        "Terminal": "terminal", "Portal": "portal",
        "Voz": "infinity", "Infinity": "infinity",
    }
    items = []
    for tool in runtime.list_tools():
        name = tool["name"]
        # La tarea autónoma necesita un modelo local operativo. No se anuncia
        # como invocable desde MCP mientras ese backend no esté configurado.
        if name == "agent.autonomous_task":
            continue
        requires_confirmation = bool(tool.get("approval_required")) or name in _LOCAL_CONFIRMATION_TOOLS
        items.append({
            "name": name,
            "origin": "Infinity",
            "module": tool.get("module"),
            "service_id": service_by_module.get(tool.get("module")),
            "active": True,
            "requires_confirmation": requires_confirmation,
            "description": tool.get("description", ""),
            "input_schema": tool.get("input", {}),
            "callable": True,
            "execution_mode": "supervised_agent_runtime",
        })

    skills_dir = MODULOS_DIR / "Infinity" / "skills"
    if skills_dir.is_dir():
        for skill in sorted(skills_dir.rglob("SKILL.md")):
            relative = skill.relative_to(skills_dir).as_posix()
            items.append({
                "name": "skill:" + relative,
                "origin": "Infinity",
                "active": True,
                "requires_confirmation": False,
                "callable": False,
                "execution_mode": "skill_instructions",
                "description": "Instrucciones de skill: " + relative,
            })
    return items

@app.get("/health")
def health():
    return {"status": "ok", "service": "mcp_catalog", "port": 4451}


@app.get("/api/catalog")
def get_catalog():
    external = _fetch_termux_mcp_tools()
    local = _get_infinity_tools()
    seen = set()
    merged = []
    duplicates_removed = 0
    for item in external + local:
        key = item["name"].strip().lower()
        if key and key not in seen:
            seen.add(key)
            merged.append(item)
        elif key:
            duplicates_removed += 1
    return {
        "tools": merged,
        "total": len(merged),
        "duplicates_removed": duplicates_removed,
        "sources": {
            "termux_mcp": {"endpoint": MCP_URL, "status": "available" if external else "offline_or_empty",
                           "tool_count": len(external), "managed_by_infinity": False},
            "infinity": {"status": "local_catalog", "tool_count": len(local)},
        },
    }


@app.post("/api/tools/call")
def call_tool(payload: ToolCallRequest, request: Request,
              action_header: str | None = Header(default=None, alias="X-Infinity-MCP-Request")):
    if action_header != "1":
        raise HTTPException(status_code=403, detail="La llamada debe iniciarse desde la interfaz del catálogo Infinity.")
    origin = request.headers.get("origin")
    if origin and origin.split("://", 1)[-1].split("/", 1)[0] != request.headers.get("host"):
        raise HTTPException(status_code=403, detail="Origen no autorizado.")

    if payload.origin == "Infinity":
        runtime = _agent_runtime()
        spec = runtime.specs.get(payload.name)
        if spec is None or payload.name == "agent.autonomous_task":
            raise HTTPException(status_code=404, detail="Herramienta local no registrada o no disponible desde MCP.")
        requires_confirmation = bool(spec.get("approval_required")) or payload.name in _LOCAL_CONFIRMATION_TOOLS
        if requires_confirmation and payload.confirm is not True:
            raise HTTPException(status_code=403, detail="Esta herramienta requiere aprobación explícita.")
        try:
            result = runtime.execute(payload.name, payload.arguments)
            return {
                "status": result.get("status", "needs_attention"),
                "tool": payload.name,
                "origin": "Infinity",
                "result": result,
                "confirmation_required": requires_confirmation,
            }
        except (KeyError, ValueError, PermissionError) as exc:
            raise HTTPException(status_code=422, detail=str(exc)) from exc
        except Exception as exc:
            raise HTTPException(status_code=502, detail="Falló la herramienta local: " + str(exc)) from exc

    if payload.origin != "termux":
        raise HTTPException(status_code=422, detail="Origen de herramienta no válido.")
    available = {item["name"]: item for item in _fetch_termux_mcp_tools()}
    tool = available.get(payload.name)
    if not tool:
        raise HTTPException(status_code=404, detail="Herramienta ausente o termux-mcp 8080 desconectado.")
    if tool.get("requires_confirmation") and not payload.confirm:
        raise HTTPException(status_code=403, detail="La herramienta requiere aprobación explícita.")
    try:
        result = _call_termux_mcp_tool(payload.name, payload.arguments)
        return {"status": "completed", "tool": payload.name, "origin": "termux-mcp", "result": result}
    except (urllib.error.URLError, TimeoutError, RuntimeError, ValueError) as exc:
        raise HTTPException(status_code=502, detail="Falló la llamada MCP: " + str(exc)) from exc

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
<script>document.write('<link rel="stylesheet" href="'+location.protocol+'//'+location.hostname+':4445/static/kdf-theme.css">')</script>
</head>
<body>
<nav style="display:flex;flex-wrap:wrap;gap:8px;margin:14px 0;"><a href="http://127.0.0.1:4445/">✦ Chat Infinity</a><a href="http://127.0.0.1:4442/">🔧 Taller</a><a href="http://127.0.0.1:4443/">📱 Studio</a><a href="http://127.0.0.1:4447/">🎨 Media</a></nav>
  <h1>Catálogo Único MCP · Skills &amp; Tools (4451)</h1>
  <div id="call-output" style="white-space:pre-wrap;overflow-wrap:anywhere;background:#161b22;padding:12px;border-radius:8px;margin:12px 0;">Las herramientas internas de Infinity funcionan sin depender de termux-mcp. Las herramientas externas aparecen cuando 8080 está disponible.</div>
  <table>
    <thead><tr><th>Nombre</th><th>Origen</th><th>Estado</th></tr></thead>
    <tbody id="rows"><tr><td colspan="3">Cargando...</td></tr></tbody>
  </table>
<script>
fetch('/api/catalog').then(r => r.json()).then(d => {
  const tb = document.getElementById('rows');
  tb.replaceChildren();
  for (const tool of (d.tools || [])) {
    const row = document.createElement('tr');
    const name = document.createElement('td');
    name.textContent = tool.name || 'Herramienta sin nombre';
    if ((tool.origin === 'termux' || tool.origin === 'Infinity') && tool.callable) {
      const invoke = document.createElement('button');
      invoke.textContent = 'Invocar';
      invoke.style.marginLeft = '8px';
      invoke.onclick = async () => {
        const raw = prompt('Argumentos JSON para ' + tool.name, '{}');
        if (raw === null) return;
        let args;
        try { args = JSON.parse(raw || '{}'); }
        catch { document.getElementById('call-output').textContent = 'Los argumentos no son JSON válido.'; return; }
        if (!args || Array.isArray(args) || typeof args !== 'object') {
          document.getElementById('call-output').textContent = 'Los argumentos deben ser un objeto JSON.';
          return;
        }
        const approved = !tool.requires_confirmation || confirm('Esta herramienta puede modificar datos o ejecutar acciones. ¿Apruebas invocarla?');
        if (!approved) return;
        invoke.disabled = true;
        try {
          const response = await fetch('/api/tools/call', {
            method: 'POST',
            headers: {'Content-Type': 'application/json', 'X-Infinity-MCP-Request': '1'},
            body: JSON.stringify({name: tool.name, origin: tool.origin, arguments: args, confirm: approved})
          });
          const rawResult = await response.text();
          let result;
          try { result = rawResult ? JSON.parse(rawResult) : {}; }
          catch { throw new Error('Respuesta no JSON (HTTP ' + response.status + '): ' + rawResult.slice(0, 200)); }
          if (!response.ok) throw new Error(result.detail || ('HTTP ' + response.status));
          document.getElementById('call-output').textContent = JSON.stringify(result, null, 2);
        } catch (error) {
          document.getElementById('call-output').textContent = 'Error MCP: ' + error.message;
        } finally { invoke.disabled = false; }
      };
      name.appendChild(invoke);
    }
    const origin = document.createElement('td');
    const badge = document.createElement('span');
    badge.className = 'badge ' + (tool.origin === 'termux' ? 'termux' : 'Infinity');
    badge.textContent = tool.origin || 'desconocido';
    origin.appendChild(badge);
    const state = document.createElement('td');
    const active = Boolean(tool.active);
    state.className = active ? 'on' : 'off';
    state.textContent = active ? 'Disponible' : (tool.service_status || 'No disponible');
    state.title = tool.description || '';
    row.append(name, origin, state);
    tb.appendChild(row);
  }
  if (!(d.tools || []).length) {
    const row = document.createElement('tr');
    const cell = document.createElement('td');
    cell.colSpan = 3;
    cell.textContent = 'No se encontraron herramientas disponibles. Revisa el estado de los módulos y del servicio externo si lo utilizas.';
    row.appendChild(cell); tb.appendChild(row);
  }
}).catch(error => {
  const tb = document.getElementById('rows');
  const row = document.createElement('tr'); const cell = document.createElement('td');
  cell.colSpan = 3; cell.textContent = 'No se pudo cargar el catálogo: ' + error.message;
  row.appendChild(cell); tb.replaceChildren(row);
});
</script>
<script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/kdf-theme.js";document.body.appendChild(s)})();</script>
<script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="mcp";s.dataset.label="MCP · Skills · Tools";document.head.appendChild(s)})();</script>
</body>
</html>"""
