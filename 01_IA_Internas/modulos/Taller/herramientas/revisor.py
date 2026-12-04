#!/usr/bin/env python3
# revisor.py - revisa los scripts de Enpresa-O: sintaxis, errores ocultos, puertos y conexiones repetidas
# Una línea con "# ok:" se acepta a propósito. Uso: python3 revisor.py
import ast, importlib.util, os, re, shutil, subprocess, sys

KDF_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))))
NUCLEO = os.path.join(KDF_ROOT, "01_IA_Internas", "modulos")
PERMITIDOS = {4442, 4443, 4444, 4445, 4446, 4447, 4448, 8080}
SALTAR = {".git", "__pycache__", "node_modules", ".gradle", "build", "_para_borrar", "APKs_Compiladas", "apk", "models", "vector_store"}
RE_PUERTO = re.compile(r"(?:localhost|127\.0\.0\.1|0\.0\.0\.0):(\d{2,5})|--port[ =](\d{2,5})|\bPORT\s*=\s*['\"]?(\d{2,5})")
RE_OCULTA = re.compile(r"\|\|\s*(true|:)(\s|;|$)|^\s*set\s+\+e\b")
SALIDA = []

def p(s=""):
    print(s)
    SALIDA.append(s)

def corto(r):
    return r.replace(os.path.expanduser("~"), "~")

def archivos(extensiones=(".py", ".sh")):
    for d, ds, fs in os.walk(KDF_ROOT):
        ds[:] = [x for x in ds if x not in SALTAR]
        for f in fs:
            if f.endswith(extensiones):
                r = os.path.join(d, f)
                try:
                    if os.path.getsize(r) < 1_000_000:
                        yield r
                except OSError:
                    continue

def sintaxis(ruta):
    try:
        if ruta.endswith(".py"):
            compile(open(ruta, encoding="utf-8", errors="replace").read(), ruta, "exec")
        elif ruta.endswith(".sh"):
            r = subprocess.run(["bash", "-n", ruta], capture_output=True, text=True)
            if r.returncode != 0:
                return (r.stderr.strip().splitlines() or ["error"])[0]
    except SyntaxError as e:
        return f"línea {e.lineno}: {e.msg}"
    except (ValueError, OSError) as e:
        return str(e)
    return None

def sintaxis_lista(rutas):
    fallos = []
    for r in rutas:
        if r.endswith((".py", ".sh")) and os.path.isfile(r):
            m = sintaxis(r)
            if m:
                fallos.append((r, m))
    return fallos

def ocultos(ruta):
    res = []
    try:
        texto = open(ruta, encoding="utf-8", errors="replace").read()
    except OSError:
        return res
    lineas = texto.splitlines()
    if ruta.endswith(".sh"):
        for i, l in enumerate(lineas, 1):
            if l.lstrip().startswith("#") or "# ok:" in l:
                continue
            if RE_OCULTA.search(l):
                res.append((i, l.strip()[:90]))
    else:
        try:
            arbol = ast.parse(texto)
        except SyntaxError:
            return res
        for n in ast.walk(arbol):
            if isinstance(n, ast.ExceptHandler) and len(n.body) == 1 and isinstance(n.body[0], (ast.Pass, ast.Continue)):
                if "# ok:" not in lineas[n.body[0].lineno - 1] and "# ok:" not in lineas[n.lineno - 1]:
                    res.append((n.lineno, lineas[n.lineno - 1].strip()[:90]))
    return res

def puertos(ruta):
    res = []
    try:
        for i, l in enumerate(open(ruta, encoding="utf-8", errors="replace"), 1):
            for m in RE_PUERTO.finditer(l):
                res.append((i, int(next(g for g in m.groups() if g)), l.strip()[:100]))
    except OSError:
        return res
    return res

def bloque(titulo, lineas, n=25):
    p(f"\n== {titulo} ({len(lineas)}) ==")
    for l in lineas[:n]:
        p("  " + l)
    if len(lineas) > n:
        p(f"  ... y {len(lineas) - n} más en ~/revisor_reporte.txt")
    SALIDA.extend("  " + l for l in lineas[n:])

def main():
    lista = list(archivos())
    p(f"Revisando {len(lista)} scripts de ~/KDF-LX-AO")
    fallos = sintaxis_lista(lista)
    ocu, viejos, por_puerto = {}, [], {}
    for r in lista:
        o = ocultos(r)
        if o:
            ocu[r] = o
        for ln, pt, txt in puertos(r):
            por_puerto.setdefault(pt, set()).add(r)
            if pt not in PERMITIDOS:
                viejos.append((r, ln, pt, txt))
    bloque("ERRORES DE SINTAXIS", [f"{corto(r)}: {m}" for r, m in fallos])
    bloque("ERRORES OCULTOS (|| true, set +e, except: pass)", [f"{corto(r)}:{ln}  {t}" for r, v in ocu.items() for ln, t in v])
    bloque("PUERTOS QUE NO SON DE INFINITY", [f"{corto(r)}:{ln}  puerto {pt}  {t}" for r, ln, pt, t in sorted(viejos, key=lambda x: (x[2], x[0]))])
    p("\n== CONEXIONES POR PUERTO (archivos que lo usan; centralizar en config.yaml) ==")
    for pt in sorted(PERMITIDOS):
        p(f"  {pt}: {len(por_puerto.get(pt, ()))} archivos")
    media = []
    for sub in ("Servidor/ui", "Infinity/chatbot"):
        base = os.path.join(NUCLEO, sub)
        for d, ds, fs in os.walk(base):
            ds[:] = [x for x in ds if x not in SALTAR]
            for f in fs:
                if f.endswith((".py", ".js", ".html", ".ts", ".yaml")):
                    r = os.path.join(d, f)
                    try:
                        for i, l in enumerate(open(r, encoding="utf-8", errors="replace"), 1):
                            if re.search(r"4447|/media|media_|MEDIA", l):
                                media.append(f"{corto(r)}:{i}  {l.strip()[:90]}")
                    except OSError:
                        continue
    bloque("INTEGRACIÓN 4445 <-> MEDIA 4447 (dónde el chat ya llama a media)", media, 15)
    nucleo_py = [r for r in lista if r.startswith(NUCLEO) and r.endswith(".py")]
    nucleo_sh = [r for r in lista if r.startswith(NUCLEO) and r.endswith(".sh")]
    if importlib.util.find_spec("pyflakes") and nucleo_py:
        r = subprocess.run([sys.executable, "-m", "pyflakes"] + nucleo_py, capture_output=True, text=True)
        bloque("PYFLAKES (núcleo de Infinity)", [corto(l) for l in r.stdout.splitlines()])
    if shutil.which("shellcheck") and nucleo_sh:
        r = subprocess.run(["shellcheck", "-S", "error", "-f", "gcc"] + nucleo_sh, capture_output=True, text=True)
        bloque("SHELLCHECK (núcleo de Infinity)", [corto(l) for l in r.stdout.splitlines()])
    nuc = sum(1 for r, _ in fallos if r.startswith(NUCLEO))
    p(f"\nRESUMEN: sintaxis {len(fallos)} (núcleo {nuc}) | archivos con errores ocultos {len(ocu)} | referencias a puertos ajenos {len(viejos)}")
    open(os.path.expanduser("~/revisor_reporte.txt"), "w").write("\n".join(SALIDA) + "\n")
    sys.exit(1 if nuc else 0)

if __name__ == "__main__":
    main()
