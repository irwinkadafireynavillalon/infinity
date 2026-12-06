import json
import os
import urllib.error
import urllib.request
import uuid
from pathlib import Path
from urllib.parse import quote
from fastapi import FastAPI, Header, HTTPException, Request
from pydantic import BaseModel, Field
from fastapi.responses import HTMLResponse, JSONResponse

from modulos.Infinity.agent_runtime import AgentToolRuntime

app = FastAPI(title="Infinity MCP Catalog", version="1.0.0")

MCP_URL = os.getenv("TERMUX_MCP_URL", "http://127.0.0.1:8080")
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


def _mcp_base_url() -> str:
    base = MCP_URL.rstrip("/")
    return base[:-4].rstrip("/") if base.endswith("/mcp") else base


def _mcp_rpc(method: str, params: dict) -> dict:
    """Adapta el MCP REST instalado en Termux al catálogo MCP de Infinity."""
    headers = {"Accept": "application/json"}
    token = _get_local_mcp_token()
    if token:
        headers["Authorization"] = "Bearer " + token
    if method == "tools/list":
        request = urllib.request.Request(_mcp_base_url() + "/tools", headers=headers)
    elif method == "tools/call":
        name = str(params.get("name") or "")
        if not name or "/" in name or "\\" in name:
            raise ValueError("Nombre de herramienta Termux MCP no válido.")
        headers["Content-Type"] = "application/json"
        request = urllib.request.Request(
            _mcp_base_url() + "/" + quote(name, safe=""),
            data=json.dumps(params.get("arguments") or {}).encode("utf-8"),
            headers=headers,
            method="POST",
        )
    else:
        raise ValueError("Método MCP no soportado por Termux MCP.")
    with urllib.request.urlopen(request, timeout=8) as response:
        return json.loads(response.read().decode("utf-8", "replace"))


def _fetch_termux_mcp_tools() -> list[dict]:
    try:
        result = _mcp_rpc("tools/list", {})
        items = result.get("tools", [])
        normalized = []
        for item in items:
            if not isinstance(item, dict):
                continue
            function = item.get("function", {}) if isinstance(item.get("function"), dict) else {}
            name = item.get("name") or function.get("name")
            if not name:
                continue
            annotations = item.get("annotations", {})
            normalized.append({
                "name": name,
                "origin": "termux",
                "active": True,
                "requires_confirmation": _requires_confirmation({"annotations": annotations}),
                "description": item.get("description") or function.get("description", ""),
                "input_schema": item.get("inputSchema") or function.get("parameters", {}),
                "annotations": annotations,
                "callable": True,
            })
        return normalized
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


MCP_PROTOCOL_VERSION = "2025-03-26"


def _mcp_tools() -> list[dict]:
    tools = []
    for item in _get_infinity_tools():
        if item.get("origin", "Infinity") != "Infinity":
            continue
        schema = dict(item.get("input_schema") or {"type": "object", "properties": {}})
        schema["properties"] = dict(schema.get("properties") or {})
        if item.get("requires_confirmation"):
            schema["properties"]["confirm"] = {"type": "boolean", "const": True,
                                                  "description": "Debe ser true para autorizar esta acción."}
            schema["required"] = list(dict.fromkeys([*schema.get("required", []), "confirm"]))
        tools.append({
            "name": item["name"],
            "description": item.get("description", ""),
            "inputSchema": schema,
            "annotations": {"readOnlyHint": not item.get("requires_confirmation", True),
                            "destructiveHint": bool(item.get("requires_confirmation")),
                            "openWorldHint": False},
            "_infinity": {"requires_confirmation": bool(item.get("requires_confirmation"))},
        })
    for item in _fetch_termux_mcp_tools():
        schema = dict(item.get("input_schema") or {"type": "object", "properties": {}})
        schema["properties"] = dict(schema.get("properties") or {})
        if item.get("requires_confirmation"):
            schema["properties"]["confirm"] = {"type": "boolean", "const": True,
                                                  "description": "Debe ser true para autorizar esta acción."}
            schema["required"] = list(dict.fromkeys([*schema.get("required", []), "confirm"]))
        tools.append({
            "name": "termux." + item["name"],
            "description": item.get("description", "") + " (herramienta del servidor termux-mcp)",
            "inputSchema": schema,
            "annotations": item.get("annotations", {}),
            "_infinity": {"origin": "termux", "tool_name": item["name"],
                          "requires_confirmation": bool(item.get("requires_confirmation"))},
        })
    return tools


def _mcp_resources() -> list[dict]:
    return [
        {"uri": "infinity://status", "name": "Estado de Infinity", "mimeType": "application/json",
         "description": "Estado de servicios y del motor local."},
        {"uri": "infinity://models", "name": "Modelos locales", "mimeType": "application/json",
         "description": "Modelos y formatos detectados por Infinity."},
        {"uri": "infinity://memory/status", "name": "Estado de memoria", "mimeType": "application/json",
         "description": "Estado y contadores servidos por la API actual de Memoria; no lee ni modifica documentos."},
    ]


def _mcp_read_resource(uri: str) -> dict:
    if uri == "infinity://status":
        from modulos.Infinity.service_manager import all_status
        contents = all_status()
    elif uri == "infinity://models":
        from modulos.Infinity.inference.engine import ENGINE
        contents = ENGINE.available_models()
    elif uri == "infinity://memory/status":
        base = "http://127.0.0.1:4453"
        values = {}
        for path in ("/health", "/stats"):
            try:
                with urllib.request.urlopen(base + path, timeout=3) as response:
                    values[path] = json.loads(response.read().decode("utf-8", "replace"))
            except Exception as exc:
                values[path] = {"available": False, "detail": str(exc)}
        contents = values
    else:
        raise KeyError(uri)
    return {"contents": [{"uri": uri, "mimeType": "application/json",
                          "text": json.dumps(contents, ensure_ascii=False, default=str)}]}


def _mcp_tool_call(name: str, arguments: dict) -> dict:
    item = next((tool for tool in _mcp_tools() if tool["name"] == name), None)
    if item is None:
        raise KeyError(f"Herramienta no registrada: {name}")
    metadata = item.get("_infinity", {})
    args = dict(arguments or {})
    confirmed = args.pop("confirm", False) is True
    if metadata.get("requires_confirmation") and not confirmed:
        return {"content": [{"type": "text", "text": "Esta herramienta requiere confirm=true en los argumentos."}],
                "isError": True}
    if metadata.get("origin") == "termux":
        result = _call_termux_mcp_tool(metadata["tool_name"], args)
    else:
        result = _agent_runtime().execute(name, args)
    return {"content": [{"type": "text", "text": json.dumps(result, ensure_ascii=False, default=str)}],
            "isError": isinstance(result, dict) and result.get("status") in {"failed", "needs_attention"}}


def _mcp_dispatch(message: dict) -> dict | None:
    request_id = message.get("id")
    method = message.get("method")
    params = message.get("params") or {}
    if not isinstance(method, str):
        return {"jsonrpc": "2.0", "id": request_id, "error": {"code": -32600, "message": "Invalid Request"}}
    if "id" not in message:
        return None
    try:
        if method == "initialize":
            requested = params.get("protocolVersion", MCP_PROTOCOL_VERSION)
            version = requested if requested in {"2024-11-05", "2025-03-26", "2025-06-18"} else MCP_PROTOCOL_VERSION
            result = {"protocolVersion": version, "capabilities": {"tools": {"listChanged": False},
                      "resources": {"subscribe": False, "listChanged": False}, "prompts": {"listChanged": False}},
                      "serverInfo": {"name": "Infinity MCP", "version": "1.0.0"}}
        elif method == "ping":
            result = {}
        elif method == "tools/list":
            result = {"tools": [{key: value for key, value in item.items() if not key.startswith("_")}
                                for item in _mcp_tools()]}
        elif method == "tools/call":
            result = _mcp_tool_call(str(params.get("name", "")), params.get("arguments") or {})
        elif method == "resources/list":
            result = {"resources": _mcp_resources()}
        elif method == "resources/read":
            result = _mcp_read_resource(str(params.get("uri", "")))
        elif method == "prompts/list":
            result = {"prompts": []}
        else:
            return {"jsonrpc": "2.0", "id": request_id,
                    "error": {"code": -32601, "message": f"Método no soportado: {method}"}}
        return {"jsonrpc": "2.0", "id": request_id, "result": result}
    except KeyError as exc:
        return {"jsonrpc": "2.0", "id": request_id, "error": {"code": -32602, "message": str(exc)}}
    except Exception as exc:
        return {"jsonrpc": "2.0", "id": request_id,
                "error": {"code": -32603, "message": f"Error de Infinity MCP: {exc}"}}


@app.post("/mcp")
async def mcp_streamable_http(request: Request):
    """Transporte MCP Streamable HTTP sin sesión persistente ni base auxiliar."""
    try:
        message = await request.json()
    except Exception as exc:
        raise HTTPException(status_code=400, detail="Se esperaba un objeto JSON-RPC.") from exc
    if isinstance(message, list):
        response = [_mcp_dispatch(item) for item in message if isinstance(item, dict)]
        response = [item for item in response if item is not None]
        return JSONResponse(response) if response else JSONResponse({}, status_code=202)
    if not isinstance(message, dict):
        raise HTTPException(status_code=400, detail="Se esperaba un objeto JSON-RPC.")
    response = _mcp_dispatch(message)
    return JSONResponse(response) if response is not None else JSONResponse({}, status_code=202)


@app.get("/mcp")
def mcp_transport_info():
    return {"transport": "MCP Streamable HTTP", "endpoint": "/mcp", "protocolVersion": MCP_PROTOCOL_VERSION,
            "methods": ["initialize", "ping", "tools/list", "tools/call", "resources/list", "resources/read"]}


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
