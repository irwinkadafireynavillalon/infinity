import json
import sys
import urllib.request

try:
    from llama_cpp import Llama
    HAS_LLAMA_CPP = True
except ImportError:
    HAS_LLAMA_CPP = False

# 1. Cargar el modelo en memoria (o usar servidor local :4250 si llama_cpp no está instalado)
MODEL_PATH = "gemma-2-2b-it-Q4_K_M.gguf"
llm = None
if HAS_LLAMA_CPP:
    print("Cargando modelo en memoria...")
    llm = Llama(
        model_path=MODEL_PATH,
        n_ctx=2048,      # Longitud del contexto (ajustar según tu RAM)
        n_threads=4,     # Número de núcleos de CPU a utilizar
        verbose=False    # Oculta los logs técnicos de inicialización
    )
    print("¡Modelo listo!\n")
else:
    print("llama_cpp no instalado; usando puente local http://127.0.0.1:4250.\n")

# 2. Historial de conversación
mensajes = [
    {
        "role": "system",
        "content": "Eres un asistente virtual inteligente, conciso y útil."
    }
]

# 3. Bucle interactivo por terminal
while True:
    try:
        user_input = input("Tú: ")
        if user_input.strip().lower() in ["salir", "exit", "quit"]:
            print("Cerrando sesión...")
            break

        if not user_input.strip():
            continue

        mensajes.append({"role": "user", "content": user_input})

        print("\nIA: ", end="", flush=True)

        if llm is not None:
            # Generación de respuesta en streaming (palabra por palabra)
            stream = llm.create_chat_completion(
                messages=mensajes,
                max_tokens=512,
                temperature=0.7,
                stream=True
            )

            respuesta_completa = ""
            for chunk in stream:
                delta = chunk["choices"][0].get("delta", {})
                contenido = delta.get("content", "")
                if contenido:
                    print(contenido, end="", flush=True)
                    respuesta_completa += contenido
        else:
            payload = json.dumps({"prompt": user_input}).encode("utf-8")
            req = urllib.request.Request("http://127.0.0.1:4250/v1/chat/completions", data=payload, headers={"Content-Type": "application/json"})
            with urllib.request.urlopen(req, timeout=120) as resp:
                data = json.loads(resp.read().decode("utf-8"))
                respuesta_completa = data.get("response") or data.get("choices", [{}])[0].get("message", {}).get("content", "")
            print(respuesta_completa, end="", flush=True)

        print("\n" + "-" * 40)
        mensajes.append({"role": "assistant", "content": respuesta_completa})

    except KeyboardInterrupt:
        print("\nSaliendo...")
        break
