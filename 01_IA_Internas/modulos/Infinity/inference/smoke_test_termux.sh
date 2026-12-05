#!/data/data/com.termux/files/usr/bin/bash
# Prueba real de Inferencia Infinity desde Android/Termux.
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
MODULES="$ROOT/01_IA_Internas"
export PYTHONPATH="$MODULES${PYTHONPATH:+:$PYTHONPATH}"
export INFINITY_N_CTX="${INFINITY_N_CTX:-1024}"
export INFINITY_THREADS="${INFINITY_THREADS:-2}"
export INFINITY_INFERENCE_TIMEOUT="${INFINITY_INFERENCE_TIMEOUT:-600}"
# El smoke test nunca debe heredar ni permitir el servidor antiguo.
export INFINITY_ALLOW_LEGACY_LLAMA_SERVER=0

CLI=""
for candidate in llama-cli llama llama-completion; do
  if command -v "$candidate" >/dev/null 2>&1; then CLI="$(command -v "$candidate")"; break; fi
done
if [[ -z "$CLI" ]]; then
  echo "ERROR: falta llama-cli. Instálalo en Termux con: pkg install llama-cpp"
  exit 2
fi

echo "== Infinity Engine / Android Termux =="
export INFINITY_LLAMA_CLI="$CLI"
echo "CLI: $CLI"
echo "Arquitectura: $(uname -m)"
echo "Python: $(python --version 2>&1)"
echo "Backend heredado: desactivado"

# Reciclar el proceso para garantizar que lee el código y entorno actuales.
python -m modulos.Infinity.service_manager stop inference || true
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
if health.get("backend") not in ("llama-cli", "llama-cpp-python"):
    raise SystemExit("ERROR: no está activo el motor autónomo llama-cli/llama-cpp-python")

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
