import json
import time
from pathlib import Path

import httpx

from modulos.Infinity.chatbot.agents.agent_embeddings import embed_texts
from modulos.Memoria.memory import add_document
from modulos.Seguridad.observability.log import record_event
from modulos.Memoria.vector_store.store import add_vector

MODULOS_DIR = Path(__file__).resolve().parents[2]
TASKS_FILE = Path(__file__).resolve().parent / "tasks.json"
OUTPUTS_DIR = MODULOS_DIR / "Media" / "outputs"

DEFAULT_TASKS = [
    {
        "id": "index_docs_rag",
        "name": "Indexar documentación Infinity en RAG y Base Vectorial",
        "description": "Lee README, guías y archivos clave de Infinity y los guarda con embeddings locales.",
        "last_run": None,
        "last_status": "pendiente",
    },
    {
        "id": "check_mcp_health",
        "name": "Auditoría MCP de todos los servicios",
        "description": "Verifica puertos 4442-4448 y registra el estado en Observabilidad.",
        "last_run": None,
        "last_status": "pendiente",
    },
    {
        "id": "cleanup_outputs",
        "name": "Limpiar archivos temporales de Media (>24h)",
        "description": "Elimina imágenes o vistas previas antiguas en Infinity/outputs.",
        "last_run": None,
        "last_status": "pendiente",
    },
]


def _load_tasks() -> list[dict]:
    if not TASKS_FILE.exists():
        _save_tasks(DEFAULT_TASKS)
        return list(DEFAULT_TASKS)
    try:
        return json.loads(TASKS_FILE.read_text(encoding="utf-8"))
    except Exception:
        return list(DEFAULT_TASKS)


def _save_tasks(tasks: list[dict]):
    TASKS_FILE.parent.mkdir(parents=True, exist_ok=True)
    TASKS_FILE.write_text(json.dumps(tasks, indent=2, ensure_ascii=False), encoding="utf-8")


def list_tasks() -> list[dict]:
    return _load_tasks()


async def run_task(task_id: str, confirm: bool = False) -> dict:
    tasks = _load_tasks()
    target = next((t for t in tasks if t["id"] == task_id), None)
    if not target:
        return {"status": "error", "detail": f"Tarea desconocida: {task_id}"}

    # La limpieza elimina archivos: nunca ejecutar sin confirmación explícita.
    if task_id == "cleanup_outputs" and not confirm:
        return {
            "status": "confirmation_required",
            "requires_confirmation": True,
            "detail": "La tarea eliminaría archivos de Media con más de 24 horas. Confirma antes de continuar.",
            "task": target,
        }

    t0 = time.time()
    result: dict = {}

    if task_id == "index_docs_rag":
        candidates = [
            BASE_DIR / "README.md",
            BASE_DIR / "README_ES.md",
            BASE_DIR / "design_overview.md",
            BASE_DIR / "config.yaml",
        ]
        indexed = 0
        for path in candidates:
            if path.is_file():
                text = path.read_text(encoding="utf-8", errors="ignore")[:2500]
                if text.strip():
                    emb = embed_texts([text])["embeddings"][0]
                    add_vector(f"doc:{path.name}", text, emb, {"source": str(path.name)})
                    add_document(f"doc:{path.name}", text)
                    indexed += 1
        result = {"status": "ok", "indexed_files": indexed}

    elif task_id == "check_mcp_health":
        ports = {
            "taller": 4442,
            "studio": 4443,
            "server": 4444,
            "ui": 4445,
            "api": 4446,
            "media": 4447,
            "memory": 4448,
        }
        statuses = {}
        async with httpx.AsyncClient(timeout=1.5) as client:
            for name, port in ports.items():
                try:
                    r = await client.get(f"http://127.0.0.1:{port}/health")
                    statuses[name] = "online" if r.status_code == 200 else f"http_{r.status_code}"
                except Exception:
                    statuses[name] = "offline"
        result = {"status": "ok", "services": statuses}

    elif task_id == "cleanup_outputs":
        removed = 0
        cutoff = time.time() - 86400
        if OUTPUTS_DIR.exists():
            for f in OUTPUTS_DIR.iterdir():
                if f.is_file() and f.stat().st_mtime < cutoff:
                    f.unlink(missing_ok=True)
                    removed += 1
        result = {"status": "ok", "removed_files": removed}

    target["last_run"] = time.strftime("%Y-%m-%d %H:%M:%S")
    target["last_status"] = result.get("status", "ok")
    _save_tasks(tasks)
    record_event("automation", f"Tarea {task_id}: {result}", latency_ms=(time.time() - t0) * 1000)
    return {"task": target, "result": result}
