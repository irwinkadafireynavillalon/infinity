#!/data/data/com.termux/files/usr/bin/bash
# Prueba real de Inferencia Infinity desde Android/Termux.
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
MODULES="$ROOT/01_IA_Internas"
export PYTHONPATH="$MODULES${PYTHONPATH:+:$PYTHONPATH}"
export INFINITY_N_CTX="${INFINITY_N_CTX:-1024}"
export INFINITY_THREADS="${INFINITY_THREADS:-2}"
export INFINITY_INFERENCE_TIMEOUT="${INFINITY_INFERENCE_TIMEOUT:-600}"

CLI=""
for candidate in llama-cli llama llama-completion; do
  if command -v "$candidate" >/dev/null 2>&1; then CLI="$(command -v "$candidate")"; break; fi
done
SERVER=""
if command -v llama-server >/dev/null 2>&1; then SERVER="$(command -v llama-server)"; fi
PYTHON_BINDING="$(python -c 'import importlib.util; print("yes" if importlib.util.find_spec("llama_cpp") else "no")' 2>/dev/null || echo no)"
if [[ -z "$CLI" && -z "$SERVER" && "$PYTHON_BINDING" != "yes" ]]; then
  echo "ERROR: falta llama-server, llama-cli y llama-cpp-python. En Termux: pkg install llama-cpp"
  exit 2
fi

echo "== Infinity Engine / Android Termux =="
if [[ -n "$CLI" ]]; then export INFINITY_LLAMA_CLI="$CLI"; fi
if [[ -n "$SERVER" ]]; then export INFINITY_LLAMA_SERVER="$SERVER"; fi
echo "CLI: ${CLI:-no disponible}"
echo "llama-server: ${SERVER:-no disponible}"
echo "Arquitectura: $(uname -m)"
echo "Python: $(python --version 2>&1)"
echo "Backends: llama-server, llama-cpp-python y llama-cli en detección automática"

# Mantener la conexión existente; start no interrumpe un servicio que ya está activo.
python -m modulos.Infinity.service_manager start inference
python - <<'PY'
import json
import time
import urllib.error
import urllib.request

base = "http://127.0.0.1:4444"
deadline = time.monotonic() + 20
while time.monotonic() < deadline:
    try:
        with urllib.request.urlopen(base + "/health", timeout=2) as response:
            health = json.loads(response.read().decode())
        break
    except Exception:
        time.sleep(0.5)
else:
    raise SystemExit("ERROR: Infinity Inference no respondió en 4444")

print("HEALTH:", json.dumps(health, ensure_ascii=False))
if health.get("service") != "infinity_inference":
    raise SystemExit("ERROR: el puerto 4444 no pertenece a Infinity Inference")
if health.get("backend") not in ("llama-server", "llama-cli", "llama-cpp-python"):
    raise SystemExit("ERROR: no está activo un backend compatible de llama.cpp")

with urllib.request.urlopen(base + "/v1/models", timeout=5) as response:
    models = json.loads(response.read().decode())
if not models.get("data"):
    raise SystemExit("ERROR: Infinity no detectó modelos GGUF")
print("MODELOS:", len(models["data"]))

payload = {
    "messages": [
        {"role": "system", "content": "Responde en español y de forma breve."},
        {"role": "user", "content": "Escribe únicamente este identificador, sin comillas ni explicaciones: INFINITY_ENGINE_OK"}
    ],
    "max_tokens": 24,
    "temperature": 0
}
request = urllib.request.Request(
    base + "/v1/chat/completions",
    data=json.dumps(payload).encode(),
    headers={"Content-Type": "application/json"},
    method="POST",
)
try:
    with urllib.request.urlopen(request, timeout=600) as response:
        result = json.loads(response.read().decode())
except urllib.error.HTTPError as error:
    print(error.read().decode("utf-8", "replace"))
    raise
answer = result["choices"][0]["message"]["content"]
print("RESPUESTA:", answer)
if "INFINITY_ENGINE_OK" not in answer:
    raise SystemExit("ERROR: hubo inferencia, pero la respuesta no contiene el identificador esperado. El motor no supera la prueba funcional.")
print("OK: Inferencia local real y respuesta funcional verificadas a través de Infinity 4444.")
PY
