#!/usr/bin/env python3
# mapa.py - genera ~/KDF-LX-AO/MAPA.md: qué contiene y cómo se conecta (sin fechas: solo cambia si cambia el contenido)
import ast, os, re

KDF_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))))
NUCLEO = os.path.join(KDF_ROOT, "01_IA_Internas", "modulos")
SALTAR = {".git", "__pycache__", "node_modules", ".gradle", "build", "logs", "outputs", "vector_store", "models", "_para_borrar", "APKs_Compiladas"}

def leer(r):
    try:
        return open(r, encoding="utf-8", errors="replace").read()
    except OSError:
        return ""

def recorrer(base):
    for d, ds, fs in os.walk(base):
        ds[:] = sorted(x for x in ds if x not in SALTAR)
        for f in sorted(fs):
            yield os.path.join(d, f)

def descripcion(ruta):
    t = leer(ruta)
    if ruta.endswith(".py"):
        try:
            doc = ast.get_docstring(ast.parse(t))
            if doc:
                return doc.splitlines()[0][:90]
        except SyntaxError:
            return "(error de sintaxis)"
    for l in t.splitlines()[:4]:
        if l.startswith("#") and not l.startswith("#!"):
            return l.lstrip("# ").strip()[:90]
    return ""

def main():
    rel = lambda r: r.replace(KDF_ROOT + "/", "")
    out = ["# MAPA de KDF-LX-AO", "", "Generado automáticamente en cada guardado. La lógica fija está en LOGICA.md.", "", "## Carpetas"]
    for d in sorted(os.listdir(KDF_ROOT)):
        r = os.path.join(KDF_ROOT, d)
        if os.path.isdir(r) and d not in SALTAR and d != ".git":
            n = sum(1 for _ in recorrer(r))
            hijos = ", ".join(x for x in sorted(os.listdir(r)) if os.path.isdir(os.path.join(r, x)) and x not in SALTAR)[:120]
            out.append(f"- {d}/  ({n} archivos)  {hijos}")
    out += ["", "## Servicios y puertos de Servidor"]
    ctl = leer(os.path.join(NUCLEO, "Servidor", "mcp", "auto_controller.sh"))
    for svc, pt in sorted(set(re.findall(r'(\w+)\)\s+url="http://127\.0\.0\.1:(\d+)/health"', ctl)), key=lambda x: int(x[1])):
        out.append(f"- {svc}: {pt}")
    out.append("- termux-mcp: 8080")
    out += ["", "## Scripts del núcleo"]
    for r in recorrer(NUCLEO):
        if r.endswith(".sh"):
            out.append(f"- {rel(r)}  {descripcion(r)}")
    out += ["", "## Módulos Python del núcleo (funciones y clases)"]
    for r in recorrer(NUCLEO):
        if r.endswith(".py"):
            try:
                nombres = [n.name for n in ast.parse(leer(r)).body if isinstance(n, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef))]
            except SyntaxError:
                nombres = ["(error de sintaxis)"]
            out.append(f"- {rel(r)}: " + (", ".join(nombres[:14]) or "-"))
    out += ["", "## Herramientas y skills registrados"]
    for sub in ("Infinity/skills", "Taller/herramientas", "Studio/tools", "Taller/tools"):
        d = os.path.join(NUCLEO, sub)
        if os.path.isdir(d):
            out.append(f"- {sub}: " + ", ".join(sorted(x for x in os.listdir(d) if not x.startswith("."))))
    out += ["", "## Atajos de Termux"]
    for l in leer(os.path.expanduser("~/.bashrc")).splitlines():
        if l.startswith("# atajo:"):
            out.append("- " + l[8:].strip())
    nuevo = "\n".join(out) + "\n"
    destino = os.path.join(KDF_ROOT, "MAPA.md")
    if leer(destino) != nuevo:
        open(destino, "w", encoding="utf-8").write(nuevo)

if __name__ == "__main__":
    main()
