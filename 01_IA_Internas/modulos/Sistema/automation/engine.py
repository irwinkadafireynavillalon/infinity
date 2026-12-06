import hashlib
import json
import socket
import stat
import time
from pathlib import Path

import httpx

from modulos.Memoria.memory import add_document
from modulos.Seguridad.observability.log import record_event
from modulos.Infinity.service_manager import all_status

BASE_DIR = Path(__file__).resolve().parents[4]
MODULOS_DIR = Path(__file__).resolve().parents[2]
TASKS_FILE = Path(__file__).resolve().parent / "tasks.json"
OUTPUTS_DIR = MODULOS_DIR / "Media" / "outputs"

DEFAULT_TASKS = [
    {
        "id": "index_docs_rag",
        "name": "Indexar documentación Infinity en memoria local",
        "description": "Lee guías del proyecto y las guarda en el índice de texto local.",
        "last_run": None,
        "last_status": "pendiente",
    },
    {
        "id": "check_mcp_health",
        "name": "Auditoría MCP de todos los servicios",
        "description": "Verifica el estado de todos los servicios registrados en Infinity y registra el resultado en Observabilidad.",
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


def task_plan(task_id: str) -> dict:
    tasks = _load_tasks()
    target = next((t for t in tasks if t["id"] == task_id), None)
    if not target:
        return {"status": "error", "detail": f"Tarea desconocida: {task_id}"}
    preview: dict = {}
    requires_confirmation = task_id == "cleanup_outputs"
    if requires_confirmation:
        cutoff = time.time() - 86400
        files = []
        if OUTPUTS_DIR.exists():
            for item in sorted(OUTPUTS_DIR.iterdir(), key=lambda path: path.name):
                try:
                    info = item.lstat()
                    if stat.S_ISREG(info.st_mode) and info.st_mtime < cutoff:
                        files.append({
                            "name": item.name,
                            "size_bytes": info.st_size,
                            "mtime_ns": info.st_mtime_ns,
                            "device": info.st_dev,
                            "inode": info.st_ino,
                        })
                except OSError:
                    continue
        preview = {"files": files, "count": len(files)}
    return {
        "status": "plan_ready",
        "task_id": task_id,
        "summary": target.get("description", target.get("name", task_id)),
        "requires_confirmation": requires_confirmation,
        "preview": preview,
    }


def _plan_token(plan: dict) -> str:
    canonical = json.dumps(plan, sort_keys=True, ensure_ascii=False).encode("utf-8")
    return hashlib.sha256(canonical).hexdigest()


def task_plan_with_token(task_id: str) -> dict:
    plan = task_plan(task_id)
    if plan.get("status") == "plan_ready":
        plan["plan_token"] = _plan_token(plan)
    return plan


def _matches_planned_file(path: Path, planned: dict, cutoff: float) -> bool:
    try:
        info = path.lstat()
    except OSError:
        return False
    return (
        stat.S_ISREG(info.st_mode)
        and info.st_mtime < cutoff
        and info.st_size == planned.get("size_bytes")
        and info.st_mtime_ns == planned.get("mtime_ns")
        and info.st_dev == planned.get("device")
        and info.st_ino == planned.get("inode")
    )


async def run_task(task_id: str, confirm: bool = False, plan_token: str | None = None) -> dict:
    tasks = _load_tasks()
    target = next((t for t in tasks if t["id"] == task_id), None)
    if not target:
        return {"status": "error", "detail": f"Tarea desconocida: {task_id}"}

    plan = task_plan(task_id)
    expected_token = _plan_token(plan)
    if plan_token and plan_token != expected_token:
        return {"status": "plan_changed", "detail": "El plan cambió; solicita una vista previa nueva.", "plan": plan}

    # La limpieza elimina archivos: nunca ejecutar sin confirmación y plan vigente.
    if task_id == "cleanup_outputs" and not confirm:
        return {
            "status": "confirmation_required",
            "requires_confirmation": True,
            "detail": "La tarea eliminaría archivos de Media con más de 24 horas. Confirma antes de continuar.",
            "task": target,
            "plan": plan,
        }
    if task_id == "cleanup_outputs" and plan_token != expected_token:
        return {"status": "plan_changed", "detail": "Se requiere el token del plan actual para eliminar archivos.", "plan": plan}

    t0 = time.time()
    result: dict = {}

    if task_id == "index_docs_rag":
        candidates = [
            BASE_DIR / "README.md",
            BASE_DIR / "README_ES.md",
            BASE_DIR / "01_IA_Internas" / "ESTADO.md",
            BASE_DIR / "01_IA_Internas" / "modulos" / "Infinity" / "ROADMAP.md",
        ]
        indexed = 0
        for path in candidates:
            if path.is_file():
                text = path.read_text(encoding="utf-8", errors="ignore")[:2500]
                if text.strip():
                    add_document(f"doc:{path.name}", text)
                    indexed += 1
        result = {"status": "ok", "indexed_files": indexed}

    elif task_id == "check_mcp_health":
        services = await __import__("asyncio").to_thread(all_status)
        external_mcp = False
        try:
            with socket.create_connection(("127.0.0.1", 8080), timeout=0.5):
                external_mcp = True
        except OSError:
            pass
        result = {
            "status": "ok",
            "services": {
                item["id"]: {
                    "status": item["status"],
                    "port": item["port"],
                    "managed_by_infinity": item["managed_by_infinity"],
                }
                for item in services
            },
            "termux_mcp_8080": "online" if external_mcp else "offline",
        }

    elif task_id == "cleanup_outputs":
        cutoff = time.time() - 86400
        planned_files = plan.get("preview", {}).get("files", [])
        # Valida primero todo el conjunto: si el plan ya quedó obsoleto no borra nada.
        if any(not _matches_planned_file(OUTPUTS_DIR / item["name"], item, cutoff)
               for item in planned_files):
            return {"status": "plan_changed", "detail": "Un archivo del plan cambió; no se realizó la limpieza.", "plan": task_plan(task_id)}
        removed_names = []
        for item in planned_files:
            target_path = OUTPUTS_DIR / item["name"]
            # Revalida justo antes de unlink para no eliminar contenido reemplazado.
            if not _matches_planned_file(target_path, item, cutoff):
                return {
                    "status": "plan_changed",
                    "detail": "Un archivo cambió durante la limpieza; se abortó el resto.",
                    "removed_files": removed_names,
                    "plan": task_plan(task_id),
                }
            try:
                target_path.unlink()
            except OSError as exc:
                return {
                    "status": "plan_changed",
                    "detail": f"No se pudo eliminar de forma segura {item['name']}: {exc}",
                    "removed_files": removed_names,
                    "plan": task_plan(task_id),
                }
            removed_names.append(item["name"])
        result = {"status": "ok", "removed_files": len(removed_names), "files": removed_names}

    target["last_run"] = time.strftime("%Y-%m-%d %H:%M:%S")
    target["last_status"] = result.get("status", "ok")
    _save_tasks(tasks)
    record_event("automation", f"Tarea {task_id}: {result}", latency_ms=(time.time() - t0) * 1000)
    return {"task": target, "result": result}
