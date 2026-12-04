import os
from pathlib import Path
from llama_cpp import Llama

# Load the GGUF model specified by LLAMA_MODEL or fall back to first in models folder
def load_model():
    model_path = os.getenv("LLAMA_MODEL")
    if not model_path:
        models_dir = Path(__file__).resolve().parents[3] / "models" / "Modelos_GGUF"
        candidates = list(models_dir.glob("*.gguf"))
        if not candidates:
            raise FileNotFoundError("No GGUF model found in models directory and LLAMA_MODEL not set.")
        model_path = str(candidates[0])
        os.environ["LLAMA_MODEL"] = model_path
        print(f"Using default model {model_path}")
    return Llama(model_path=model_path, n_ctx=2048, n_threads=4)

# Singleton instance for reuse
_llama_instance = None

def get_llama():
    global _llama_instance
    if _llama_instance is None:
        _llama_instance = load_model()
    return _llama_instance
