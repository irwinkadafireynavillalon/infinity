import logging
import threading
import time
from collections import deque

logger = logging.getLogger("Infinity")
logger.setLevel(logging.INFO)
if not logger.handlers:
    handler = logging.StreamHandler()
    formatter = logging.Formatter("[%(asctime)s] %(levelname)s %(name)s: %(message)s")
    handler.setFormatter(formatter)
    logger.addHandler(handler)

_LOCK = threading.Lock()
_EVENTS: deque[dict] = deque(maxlen=120)
_METRICS = {
    "total_requests": 0,
    "chat_requests": 0,
    "rag_queries": 0,
    "media_requests": 0,
    "errors": 0,
    "model_usage": {},
}


def record_event(
    kind: str,
    detail: str,
    model: str | None = None,
    latency_ms: float | None = None,
    status: str = "ok",
):
    entry = {
        "ts": time.strftime("%Y-%m-%d %H:%M:%S"),
        "kind": kind,
        "detail": detail[:240],
        "model": model,
        "latency_ms": round(latency_ms, 1) if latency_ms is not None else None,
        "status": status,
    }
    with _LOCK:
        _EVENTS.appendleft(entry)
        _METRICS["total_requests"] += 1
        if kind == "chat":
            _METRICS["chat_requests"] += 1
        elif kind in ("rag", "embeddings"):
            _METRICS["rag_queries"] += 1
        elif kind == "media":
            _METRICS["media_requests"] += 1
        if status != "ok":
            _METRICS["errors"] += 1
        if model:
            _METRICS["model_usage"][model] = _METRICS["model_usage"].get(model, 0) + 1
    logger.info("[%s] %s model=%s status=%s", kind, detail[:120], model, status)


def get_observability_snapshot() -> dict:
    with _LOCK:
        return {
            "metrics": {
                **_METRICS,
                "model_usage": dict(_METRICS["model_usage"]),
            },
            "recent_events": list(_EVENTS)[:30],
        }
