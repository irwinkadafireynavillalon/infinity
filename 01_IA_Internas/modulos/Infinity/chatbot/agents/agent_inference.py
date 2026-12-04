"""Cliente de inferencia local de Infinity hacia llama-server."""
import os
import httpx

LLAMA_CHAT_URL = os.getenv(
    "LLAMA_CHAT_URL",
    "http://127.0.0.1:4444/v1/chat/completions",
)
REQUEST_TIMEOUT = httpx.Timeout(connect=5.0, read=180.0, write=30.0, pool=5.0)


def chat(messages, model: str | None = None, *, timeout: httpx.Timeout = REQUEST_TIMEOUT):
    """Envía mensajes al motor local; no expone credenciales ni abre interfaces públicas."""
    payload = {"model": model or "default", "messages": messages}
    response = httpx.post(LLAMA_CHAT_URL, json=payload, timeout=timeout)
    response.raise_for_status()
    return response.json()


if __name__ == "__main__":
    import json
    import sys

    msgs = json.loads(sys.argv[1]) if len(sys.argv) > 1 else []
    print(json.dumps(chat(msgs), ensure_ascii=False))
