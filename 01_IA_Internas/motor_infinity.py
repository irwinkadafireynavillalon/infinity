#!/usr/bin/env python3
"""Motor revisor de Infinity: sintaxis, puertos y conexiones. Solo libreria estandar.
Uso: python motor_infinity.py [carpeta] [--corregir]"""
import os, re, shutil, socket, subprocess, sys, time
from pathlib import Path

PERMITIDOS = {4444: "llama (API central)", 4445: "interfaz", 4447: "media", 8080: "termux-mcp"}
# puerto viejo -> destino propuesto (cada cambio se confirma)
VIEJOS = {"4250": "4444", "5000": "4445", "8888": "4445"}
EXT = {".py", ".sh", ".js", ".json", ".env", ".html", ".toml", ".yaml", ".yml"}
OMITIR = {".git", "node_modules", "__pycache__", "venv", ".venv", "models", "respaldos_motor",
          "TOOLSINSTALLERv3"}
# solo numeros usados como puerto (URL, host:puerto, port=, --port, -p)
PUERTO = re.compile(r"""((?:localhost|127\.0\.0\.1|0\.0\.0\.0|\$\{?HOST\}?|\{host\}):|\b\w*port\w*["']?\s*[=:,]\s*["']?|--port[= ]|\.listen\(\s*)(\d{4,5})\b""", re.I)

def permitido(puerto):
    # 444x/445x son derivados de 4444
    return puerto in PERMITIDOS or 4440 <= puerto <= 4459

def archivos(raiz):
    yo = Path(__file__).resolve()
    for base, dirs, nombres in os.walk(raiz):
        dirs[:] = [d for d in dirs if d not in OMITIR]
        for n in nombres:
            p = Path(base, n)
            if (p.suffix in EXT or n == ".bashrc") and not p.is_symlink() and p.resolve() != yo:
                yield p

def sintaxis(p, texto):
    if p.suffix == ".py":
        try:
            compile(texto, str(p), "exec")
        except SyntaxError as e:
            return f"linea {e.lineno}: {e.msg}"
        return None
    cmd = {".sh": ["bash", "-n"], ".js": ["node", "--check"], ".json": [sys.executable, "-m", "json.tool"]}.get(p.suffix)
    if not cmd:
        return None
    if not shutil.which(cmd[0]):
        return f"sin revisar: falta {cmd[0]}"
    r = subprocess.run(cmd + [str(p)], capture_output=True, text=True)
    return r.stderr.strip()[:300] if r.returncode else None

def main():
    args = [a for a in sys.argv[1:] if a != "--corregir"]
    corregir = "--corregir" in sys.argv
    raiz = Path(args[0] if args else ".").expanduser().resolve()
    if not raiz.is_dir():
        sys.exit(f"No existe la carpeta: {raiz}")
    respaldo = raiz / "respaldos_motor" / time.strftime("%Y%m%d-%H%M%S")
    errores = avisos = cambios = total = 0

    for p in archivos(raiz):
        total += 1
        rel = p.relative_to(raiz)
        try:
            texto = p.read_bytes().decode("utf-8")
        except (OSError, UnicodeDecodeError) as e:
            print(f"[ERROR] {rel}: no se pudo leer ({e})"); errores += 1; continue
        fallo = sintaxis(p, texto)
        if fallo:
            print(f"[SINTAXIS] {rel}: {fallo}"); errores += 1
        if "|| true" in texto:
            print(f"[AVISO] {rel}: usa '|| true' (oculta errores)"); avisos += 1
        lineas = texto.splitlines(keepends=True)
        tocado = False
        for i, linea in enumerate(lineas):
            malos = [m for m in PUERTO.finditer(linea) if not permitido(int(m[2]))]
            if not malos:
                continue
            nueva = PUERTO.sub(lambda m: m[1] + VIEJOS.get(m[2], m[2]), linea)
            print(f"[PUERTO] {rel}:{i+1}: {linea.strip()[:100]}"); avisos += 1
            if nueva == linea:
                print("         sin destino definido: revisalo a mano")
            elif corregir:
                if not os.access(p, os.W_OK):
                    print("         archivo bloqueado: no se toca")
                    continue
                print(f"   ->    {nueva.strip()[:100]}")
                if input("         aplicar? (si/no): ").strip().lower() in ("si", "sí"):
                    lineas[i] = nueva; tocado = True; cambios += 1
        if tocado:
            copia = respaldo / rel
            copia.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(p, copia)
            p.write_bytes("".join(lineas).encode("utf-8"))
            fallo = sintaxis(p, "".join(lineas))
            if fallo and not fallo.startswith("sin revisar"):
                print(f"[REVISA] {rel}: {fallo} (original en {copia})")

    print("\n-- Conexiones en 127.0.0.1 --")
    for puerto, uso in PERMITIDOS.items():
        with socket.socket() as s:
            s.settimeout(1)
            activo = s.connect_ex(("127.0.0.1", puerto)) == 0
        print(f"{puerto} {uso}: {'ACTIVO' if activo else 'apagado'}")
    print(f"\nArchivos: {total} | errores: {errores} | avisos: {avisos} | cambios: {cambios}")
    if cambios:
        print(f"Respaldos: {respaldo}")
    sys.exit(1 if errores else 0)

if __name__ == "__main__":
    main()
