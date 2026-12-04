import os
import httpx
from pathlib import Path

LLAMA_CHAT_URL = os.getenv("LLAMA_CHAT_URL", "http://localhost:4444/v1/chat/completions")

def chat(messages, model: str | None = None):
    payload = {"model": model or "default", "messages": messages}
    response = httpx.post(LLAMA_CHAT_URL, json=payload)
    response.raise_for_status()
    return response.json()

if __name__ == "__main__":
    # Simple CLI for testing
    import json, sys
    msgs = json.loads(sys.argv[1]) if len(sys.argv) > 1 else []
    print(chat(msgs))
