# Local AI System

This directory contains a self‑contained local AI stack built on **llama‑cpp** and **FastAPI**.

## Structure
```
local_ai/
├─ run_server.sh          # Starts llama‑cpp server on port 4444
├─ api/
│   └─ app.py            # FastAPI wrapper exposing /chat, /embed, /rag
├─ agents/
│   ├─ agent_inference.py   # Calls /chat endpoint
│   └─ agent_rag.py         # Calls /rag endpoint
├─ mcp/
│   └─ mcp_controller.sh    # Minimal MCP controller (port 8080)
├─ vector_store/          # Persistent ChromaDB store
└─ README.md
```

## Quick start
```bash
cd local_ai
./run_server.sh &   # starts llama‑cpp on 4444
uvicorn api.app:app --host 0.0.0.0 --port 8000 &   # FastAPI (optional)
```

For full usage see the detailed guide in the docs.
