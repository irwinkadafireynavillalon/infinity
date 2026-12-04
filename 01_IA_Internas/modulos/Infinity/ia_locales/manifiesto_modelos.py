"""
manifiesto_modelos.py
Lista de los modelos que necesita Definitivo, por FUNCIÓN (no por tecnología).
Para cada uno dice: cómo se llama dentro del proyecto, qué archivos ya conocidos
pueden servir si ya están en el teléfono, de dónde bajarlo si no están, y cuánto
debe pesar COMO MÍNIMO para considerarlo un modelo de verdad.

Aviso honesto: las direcciones de descarga marcadas con "url_verificada": False
no se pudieron comprobar al escribir este archivo. Si alguna no existe, el
descargador lo detecta por el tamaño y avisa; no da el modelo por bueno.
"""

MODELOS = {
    "conversacion": {
        "nombre_proyecto": "ia-conversacion.gguf",
        "modelo_real": "Qwen2.5-1.5B-Instruct",
        "archivos_locales_conocidos": ["qwen2.5-1.5b-instruct-q4_k_m.gguf"],
        "url_descarga": "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
        "url_verificada": False,
        "tamano_minimo_bytes": 500_000_000,
    },
    "entender_texto": {
        "nombre_proyecto": "ia-entender_texto.gguf",
        "modelo_real": "paraphrase-multilingual-MiniLM-L12-v2",
        "archivos_locales_conocidos": ["paraphrase-multilingual-MiniLM-L12-118M-v2-Q8_0.gguf"],
        # Sin dirección confirmada: solo se usa una copia que ya esté en el teléfono.
        "url_descarga": None,
        "url_verificada": False,
        "tamano_minimo_bytes": 50_000_000,
    },
    "imagen": {
        "nombre_proyecto": "ia-imagen.gguf",
        "modelo_real": "Flux-Prompt-Enhance",
        "archivos_locales_conocidos": ["Flux-Prompt-Enhance.Q4_K_M.gguf"],
        "url_descarga": "https://huggingface.co/mradermacher/Flux-Prompt-Enhance-GGUF/resolve/main/Flux-Prompt-Enhance.Q4_K_M.gguf",
        "url_verificada": False,
        "tamano_minimo_bytes": 50_000_000,
    },
    # "video": pendiente de definir (ver ia_locales/modelos/LISTA_MODELOS.md)
}
