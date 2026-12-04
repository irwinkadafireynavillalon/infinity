#!/usr/bin/env python3
"""
∞ Infinity Core — KDF-LUX CLI + Servidor UI :4445
Regla clave: si lo puedo contestar local (hora, math, caché) → lo contesto YO.
              Solo voy a LLaMA :4444 cuando de verdad hace falta.
Arranca con: Infinity   |   Para con: off
"""
import os, sys, json, time, math, re, hashlib, readline, atexit, threading, asyncio
from datetime import datetime
from pathlib import Path

# ─── Intentar importar FastAPI/httpx; si no están instalar en caliente ───
def _ensure(pkg, import_as=None):
    try:
        return __import__(import_as or pkg)
    except ImportError:
        os.system(f"pip install {pkg} --break-system-packages -q")
        return __import__(import_as or pkg)

httpx   = _ensure("httpx")
uvicorn = _ensure("uvicorn")
fastapi_mod = _ensure("fastapi")
FastAPI     = fastapi_mod.FastAPI
Request     = fastapi_mod.Request
JSONResponse = __import__("fastapi.responses", fromlist=["JSONResponse"]).JSONResponse

# ─── Rutas ────────────────────────────────────────────────────────────────
HOME     = Path.home()
BASE     = Path(__file__).resolve().parents[3]
CACHE_R  = HOME / "KDF-LX-AO" / "cache" / "respuestas"    # ~200 MB LLM cache
CACHE_H  = HOME / "KDF-LX-AO" / "cache" / "herramientas"  # ~200 MB MCP cache
CACHE_S  = HOME / "KDF-LX-AO" / "cache" / "sesiones"      # ~200 MB historial
HISTFILE = HOME / ".infinity_history"
for d in [CACHE_R, CACHE_H, CACHE_S]:
    d.mkdir(parents=True, exist_ok=True)

# ─── Config ───────────────────────────────────────────────────────────────
LLAMA_URL = "http://127.0.0.1:4444"
MCP_URL   = "http://127.0.0.1:8080/mcp"
UI_PORT   = 4445
MAX_CACHE_MB = 190  # por carpeta

# ─── Respuestas 100% locales (sin LLM, instantáneas) ─────────────────────
def _hora(_):   return f"🕐 {datetime.now().strftime('%H:%M:%S')}"
def _fecha(_):  return f"📅 {datetime.now().strftime('%A %d de %B de %Y')}"
def _version(_):return "∞ Infinity v1.0 — KDF-LUX CLI"
def _hola(_):   return "Hey 👋 ¿Qué necesitas?"
def _ping(_):   return "pong 🏓"

def _math(txt):
    try:
        expr = re.sub(r"[^0-9\+\-\*\/\(\)\.\s\%]", "", txt)
        if expr.strip():
            return f"= {eval(expr, {'__builtins__': {}}, {})}"
    except:
        pass
    return None

def _ram(_):
    try:
        info = {}
        for line in open("/proc/meminfo"):
            if ":" in line:
                k,v = line.split(":",1)
                info[k.strip()] = v.strip()
        total = int(info["MemTotal"].split()[0]) // 1024
        libre = int(info["MemAvailable"].split()[0]) // 1024
        return f"🧠 RAM: {libre} MB libre / {total} MB total"
    except:
        return "RAM: sin datos"

def _puertos(_):
    return ("📡 Puertos Infinity:\n"
            "  4444 llama  | 4445 ui     | 4446 api\n"
            "  4442 taller | 4443 studio | 4447 media\n"
            "  4448 memory | 8080 mcp")

def _estado_cache(_):
    lineas = []
    for nombre, path in [("respuestas", CACHE_R), ("herramientas", CACHE_H), ("sesiones", CACHE_S)]:
        kb = sum(f.stat().st_size for f in path.glob("*") if f.is_file()) // 1024
        lineas.append(f"  {nombre}: {kb} KB")
    return "📦 Caché:\n" + "\n".join(lineas)

LOCALES = [
    (r"\bhora\b|\bqué hora\b|what time",  _hora),
    (r"\bfecha\b|\bqué día\b|\bdía de hoy\b|today", _fecha),
    (r"^\s*[\d\s\+\-\*\/\(\)\.\%]+\s*=?\s*$", _math),
    (r"\bversión\b|\bversion\b",          _version),
    (r"^\s*(hola|hi|hey|buenas|ey)\s*$",  _hola),
    (r"^\s*ping\s*$",                      _ping),
    (r"\bram\b|\bmemoria\b|\bmem\b",       _ram),
    (r"\bpuertos?\b|ports",               _puertos),
    (r"\bcaché?\b|cache\b|caché",          _estado_cache),
]

def respuesta_local(txt: str):
    t = txt.strip()
    for patron, fn in LOCALES:
        if re.search(patron, t, re.I):
            r = fn(t)
            if r is not None:
                return r
    return None

# ─── Caché LLM ────────────────────────────────────────────────────────────
def _clave(txt: str) -> str:
    return hashlib.sha256(txt.encode()).hexdigest()[:20]

def _limpiar_cache(carpeta: Path):
    total = sum(f.stat().st_size for f in carpeta.glob("*.json") if f.is_file())
    if total > MAX_CACHE_MB * 1024 * 1024:
        archivos = sorted(carpeta.glob("*.json"), key=lambda f: f.stat().st_mtime)
        for f in archivos[:30]:
            f.unlink(missing_ok=True)

def cache_get(txt: str):
    p = CACHE_R / f"{_clave(txt)}.json"
    if p.exists():
        data = json.loads(p.read_text())
        if time.time() - data["ts"] < 86400:
            return data["r"]
    return None

def cache_set(txt: str, resp: str):
    _limpiar_cache(CACHE_R)
    p = CACHE_R / f"{_clave(txt)}.json"
    p.write_text(json.dumps({"ts": time.time(), "r": resp}, ensure_ascii=False))

# ─── Historial de sesión ──────────────────────────────────────────────────
def guardar_sesion(msgs: list):
    if not msgs:
        return
    _limpiar_cache(CACHE_S)
    sid = datetime.now().strftime("%Y%m%d_%H%M%S")
    p   = CACHE_S / f"sesion_{sid}.json"
    p.write_text(json.dumps(msgs, ensure_ascii=False, indent=2))
    print(f"  💾 Sesión guardada → {p.name}")

# ─── MCP client ───────────────────────────────────────────────────────────
_mcp_sid = None

async def mcp_call(herramienta: str, args: dict) -> str:
    global _mcp_sid
    # caché de herramientas (5 min)
    ck = _clave(f"{herramienta}:{json.dumps(args,sort_keys=True)}")
    cp = CACHE_H / f"{ck}.json"
    if cp.exists():
        data = json.loads(cp.read_text())
        if time.time() - data["ts"] < 300:
            return data["r"]

    hdrs = {"Content-Type":"application/json","Accept":"application/json,text/event-stream"}
    if _mcp_sid:
        hdrs["Mcp-Session-Id"] = _mcp_sid
    async with httpx.AsyncClient(timeout=10) as c:
        if not _mcp_sid:
            r = await c.post(MCP_URL, headers=hdrs, json={
                "jsonrpc":"2.0","id":1,"method":"initialize",
                "params":{"protocolVersion":"2025-03-26","capabilities":{},
                          "clientInfo":{"name":"infinity","version":"1.0"}}})
            if sid := r.headers.get("Mcp-Session-Id"):
                _mcp_sid = sid
                hdrs["Mcp-Session-Id"] = sid
        r = await c.post(MCP_URL, headers=hdrs, json={
            "jsonrpc":"2.0","id":2,"method":"tools/call",
            "params":{"name":herramienta,"arguments":args}})
        res = r.json().get("result",{})
        texto = str(res.get("content", res))

    _limpiar_cache(CACHE_H)
    cp.write_text(json.dumps({"ts":time.time(),"r":texto}, ensure_ascii=False))
    return texto

async def mcp_listar() -> list:
    hdrs = {"Content-Type":"application/json","Accept":"application/json,text/event-stream"}
    try:
        async with httpx.AsyncClient(timeout=5) as c:
            if not _mcp_sid:
                r = await c.post(MCP_URL, headers=hdrs, json={
                    "jsonrpc":"2.0","id":1,"method":"initialize",
                    "params":{"protocolVersion":"2025-03-26","capabilities":{},
                              "clientInfo":{"name":"infinity","version":"1.0"}}})
            r = await c.post(MCP_URL, headers=hdrs, json={
                "jsonrpc":"2.0","id":2,"method":"tools/list"})
            return [t["name"] for t in r.json().get("result",{}).get("tools",[])]
    except:
        return []

# ─── LLaMA client ─────────────────────────────────────────────────────────
def llama_vivo() -> bool:
    try:
        r = httpx.get(f"{LLAMA_URL}/health", timeout=2)
        return r.status_code == 200
    except:
        return False

async def llama_chat(msgs: list) -> str:
    payload = {"model":"local","messages":msgs,"stream":True,
               "temperature":0.7,"max_tokens":1024}
    full = ""
    async with httpx.AsyncClient(timeout=90) as c:
        async with c.stream("POST", f"{LLAMA_URL}/v1/chat/completions",
                            json=payload) as r:
            async for line in r.aiter_lines():
                if line.startswith("data: ") and "[DONE]" not in line:
                    try:
                        tok = json.loads(line[6:])["choices"][0]["delta"].get("content","")
                        print(tok, end="", flush=True)
                        full += tok
                    except:
                        pass
    print()
    return full

# ─── Orquestador ──────────────────────────────────────────────────────────
async def orquestar(txt: str, hist: list) -> str:
    # 1. Local instantáneo
    local = respuesta_local(txt)
    if local:
        return local

    # 2. MCP explícito: "mcp:herramienta {json}"
    m = re.match(r"mcp:(\w+)\s*(.*)", txt, re.I)
    if m:
        tool, args_str = m.group(1), m.group(2).strip()
        try:
            args = json.loads(args_str) if args_str else {}
        except:
            args = {"input": args_str}
        return await mcp_call(tool, args)

    # 3. Caché LLM
    cached = cache_get(txt)
    if cached:
        return f"\033[2m[caché]\033[0m {cached}"

    # 4. LLaMA si está vivo
    if llama_vivo():
        msgs = hist[-8:] + [{"role":"user","content":txt}]
        resp = await llama_chat(msgs)
        cache_set(txt, resp)
        return resp

    return ("⚠️  LLaMA offline en :4444\n"
            "Para arrancarlo: llama-server -m ~/modelos/tu_modelo.gguf --port 4444 &\n"
            "O pregúntame algo que pueda contestar solo.")

# ─── FastAPI :4445 ────────────────────────────────────────────────────────
app = FastAPI(title="Infinity UI", version="1.0")

@app.get("/")
async def root():
    return {"status":"🟢 Infinity activo","puerto":UI_PORT,
            "llama":"🟢" if llama_vivo() else "🔴",
            "hora":datetime.now().strftime("%H:%M:%S")}

@app.post("/chat")
async def chat_ep(req: Request):
    b    = await req.json()
    txt  = b.get("message","")
    hist = b.get("history",[])
    resp = await orquestar(txt, hist)
    return {"response": resp, "ts": time.time()}

@app.get("/estado")
async def estado_ep():
    sizes = {n: sum(f.stat().st_size for f in p.glob("*") if f.is_file())//1024
             for n,p in [("respuestas",CACHE_R),("herramientas",CACHE_H),("sesiones",CACHE_S)]}
    tools = await mcp_listar()
    return {"llama": llama_vivo(), "cache_kb": sizes, "mcp_tools": tools}

@app.post("/mcp/{herramienta}")
async def mcp_ep(herramienta: str, req: Request):
    args = await req.json()
    return {"result": await mcp_call(herramienta, args)}

def _run_server():
    uvicorn.run(app, host="0.0.0.0", port=UI_PORT, log_level="error")

# ─── Terminal CLI ─────────────────────────────────────────────────────────
TAB_CMDS = ["off","estado","ram","hora","fecha","puertos","cache","clear",
            "mcp:run_command ","mcp:list_files ","mcp:write_file "]

def _setup_readline():
    def completer(t, s):
        opts = [c for c in TAB_CMDS if c.startswith(t)]
        return opts[s] if s < len(opts) else None
    readline.set_completer(completer)
    readline.parse_and_bind("tab: complete")
    if HISTFILE.exists():
        try: readline.read_history_file(str(HISTFILE))
        except: pass
    atexit.register(lambda: readline.write_history_file(str(HISTFILE)))

def _banner():
    print("\n\033[95m╔════════════════════════════════════╗")
    print("║  ∞  I N F I N I T Y   KDF-LUX  ∞  ║")
    print("╚════════════════════════════════════╝\033[0m")
    llm = "\033[92m🟢 LLaMA :4444\033[0m" if llama_vivo() else "\033[90m🔴 LLaMA offline\033[0m"
    print(f"  {llm}  │  UI → http://127.0.0.1:{UI_PORT}")
    print("  'off' guarda y sale  │  Tab: autocompletado\n")

def cli():
    _setup_readline()
    _banner()
    hist = []
    while True:
        try:
            entrada = input("\033[96m∞ \033[0m").strip()
        except (EOFError, KeyboardInterrupt):
            entrada = "off"
        if not entrada:
            continue
        if entrada.lower() == "off":
            guardar_sesion(hist)
            print("⚡ Infinity apagado.")
            sys.exit(0)
        if entrada.lower() == "clear":
            os.system("clear"); _banner(); continue

        hist.append({"role":"user","content":entrada})
        resp = asyncio.run(orquestar(entrada, hist))
        print(f"\033[92m{resp}\033[0m\n")
        hist.append({"role":"assistant","content":resp})

# ─── Main ─────────────────────────────────────────────────────────────────
if __name__ == "__main__":
    srv = threading.Thread(target=_run_server, daemon=True)
    srv.start()
    print(f"⚡ Servidor UI en http://127.0.0.1:{UI_PORT} ...")
    time.sleep(1)
    cli()
