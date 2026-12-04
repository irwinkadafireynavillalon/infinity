import os
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from .memory import add_document, search

app = FastAPI()

class AddDocRequest(BaseModel):
    id: str
    content: str

class SearchRequest(BaseModel):
    query: str
    limit: int = 10

@app.post("/add")
async def add_doc(req: AddDocRequest):
    try:
        add_document(req.id, req.content)
        return {"status": "ok"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/search")
async def search_docs(req: SearchRequest):
    try:
        results = search(req.query, req.limit)
        return {"results": results}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/health")
def health():
    return {"status": "ok", "mode": os.getenv("KDF_AI_MODE", "offline")}
