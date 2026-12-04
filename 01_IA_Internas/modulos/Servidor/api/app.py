import os
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
import httpx

app = FastAPI()

class ChatRequest(BaseModel):
    messages: list
    model: str | None = None

class EmbedRequest(BaseModel):
    texts: list[str]
    model: str | None = None

class RAGQueryRequest(BaseModel):
    query: str
    collection: str | None = None
    top_k: int = 5

@app.post("/chat")
async def chat_endpoint(req: ChatRequest):
    # Proxy to the llama-cpp server running on port 4444
    url = os.getenv("LLAMA_CHAT_URL", "http://localhost:4444/v1/chat/completions")
    payload = {"model": req.model or "default", "messages": req.messages}
    async with httpx.AsyncClient() as client:
        resp = await client.post(url, json=payload)
    if resp.status_code != 200:
        raise HTTPException(status_code=resp.status_code, detail=resp.text)
    return resp.json()

@app.post("/embed")
async def embed_endpoint(req: EmbedRequest):
    url = os.getenv("LLAMA_EMBED_URL", "http://localhost:4444/v1/embeddings")
    payload = {"model": req.model or "default", "input": req.texts}
    async with httpx.AsyncClient() as client:
        resp = await client.post(url, json=payload)
    if resp.status_code != 200:
        raise HTTPException(status_code=resp.status_code, detail=resp.text)
    return resp.json()

@app.get("/health")
def health():
    return {"status": "ok", "mode": os.getenv("KDF_AI_MODE", "offline")}

@app.post("/rag/query")
async def rag_query_endpoint(req: RAGQueryRequest):
    # Placeholder: integrate with a vector store (e.g., Milvus, FAISS) – not implemented yet.
    raise HTTPException(status_code=501, detail="RAG query not implemented")
