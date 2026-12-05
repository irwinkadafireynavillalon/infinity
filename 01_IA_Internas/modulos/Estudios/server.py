"""Módulo Estudios: tutor local, sesiones, reglas y progreso."""
from __future__ import annotations

import os
import sqlite3
import time
import uuid
from contextlib import contextmanager
from pathlib import Path

import httpx
from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

from modulos.Infinity.capability_inventory import module_tools
from modulos.Infinity.model_registry import model_inventory, select_model_for_prompt
from modulos.Infinity.offline_cache import cache_status
from modulos.Infinity.registry import service_url
from modulos.Infinity.service_manager import start as start_service

ROOT = Path(__file__).resolve().parent
DB_PATH = Path(os.getenv("INFINITY_STUDIES_DB", Path.home() / ".local/share/infinity/estudios.sqlite3")).expanduser()
app = FastAPI(title="Infinity Estudios", version="1.0.0")
DEFAULT_RULES = [
    ("active_recall", "Recuperación activa", "Haz preguntas para recordar y explicar sin mirar apuntes."),
    ("spaced", "Repetición espaciada", "Sugiere repasos a 1, 3, 7 y 14 días según dificultad."),
    ("examples", "Ejemplos prácticos", "Conecta conceptos con ejercicios y situaciones reales."),
    ("feynman", "Técnica Feynman", "Pide explicar con palabras propias y corrige lagunas."),
    ("sources", "Fuentes y certeza", "Separa hechos, hipótesis y dudas; nunca inventes fuentes."),
]


@contextmanager
def _db():
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    connection = sqlite3.connect(str(DB_PATH), timeout=10)
    connection.row_factory = sqlite3.Row
    connection.execute("PRAGMA busy_timeout=5000")
    try:
        with connection:
            yield connection
    finally:
        connection.close()


def _initialize():
    with _db() as db:
        db.execute("PRAGMA journal_mode=WAL")
        db.execute("""CREATE TABLE IF NOT EXISTS sessions(
            id TEXT PRIMARY KEY,title TEXT NOT NULL,subject TEXT NOT NULL,goal TEXT NOT NULL DEFAULT '',
            status TEXT NOT NULL DEFAULT 'active',created_at REAL NOT NULL,updated_at REAL NOT NULL)""")
        db.execute("""CREATE TABLE IF NOT EXISTS notes(
            id TEXT PRIMARY KEY,session_id TEXT NOT NULL,role TEXT NOT NULL,content TEXT NOT NULL,created_at REAL NOT NULL)""")
        db.execute("""CREATE TABLE IF NOT EXISTS rules(
            id TEXT PRIMARY KEY,title TEXT NOT NULL,body TEXT NOT NULL,enabled INTEGER NOT NULL DEFAULT 1,created_at REAL NOT NULL)""")
        if db.execute("SELECT COUNT(*) FROM rules").fetchone()[0] == 0:
            now = time.time()
            db.executemany("INSERT INTO rules(id,title,body,enabled,created_at) VALUES(?,?,?,?,?)",
                           [(key,title,body,1,now) for key,title,body in DEFAULT_RULES])
    try:
        DB_PATH.chmod(0o600)
    except OSError:
        pass


_initialize()


class SessionRequest(BaseModel):
    title: str = Field(min_length=2, max_length=160)
    subject: str = Field(min_length=2, max_length=100)
    goal: str = Field(default="", max_length=2000)


class TutorRequest(BaseModel):
    question: str = Field(min_length=2, max_length=8000)
    session_id: str | None = None
    context: str = Field(default="", max_length=8000)
    model: str = "auto"


class NoteRequest(BaseModel):
    content: str = Field(min_length=1, max_length=12000)
    role: str = "note"


class RuleRequest(BaseModel):
    title: str = Field(min_length=2, max_length=120)
    body: str = Field(min_length=5, max_length=2000)


def _session(session_id: str):
    with _db() as db:
        row = db.execute("SELECT * FROM sessions WHERE id=?", (session_id,)).fetchone()
    if row is None:
        raise HTTPException(status_code=404, detail="Sesión de estudio no encontrada.")
    return dict(row)


def _rules():
    with _db() as db:
        rows = db.execute("SELECT * FROM rules WHERE enabled=1 ORDER BY created_at,title").fetchall()
    return [dict(row) for row in rows]


def _ensure_inference():
    started = start_service("inference")
    if started.get("status") not in {"started", "already_running", "starting"}:
        raise HTTPException(status_code=503, detail=started.get("detail") or "No se pudo iniciar la inferencia local.")


async def _ask_model(messages: list[dict], prompt: str, requested: str = "auto"):
    _ensure_inference()
    try:
        model, _ = select_model_for_prompt(prompt)
    except FileNotFoundError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    if requested not in {"", "auto", "default"}:
        from modulos.Infinity.model_registry import CHAT_PRIORITY, available_models
        name = Path(requested).name
        if name not in CHAT_PRIORITY or name not in available_models():
            raise HTTPException(status_code=400, detail="Modelo no disponible para chat.")
        model = name
    try:
        async with httpx.AsyncClient(timeout=180) as client:
            response = await client.post(service_url("inference", "/v1/chat/completions"),
                                         json={"model": model, "messages": messages, "temperature": 0.55, "stream": False})
            response.raise_for_status()
            data = response.json()
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=503, detail=f"Motor local no disponible: {type(exc).__name__}") from exc
    answer = str(data.get("choices", [{}])[0].get("message", {}).get("content") or "").strip()
    if not answer:
        raise HTTPException(status_code=502, detail="El modelo local no devolvió respuesta.")
    return answer, model


@app.get("/", response_class=HTMLResponse)
async def home():
    page = ROOT / "interface.html"
    if not page.is_file():
        raise HTTPException(status_code=404, detail="Interfaz Estudios no encontrada.")
    return page.read_text(encoding="utf-8")


@app.get("/health")
async def health():
    with _db() as db:
        db.execute("SELECT 1").fetchone()
    return {"status": "ok", "module": "estudios"}


@app.get("/capabilities")
async def capabilities():
    return {
        "module": "estudios", "tool_count": len(module_tools("estudios")),
        "tools": module_tools("estudios"),
        "source_references": [
            {"name":"DeepTutor","source":"LinguaFlow","status":"integrated"},
            {"name":"Rules / aprendizaje","source":"LinguaFlow","status":"integrated"},
            {"name":"Live Conversation + SpeechRecognition + TTS","source":"LinguaFlow","status":"browser_native"},
            {"name":"RiskScannerDialog","source":"LinguaFlow","status":"reference_only"},
            {"name":"VaultScreen","source":"LinguaFlow","status":"restricted_crypto_audit"},
            {"name":"CamouflageScreen","source":"LinguaFlow","status":"reference_only_no_process_hiding"}
        ],
        "policy":{"local_model_first":True,"stores_provider_secrets":False}
    }


@app.get("/offline-cache")
async def offline():
    return cache_status()


@app.get("/models")
async def models():
    return model_inventory()


@app.get("/sessions")
async def list_sessions(limit: int = 50):
    limit = max(1, min(limit, 100))
    with _db() as db:
        rows = db.execute("SELECT * FROM sessions ORDER BY updated_at DESC LIMIT ?", (limit,)).fetchall()
    return {"sessions":[dict(row) for row in rows]}


@app.post("/sessions")
async def create_session(body: SessionRequest):
    sid, now = uuid.uuid4().hex, time.time()
    with _db() as db:
        db.execute("INSERT INTO sessions(id,title,subject,goal,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?)",
                   (sid, body.title.strip(), body.subject.strip(), body.goal.strip(), "active", now, now))
    return _session(sid)


@app.get("/sessions/{session_id}")
async def session_detail(session_id: str):
    session = _session(session_id)
    with _db() as db:
        rows = db.execute("SELECT * FROM notes WHERE session_id=? ORDER BY created_at,id", (session_id,)).fetchall()
    session["notes"] = [dict(row) for row in rows]
    return session


@app.post("/sessions/{session_id}/notes")
async def add_note(session_id: str, body: NoteRequest):
    _session(session_id)
    note_id, now = uuid.uuid4().hex, time.time()
    with _db() as db:
        db.execute("INSERT INTO notes(id,session_id,role,content,created_at) VALUES(?,?,?,?,?)",
                   (note_id, session_id, body.role[:30], body.content.strip(), now))
        db.execute("UPDATE sessions SET updated_at=? WHERE id=?", (now, session_id))
    return {"id":note_id,"session_id":session_id,"saved":True,"created_at":now}


@app.post("/sessions/{session_id}/complete")
async def complete_session(session_id: str):
    _session(session_id)
    with _db() as db:
        db.execute("UPDATE sessions SET status='completed',updated_at=? WHERE id=?", (time.time(), session_id))
    return _session(session_id)


@app.post("/tutor/ask")
async def tutor_ask(body: TutorRequest):
    question = body.question.strip()
    session = _session(body.session_id) if body.session_id else None
    notes = []
    if session:
        with _db() as db:
            rows = db.execute("SELECT role,content FROM notes WHERE session_id=? ORDER BY created_at DESC LIMIT 12",
                              (session["id"],)).fetchall()
        notes = [dict(row) for row in reversed(rows)]
    rules_text = "\n".join(f"- {r['title']}: {r['body']}" for r in _rules())
    system = ("Eres el tutor de Estudios de Infinity. Enseña en español con rigor, claridad y ejemplos. "
              "Usa recuperación activa, ejemplos y técnica Feynman. Separa hechos de hipótesis; no inventes fuentes. "
              "Si falta contexto, dilo y termina con una pregunta breve para comprobar comprensión.\n\nREGLAS:\n"+rules_text)
    if session:
        system += f"\nSESIÓN: {session['title']} · MATERIA: {session['subject']} · OBJETIVO: {session['goal']}"
    if body.context.strip():
        system += "\nCONTEXTO:\n"+body.context.strip()
    answer, model = await _ask_model([{"role":"system","content":system},*notes,{"role":"user","content":question}], question, body.model)
    saved = []
    if session:
        now = time.time()
        with _db() as db:
            for role, content in (("user",question),("assistant",answer)):
                note_id = uuid.uuid4().hex
                db.execute("INSERT INTO notes(id,session_id,role,content,created_at) VALUES(?,?,?,?,?)",
                           (note_id,session["id"],role,content,now))
                saved.append(note_id)
            db.execute("UPDATE sessions SET updated_at=? WHERE id=?", (now,session["id"]))
    return {"answer":answer,"model":model,"session_id":session["id"] if session else None,"saved_note_ids":saved}


@app.post("/tutor/plan")
async def tutor_plan(body: TutorRequest):
    prompt = "Diseña un plan de estudio progresivo, con objetivos, bloques de práctica y repasos espaciados para: "+body.question.strip()
    if body.session_id:
        session = _session(body.session_id)
        prompt += f"\nMateria: {session['subject']}\nObjetivo: {session['goal']}"
    result = await tutor_ask(TutorRequest(question=prompt,session_id=body.session_id,context=body.context,model=body.model))
    result["kind"] = "study_plan"
    return result


@app.get("/rules")
async def list_rules():
    return {"rules":_rules()}


@app.post("/rules")
async def add_rule(body: RuleRequest):
    rule_id, now = uuid.uuid4().hex, time.time()
    with _db() as db:
        db.execute("INSERT INTO rules(id,title,body,enabled,created_at) VALUES(?,?,?,?,?)",
                   (rule_id,body.title.strip(),body.body.strip(),1,now))
    return {"id":rule_id,"title":body.title,"body":body.body,"enabled":True}


@app.get("/progress")
async def progress():
    with _db() as db:
        sessions = db.execute("SELECT COUNT(*) FROM sessions").fetchone()[0]
        notes = db.execute("SELECT COUNT(*) FROM notes").fetchone()[0]
        active = db.execute("SELECT COUNT(*) FROM sessions WHERE status='active'").fetchone()[0]
        subjects = db.execute("SELECT COUNT(DISTINCT subject) FROM sessions").fetchone()[0]
        recent = db.execute("SELECT title,subject,updated_at FROM sessions ORDER BY updated_at DESC LIMIT 5").fetchall()
    return {"sessions":sessions,"notes":notes,"active_sessions":active,"subjects":subjects,"recent":[dict(x) for x in recent]}
