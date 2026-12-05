from __future__ import annotations

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

from modulos.Memoria.memory import add_document, count_documents, list_documents, search
from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.offline_cache import cache_status

app = FastAPI(title="Infinity Memoria", version="1.0.0")

class MemoryNote(BaseModel):
    id: str = Field(min_length=1, max_length=120)
    content: str = Field(min_length=1, max_length=20000)

class MemoryQuery(BaseModel):
    query: str = Field(min_length=1, max_length=2000)
    limit: int = Field(default=10, ge=1, le=50)

HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Infinity Memoria</title>
<style>
:root{color-scheme:dark;font:15px system-ui;background:#0b0b12;color:#f4f1f7}*{box-sizing:border-box}body{margin:0;padding:18px;max-width:1100px;margin:auto}h1,h2{color:#ffdf73}.card{background:#171520;border:1px solid #493b58;border-radius:14px;padding:15px;margin:14px 0}.muted{color:#aaa1b4}input,textarea{display:block;width:100%;margin:8px 0;padding:10px;border-radius:8px;border:1px solid #59476d;background:#0b0b12;color:#fff}textarea{min-height:110px}button{background:#e5c158;color:#17131f;border:0;padding:10px 14px;border-radius:9px;font-weight:800;margin:4px}pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#0b0b12;padding:12px;border-radius:9px}nav a{color:#ffdf73;margin-right:12px}
</style></head><body><header><h1>∞ Infinity · Memoria / RAG</h1><p class="muted">Busca, consulta y guarda conocimiento local para reutilizarlo desde los módulos de Infinity.</p><nav><a href="http://127.0.0.1:4445/">Chat Infinity</a><a href="http://127.0.0.1:4448/">Seguridad</a><a href="http://127.0.0.1:4449/">Sistema</a></nav></header>
<section class="card"><h2>Buscar en memoria</h2><input id="query" placeholder="Escribe qué quieres recordar o encontrar"><button id="search">Buscar</button><pre id="results">Todavía no hay resultados.</pre></section>
<section class="card"><h2>Guardar una nota</h2><input id="noteid" placeholder="Identificador de la nota"><textarea id="content" placeholder="Contenido que quieres guardar"></textarea><button id="save">Guardar en memoria</button><p id="save-status" class="muted"></p></section>
<section class="card"><h2>Documentos recientes</h2><button id="refresh">Actualizar</button><pre id="docs">Cargando…</pre></section>
<script>
async function searchMemory(){const r=await fetch('/search',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({query:document.getElementById('query').value,limit:10})});const d=await r.json();document.getElementById('results').textContent=JSON.stringify(d,null,2)}
async function refresh(){const [a,b]=await Promise.all([fetch('/documents').then(r=>r.json()),fetch('/stats').then(r=>r.json())]);document.getElementById('docs').textContent='Total: '+b.documents+'\n'+JSON.stringify(a.documents,null,2)}
document.getElementById('search').onclick=()=>searchMemory().catch(e=>alert(e.message));
document.getElementById('save').onclick=async()=>{const r=await fetch('/documents',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id:document.getElementById('noteid').value,content:document.getElementById('content').value})});const d=await r.json();document.getElementById('save-status').textContent=JSON.stringify(d);if(r.ok)refresh()};
document.getElementById('refresh').onclick=()=>refresh().catch(e=>alert(e.message));refresh().catch(e=>document.getElementById('docs').textContent=e.message);
</script><script>(function(){var s=document.createElement("script");s.src=location.protocol+"//"+location.hostname+":4445/static/module-assistant.js";s.dataset.module="memory";s.dataset.label="Memoria · RAG";document.head.appendChild(s)})();</script></body></html>"""

@app.get("/", response_class=HTMLResponse)
def home():
    return HTML

@app.get("/stats")
def stats():
    return {"documents": count_documents(), "store": "sqlite-fts5"}

@app.get("/documents")
def documents():
    return {"documents": list_documents(limit=50)}

@app.post("/documents")
def save_document(note: MemoryNote):
    add_document(note.id.strip(), note.content.strip())
    return {"status": "saved", "id": note.id.strip(), "total": count_documents()}

@app.post("/search")
def search_documents(req: MemoryQuery):
    return {"query": req.query, "results": search(req.query, limit=req.limit)}

@app.get("/health")
def health():
    return {"status": "ok", "service": "memory", "documents": count_documents()}


@app.get("/capabilities")
def capabilities():
    items = module_tools("memoria")
    return {"module": "memoria", "tool_count": len(items), "tools": items,
            "policy": {"discovery_executes_code": False, "execution_requires_permission": True}}


@app.get("/offline-cache")
def offline_cache():
    return cache_status()
