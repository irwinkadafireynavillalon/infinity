#!/usr/bin/env python3
"""MCP local de Infinity: herramientas de inspección limitadas al workspace."""
import json
import os
import subprocess
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HOST = os.getenv("TERMUX_MCP_HOST", "127.0.0.1")
PORT = int(os.getenv("TERMUX_MCP_PORT", "8080"))
WORKSPACE_ROOT = Path(__file__).resolve().parents[4]
MAX_READ_BYTES = 256 * 1024
SKIP_DIRS = {".git", ".venv", "venv", "__pycache__", "node_modules",
             ".gradle", "build", "dist", "Modelos_GGUF", "models"}

TOOLS = [
    {"name":"system_status","description":"Estado del agente MCP, Android/Termux, Python, disco y herramientas.","inputSchema":{"type":"object","properties":{}}},
    {"name":"list_files","description":"Lista archivos del workspace Infinity; no permite salir del repositorio.","inputSchema":{"type":"object","properties":{"path":{"type":"string"}}}},
    {"name":"read_file","description":"Lee un archivo de texto del workspace (máximo 256 KiB).","inputSchema":{"type":"object","properties":{"path":{"type":"string"}},"required":["path"]}},
    {"name":"search_text","description":"Busca texto en archivos del workspace, excluyendo modelos y directorios de dependencias.","inputSchema":{"type":"object","properties":{"query":{"type":"string"},"path":{"type":"string"},"limit":{"type":"integer"}},"required":["query"]}},
    {"name":"git_status","description":"Consulta git status --short --branch en el repositorio.","inputSchema":{"type":"object","properties":{}}},
    {"name":"git_log","description":"Consulta los últimos commits del repositorio (máximo 20).","inputSchema":{"type":"object","properties":{"limit":{"type":"integer"}}}},
    {"name":"service_status","description":"Consulta el estado de los servicios registrados de Infinity.","inputSchema":{"type":"object","properties":{}}},
]


def _safe_path(raw: str) -> Path:
    target = (WORKSPACE_ROOT / (raw or ".")).resolve()
    if target != WORKSPACE_ROOT and WORKSPACE_ROOT not in target.parents:
        raise ValueError("Ruta fuera del workspace permitido")
    return target


def _git(*args: str) -> str:
    result = subprocess.run(["git", "-C", str(WORKSPACE_ROOT), *args],
        text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        timeout=15, check=False)
    if result.returncode:
        raise RuntimeError(result.stdout[-4000:] or f"git terminó con código {result.returncode}")
    return result.stdout[-12000:]


def _handle_tool(name: str, args: dict) -> str:
    if name == "system_status":
        import platform, shutil
        stat = os.statvfs(str(WORKSPACE_ROOT))
        return json.dumps({
            "service":"infinity-termux-mcp","status":"online","host":HOST,"port":PORT,
            "workspace":str(WORKSPACE_ROOT),"platform":platform.platform(),
            "python":platform.python_version(),"architecture":platform.machine(),
            "termux":bool(os.getenv("TERMUX_VERSION") or os.getenv("ANDROID_ROOT")),
            "tools":{x:shutil.which(x) for x in ("git","python","ffmpeg","llama-server","pkg")},
            "disk_free_bytes":stat.f_bavail*stat.f_frsize
        },ensure_ascii=False)
    if name == "list_files":
        target = _safe_path(str(args.get("path",".")))
        if not target.is_dir(): raise ValueError("La ruta no es un directorio")
        entries = []
        for p in sorted(target.iterdir(),key=lambda x:x.name.lower()):
            if p.name in SKIP_DIRS: continue
            entries.append({"name":p.name+("/" if p.is_dir() else ""),"type":"directory" if p.is_dir() else "file"})
            if len(entries)>=200: break
        return json.dumps({"path":str(target.relative_to(WORKSPACE_ROOT)) or ".","entries":entries},ensure_ascii=False)
    if name == "read_file":
        target = _safe_path(str(args.get("path","")))
        if not target.is_file(): raise FileNotFoundError("Archivo no encontrado")
        if target.stat().st_size>MAX_READ_BYTES: raise ValueError("Archivo supera el límite de 256 KiB")
        try: return target.read_text(encoding="utf-8")
        except UnicodeDecodeError: raise ValueError("El archivo no es texto UTF-8")
    if name == "search_text":
        query = str(args.get("query","")).strip()
        if not query or len(query)>300: raise ValueError("Consulta vacía o demasiado larga")
        root = _safe_path(str(args.get("path",".")))
        if not root.is_dir(): raise ValueError("La ruta de búsqueda no es un directorio")
        limit = max(1,min(int(args.get("limit",50)),100))
        matches=[]; scanned=0
        for base,dirs,files in os.walk(root):
            dirs[:] = [d for d in dirs if d not in SKIP_DIRS and not d.startswith(".")]
            for filename in files:
                if scanned>=2000 or len(matches)>=limit: break
                file=Path(base)/filename
                try:
                    if file.stat().st_size>MAX_READ_BYTES: continue
                    data=file.read_text(encoding="utf-8")
                except (OSError,UnicodeError): continue
                scanned+=1
                for n,line in enumerate(data.splitlines(),1):
                    if query.casefold() in line.casefold():
                        matches.append({"path":str(file.relative_to(WORKSPACE_ROOT)),"line":n,"text":line[:500]})
                        if len(matches)>=limit: break
            if scanned>=2000 or len(matches)>=limit: break
        return json.dumps({"matches":matches,"files_scanned":scanned,"truncated":len(matches)>=limit},ensure_ascii=False)
    if name == "git_status": return _git("status","--short","--branch")
    if name == "git_log":
        limit=max(1,min(int(args.get("limit",10)),20))
        return _git("log",f"-{limit}","--oneline","--decorate")
    if name == "service_status":
        import sys
        sys.path.insert(0,str(WORKSPACE_ROOT/"01_IA_Internas"))
        from modulos.Infinity.service_manager import all_status
        return json.dumps(all_status(),ensure_ascii=False,indent=2)
    raise KeyError(f"Herramienta desconocida: {name}")


class MCPHandler(BaseHTTPRequestHandler):
    def _send_json(self, code: int, payload: dict, extra_headers: dict | None = None):
        raw=json.dumps(payload,ensure_ascii=False).encode("utf-8")
        self.send_response(code); self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(raw)))
        if extra_headers:
            for k,v in extra_headers.items(): self.send_header(k,v)
        self.end_headers(); self.wfile.write(raw)

    def do_GET(self):
        if self.path in ("/health","/"):
            self._send_json(200,{"status":"ok","service":"infinity-mcp","port":PORT,"tools":len(TOOLS)})
        else: self._send_json(404,{"error":"not found"})

    def do_POST(self):
        if self.path!="/mcp": self._send_json(404,{"error":"not found"}); return
        try:
            length=int(self.headers.get("Content-Length","0") or 0)
            if length<=0 or length>1024*1024: raise ValueError("Invalid request size")
            req=json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception as exc:
            self._send_json(400,{"jsonrpc":"2.0","id":None,"error":{"code":-32700,"message":str(exc)}}); return
        req_id=req.get("id"); method=req.get("method",""); params=req.get("params") or {}
        if method=="initialize":
            self._send_json(200,{"jsonrpc":"2.0","id":req_id,"result":{
                "protocolVersion":"2025-03-26","capabilities":{"tools":{}},
                "serverInfo":{"name":"infinity-termux-mcp","version":"2.0.0"}}},
                {"Mcp-Session-Id":str(uuid.uuid4())}); return
        if method=="notifications/initialized":
            self._send_json(202,{}); return
        if method=="tools/list":
            self._send_json(200,{"jsonrpc":"2.0","id":req_id,"result":{"tools":TOOLS}}); return
        if method=="tools/call":
            try:
                result=_handle_tool(str(params.get("name","")),params.get("arguments") or {})
                self._send_json(200,{"jsonrpc":"2.0","id":req_id,"result":{"content":[{"type":"text","text":result}]}})
            except Exception as exc:
                self._send_json(200,{"jsonrpc":"2.0","id":req_id,"error":{"code":-32000,"message":str(exc)}})
            return
        self._send_json(200,{"jsonrpc":"2.0","id":req_id,"error":{"code":-32601,"message":"Method not found"}})

    def log_message(self,fmt,*args): return


if __name__=="__main__":
    print(f"Infinity MCP en http://{HOST}:{PORT}/mcp")
    ThreadingHTTPServer((HOST,PORT),MCPHandler).serve_forever()
