import logging
import os
import httpx

from modulos.Infinity.chatbot.agents.agent_embeddings import embed_texts
from modulos.Infinity.libs import nube

logger = logging.getLogger(__name__)

LLAMA_RAG_URL = os.getenv("LLAMA_RAG_URL", "http://127.0.0.1:4445/rag/query")


def _uses_fallback(emb_result: dict) -> bool:
    return bool(emb_result.get("is_fallback")) or "fallback" in str(emb_result.get("model", "")).lower()


def rag_store(text: str, tipo: str = "nota", meta: dict | None = None) -> dict:
    emb = embed_texts([text])
    if _uses_fallback(emb):
        msg = "No se guardará en memoria: el embedding usa fallback-hash-384."
        logger.warning(msg)
        return {"saved": False, "reason": msg, "model": emb.get("model")}
    res = nube.recordar(text, tipo=tipo, meta=meta)
    return {"saved": True, "model": emb.get("model"), "result": res}


def rag_query(query: str, collection: str | None = None, top_k: int = 5):
    emb = embed_texts([query])
    if _uses_fallback(emb):
        msg = "Consulta usando fallback-hash-384: se omite comparación vectorial y se usa búsqueda por texto."
        logger.warning(msg)
        return {
            "mode": "text_fallback",
            "warning": msg,
            "model": emb.get("model"),
            "results": nube.buscar_texto(query, limite=top_k),
        }

    payload = {"query": query, "collection": collection, "top_k": top_k}
    response = httpx.post(LLAMA_RAG_URL, json=payload, timeout=httpx.Timeout(connect=5.0, read=30.0, write=10.0, pool=5.0))
    response.raise_for_status()
    return response.json()

if __name__ == "__main__":
    import json, sys
    q = sys.argv[1] if len(sys.argv) > 1 else ""
    print(rag_query(q))
