# nube.py - Infinity <-> Supabase por REST (solo biblioteca estándar)
import json
import os
import urllib.parse
import urllib.request
from pathlib import Path
from modulos.Infinity.registry import MODULES_ROOT, module_path

MODULOS_DIR = MODULES_ROOT
IA_DIR = MODULES_ROOT.parent
ENV_CANDIDATES = [
    module_path("Servidor", "config", ".env"),
    IA_DIR / ".env",
    IA_DIR.parent / ".env",
    Path.home() / ".env",
]


def _env():
    d = dict(os.environ)
    for env_path in ENV_CANDIDATES:
        if env_path.is_file():
            for l in env_path.read_text(encoding="utf-8", errors="ignore").splitlines():
                if "=" in l and not l.strip().startswith("#"):
                    k, v = l.strip().split("=", 1)
                    d.setdefault(k, v)
    d["KEY"] = d.get("SUPABASE_PUBLISHABLE_KEY") or d.get("SUPABASE_KEY") or d.get("SUPABASE_SECRET_KEY", "")
    return d


def _pedir(metodo, ruta, cuerpo=None, prefer="return=representation"):
    e = _env()
    r = urllib.request.Request(
        f"{e['SUPABASE_URL']}/rest/v1/{ruta}",
        json.dumps(cuerpo).encode() if cuerpo is not None else None,
        method=metodo,
        headers={
            "User-Agent": "infinity/1.0",
            "apikey": e["KEY"],
            "Content-Type": "application/json",
            "Prefer": prefer,
        },
    )
    return json.load(urllib.request.urlopen(r, timeout=20))


def insertar(tabla, fila):
    return _pedir("POST", tabla, fila)


def consultar(tabla, filtro="", limite=20):
    return _pedir("GET", f"{tabla}?{filtro}&limit={limite}")


def bitacora(origen, accion, detalle=None):
    return insertar("infinity_bitacora", {"origen": origen, "accion": accion, "detalle": detalle or {}})


def recordar(texto, tipo="nota", meta=None):
    return insertar("infinity_memoria", {"tipo": tipo, "contenido": texto, "meta": meta or {}})


def buscar_texto(palabra, limite=5):
    return consultar("infinity_memoria", "contenido=ilike." + urllib.parse.quote(f"*{palabra}*"), limite)


def sincronizar(raiz=None):
    base = Path(raiz) if raiz else MODULOS_DIR
    filas = []

    def listar(sub, cat, prefijo, solo_sh=False):
        d = base / sub
        if d.is_dir():
            for x in sorted(os.listdir(d)):
                if x.startswith(".") or (solo_sh and not x.endswith(".sh")):
                    continue
                filas.append({"nombre": f"{prefijo}/{x}", "categoria": cat, "comando": str(Path(sub) / x)})

    listar("Infinity/skills", "skill", "skill")
    listar("Studio/tools", "herramienta", "studio")
    listar("Taller/tools", "herramienta", "taller")
    listar("Taller/herramientas", "herramienta", "herr")
    listar("Servidor/mcp", "mcp", "mcp", True)
    if filas:
        e = _env()
        urllib.request.urlopen(
            urllib.request.Request(
                f"{e['SUPABASE_URL']}/rest/v1/infinity_herramientas?on_conflict=nombre",
                json.dumps(filas).encode(),
                method="POST",
                headers={
                    "User-Agent": "infinity/1.0",
                    "apikey": e["KEY"],
                    "Content-Type": "application/json",
                    "Prefer": "resolution=merge-duplicates,return=minimal",
                },
            ),
            timeout=20,
        )
    return len(filas)
