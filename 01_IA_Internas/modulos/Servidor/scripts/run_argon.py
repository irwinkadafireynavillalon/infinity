import asyncio
import os
import sys
import time

from google import genai

MODEL = os.environ.get("GEMINI_MODEL", "gemini-4-argon")
PROMPT = "Hola, confirma conexion."


async def main() -> int:
    key = os.environ.get("GEMINI_API_KEY")
    if not key:
        print("Falta GEMINI_API_KEY", file=sys.stderr)
        return 1

    client = genai.Client(api_key=key)
    t0 = time.perf_counter()
    try:
        r = await asyncio.wait_for(
            client.aio.models.generate_content(model=MODEL, contents=PROMPT),
            timeout=20,
        )
    except asyncio.TimeoutError:
        print("Timeout (20s)", file=sys.stderr)
        return 2
    except Exception as e:
        print(f"Error [{MODEL}]: {e}", file=sys.stderr)
        return 3

    print(f"{r.text}\n({time.perf_counter() - t0:.2f}s)")
    return 0


if __name__ == "__main__":
    sys.exit(asyncio.run(main()))
