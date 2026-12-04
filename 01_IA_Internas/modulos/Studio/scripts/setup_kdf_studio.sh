#!/usr/bin/env bash
# ==============================================================================
#  KDF-STUDIO & IA-LuX - SCRIPT DE CONFIGURACIÓN Y ALIAS
#  Instalación y configuración automática, silenciosa y permanente
# ==============================================================================

set -euo pipefail

TERMUX_HOME="/data/data/com.termux/files/home"
KDF_DIR="${TERMUX_HOME}/.kdf-studio"
BIN_DIR="${KDF_DIR}/bin"
MODELS_DIR="${KDF_DIR}/models"
STORAGE_DIR="${KDF_DIR}/storage"
LOGS_DIR="${KDF_DIR}/logs"
LOCAL_BIN="${TERMUX_HOME}/.local/bin"

mkdir -p "${BIN_DIR}" "${MODELS_DIR}" "${STORAGE_DIR}" "${LOGS_DIR}" "${LOCAL_BIN}"

# 1. ARCHIVO .env CON LOS ALIAS DEL SISTEMA
cat << 'EOF' > "${KDF_DIR}/.env"
# ==========================================
# KDF-STUDIO - CONFIGURACION DE ALIAS
# Modifica estos valores cuando lo necesites
# ==========================================

# Alias del servidor / endpoint principal
KDF_STUDIO=localhost:4250

# Alias del modelo IA
IA_LUX=gemma-2-2b

# Ruta del modelo asignado al alias IA_LUX (1.6 GB)
MODEL_PATH=/data/data/com.termux/files/home/.kdf-studio/models/gemma-2-2b-it-Q4_K_M.gguf
EOF

ln -sf "${KDF_DIR}/.env" "${TERMUX_HOME}/.env"

# 2. ENLACE AL MODELO GEMMA 2 (2B)
if [ -f "${MODELS_DIR}/gemma-2-2b-it-Q4_K_M.gguf" ]; then
    ln -sf "${MODELS_DIR}/gemma-2-2b-it-Q4_K_M.gguf" "${MODELS_DIR}/IA-LuX.gguf"
fi

# 3. MOTOR DEL SERVIDOR PRIVADO (Wake-on-Demand / Bajo Consumo)
cat << 'EOF' > "${BIN_DIR}/kdf_studio_server.py"
#!/usr/bin/env python3
import os, sys, time, json, urllib.request, urllib.error, subprocess, threading
from http.server import HTTPServer, BaseHTTPRequestHandler

BASE_DIR = os.path.expanduser("~/.kdf-studio")
ENV_FILE = os.path.join(BASE_DIR, ".env")
STORAGE_DIR = os.path.join(BASE_DIR, "storage")
LOG_DIR = os.path.join(BASE_DIR, "logs")
ENGINE_LOG = os.path.join(LOG_DIR, "engine.log")
INTERNAL_PORT = 4251
IDLE_TIMEOUT = 180

os.makedirs(STORAGE_DIR, exist_ok=True)
os.makedirs(LOG_DIR, exist_ok=True)

def load_env():
    env = {"KDF_STUDIO": "localhost:4250", "IA_LUX": "gemma-2-2b", "MODEL_PATH": os.path.join(BASE_DIR, "models", "IA-LuX.gguf")}
    if os.path.exists(ENV_FILE):
        with open(ENV_FILE, "r") as f:
            for line in f:
                line = line.strip()
                if line and not line.startswith("#") and "=" in line:
                    k, v = line.split("=", 1)
                    env[k.strip()] = v.strip().strip('"').strip("'")
    return env

class EngineManager:
    def __init__(self):
        self.process = None
        self.lock = threading.Lock()
        self.last_active = 0
        self.is_running = False

    def is_ready(self):
        try:
            req = urllib.request.Request(f"http://127.0.0.1:{INTERNAL_PORT}/health")
            with urllib.request.urlopen(req, timeout=1) as resp:
                return resp.status == 200
        except Exception:
            return False

    def wake_up(self):
        with self.lock:
            self.last_active = time.time()
            if self.is_ready():
                self.is_running = True
                return True
            model_path = load_env().get("MODEL_PATH", "")
            if not os.path.exists(model_path):
                return False
            cmd = ["llama-server", "-m", model_path, "--host", "127.0.0.1", "--port", str(INTERNAL_PORT), "-c", "2048", "--threads", "4", "--log-file", ENGINE_LOG]
            self.process = subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, stdin=subprocess.DEVNULL, preexec_fn=os.setpgrp)
            self.is_running = True
            for _ in range(120):
                if self.is_ready():
                    return True
                time.sleep(0.5)
            return self.is_ready()

    def touch(self):
        self.last_active = time.time()

    def check_idle(self):
        with self.lock:
            if self.is_running and (time.time() - self.last_active > IDLE_TIMEOUT):
                if self.process:
                    try:
                        self.process.terminate()
                        self.process.wait(timeout=2)
                    except Exception:
                        try: self.process.kill()
                        except Exception: pass
                    self.process = None
                self.is_running = False

engine = EngineManager()

def watcher():
    while True:
        time.sleep(15)
        engine.check_idle()

threading.Thread(target=watcher, daemon=True).start()

class PrivateHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args): pass
    def _send_json(self, code, data):
        b = json.dumps(data).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)

    def do_GET(self):
        if self.path in ("/", "/health", "/status"):
            self._send_json(200, {"status": "ok"})
            return
        self._send_json(404, {"error": "not_found"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        raw = self.rfile.read(length) if length > 0 else b"{}"
        try: body = json.loads(raw.decode("utf-8"))
        except Exception: body = {}
        if self.path in ("/v1/chat/completions", "/v1/prompt", "/chat"):
            engine.touch()
            prompt = body.get("prompt", "")
            messages = body.get("messages", [])
            if not prompt and messages:
                prompt = "\n".join([f"{m.get('role')}: {m.get('content')}" for m in messages])
            if not engine.wake_up():
                self._send_json(500, {"error": "engine_offline"})
                return
            try:
                payload = json.dumps({"messages": messages if messages else [{"role": "user", "content": prompt}], "temperature": 0.7}).encode("utf-8")
                req = urllib.request.Request(f"http://127.0.0.1:{INTERNAL_PORT}/v1/chat/completions", data=payload, headers={"Content-Type": "application/json"})
                with urllib.request.urlopen(req, timeout=120) as resp:
                    resp_data = json.loads(resp.read().decode("utf-8"))
                    text = resp_data["choices"][0]["message"]["content"]
                    self._send_json(200, {"response": text})
            except Exception as e:
                self._send_json(500, {"error": str(e)})
            return
        self._send_json(404, {"error": "not_found"})

def run():
    env = load_env()
    target = env.get("KDF_STUDIO", "localhost:4250")
    host, port = target.split(":", 1) if ":" in target else (target, "4250")
    if host.lower() == "localhost": host = "127.0.0.1"
    server = HTTPServer((host, int(port)), PrivateHandler)
    try: server.serve_forever()
    except KeyboardInterrupt: pass
    finally: server.server_close()

if __name__ == "__main__":
    run()
EOF
chmod +x "${BIN_DIR}/kdf_studio_server.py"

# 4. BINARIO CLIENTE CLI UNIFICADO
cat << 'EOF' > "${LOCAL_BIN}/kdf-studio"
#!/usr/bin/env python3
import os, sys, json, time, urllib.request, urllib.error, subprocess

BASE_DIR = os.path.expanduser("~/.kdf-studio")
ENV_FILE = os.path.join(BASE_DIR, ".env")
SERVER_SCRIPT = os.path.join(BASE_DIR, "bin", "kdf_studio_server.py")
PID_FILE = os.path.join(BASE_DIR, "server.pid")

def load_env():
    env = {"KDF_STUDIO": "localhost:4250", "IA_LUX": "gemma-2-2b"}
    if os.path.exists(ENV_FILE):
        with open(ENV_FILE, "r") as f:
            for line in f:
                if line.strip() and not line.startswith("#") and "=" in line:
                    k, v = line.split("=", 1)
                    env[k.strip()] = v.strip().strip('"').strip("'")
    return env

def get_endpoint():
    target = load_env().get("KDF_STUDIO", "localhost:4250")
    return target if target.startswith("http") else f"http://{target}"

def is_online(url):
    try:
        with urllib.request.urlopen(f"{url}/health", timeout=0.4) as resp:
            return resp.status == 200
    except Exception:
        return False

def ensure_server():
    url = get_endpoint()
    if is_online(url): return url
    p = subprocess.Popen(["python3", SERVER_SCRIPT], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, preexec_fn=os.setpgrp)
    with open(PID_FILE, "w") as f: f.write(str(p.pid))
    for _ in range(15):
        time.sleep(0.3)
        if is_online(url): return url
    return None

def main():
    args = sys.argv[1:]
    if not args: return
    cmd = args[0].lower()
    if cmd == "status":
        print("ONLINE" if is_online(get_endpoint()) else "OFFLINE")
        return
    if cmd == "stop":
        if os.path.exists(PID_FILE):
            try:
                os.kill(int(open(PID_FILE).read().strip()), 15)
            except Exception:
                pass
            os.remove(PID_FILE)
        return
    if cmd == "start":
        ensure_server()
        return
    url = ensure_server()
    if not url:
        print("Error: Desconectado")
        sys.exit(1)
    prompt = " ".join(args[1:]) if cmd in ("ogot", "ia-lux") else " ".join(args)
    payload = json.dumps({"prompt": prompt}).encode("utf-8")
    req = urllib.request.Request(f"{url}/v1/chat/completions", data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=180) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            print(data.get("response", ""))
    except Exception as e:
        print(f"Error: {e}")

if __name__ == "__main__":
    main()
EOF
chmod +x "${LOCAL_BIN}/kdf-studio"

# 5. CREACIÓN DE ENLACES SIMBÓLICOS DE ALIAS
ln -sf "${LOCAL_BIN}/kdf-studio" "${LOCAL_BIN}/KDF-STUDIO"
ln -sf "${LOCAL_BIN}/kdf-studio" "${LOCAL_BIN}/IA-LuX"
ln -sf "${LOCAL_BIN}/kdf-studio" "${LOCAL_BIN}/ia-lux"
ln -sf "${LOCAL_BIN}/kdf-studio" "${LOCAL_BIN}/ogot"

# 6. CONFIGURACIÓN PERMANENTE EN BASHRC Y ZSHRC
for RC_FILE in "${TERMUX_HOME}/.bashrc" "${TERMUX_HOME}/.zshrc"; do
    if [ -f "$RC_FILE" ]; then
        if ! grep -q "ALIAS KDF-STUDIO & IA-LuX" "$RC_FILE"; then
            cat << 'EOF' >> "$RC_FILE"

# === ALIAS KDF-STUDIO & IA-LuX ===
alias KDF-STUDIO='kdf-studio'
alias kdf='kdf-studio'
alias ogot='kdf-studio ogot'
alias IA-LuX='kdf-studio ia-lux'
# =================================
EOF
        fi
    fi
done

echo "[✔] Configuración de KDF-STUDIO y alias completada exitosamente."
