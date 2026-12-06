#!/usr/bin/env python3
import json, os, re, subprocess, sys, time, urllib.request
try:
    import readline
except ImportError:
    pass

from pathlib import Path

# El registro central descubre la raíz; no depender de la ubicación de terminal.py.
if os.getenv("INFINITY_MODULES_ROOT"):
    _modules_hint = Path(os.environ["INFINITY_MODULES_ROOT"]).expanduser().resolve()
else:
    _modules_hint = next(
        (parent for parent in Path(__file__).resolve().parents
         if (parent / "Infinity" / "registry.json").is_file() and (parent / "Servidor").is_dir()),
        None,
    )
if _modules_hint is None:
    raise RuntimeError("No se encontró Infinity/registry.json; ejecuta el comando Infinity o define INFINITY_MODULES_ROOT")
sys.path.insert(0, str(_modules_hint.parent))
from modulos.Infinity.registry import MODULES_ROOT, REGISTRY, module_path, service_url
from modulos.Infinity.libs import nube

MODULOS_DIR = str(MODULES_ROOT)
IA_DIR = str(MODULES_ROOT.parent)
KDF_ROOT = str(MODULES_ROOT.parent.parent)
INFINITY_CHAT_URL = service_url("infinity", "/chat")
SERVICE_PORTS = {key: int(value["port"]) for key, value in REGISTRY["services"].items()}
PUERTOS = {**SERVICE_PORTS, "termux-mcp": 8080}

ENPRESA = KDF_ROOT
MAX_MB = 25
ORO, PLATA, MORADO, NEG, FIN = "\033[38;5;178m", "\033[38;5;252m", "\033[38;5;97m", "\033[1m", "\033[0m"
PATRON = re.compile(r"ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|sk-[A-Za-z0-9_-]{20,}|AIza[0-9A-Za-z_-]{30,}|sb_secret_[A-Za-z0-9_-]{10,}|AQ\.[A-Za-z0-9_-]{30,}|xai-[A-Za-z0-9]{20,}|grok_[A-Za-z0-9]{10,}")
LOGO = r"""   .-~~~-.   .-~~~-.
  /       \ /       \
 |         X         |
  \       / \       /
   `-...-'   `-...-'"""

def modo():
    try:
        m = re.search(r"^mode:\s*(\w+)", open(str(module_path(*REGISTRY["entrypoints"]["config"].split("/")))).read(), re.M)
        return m.group(1) if m else "offline"
    except OSError:
        return "offline"

def salud(puerto):
    try:
        route = next(
            (spec.get("health", "/health") for spec in REGISTRY["services"].values() if int(spec["port"]) == int(puerto)),
            "/health",
        )
        urllib.request.urlopen(f"http://127.0.0.1:{puerto}{route}", timeout=1)
        return True
    except Exception:
        return False

def estado():
    return " ".join(f"{n}:{p}{'●' if salud(p) else '○'}" for n, p in PUERTOS.items())

def obtener_modulo(servicio, ruta):
    """Consulta un endpoint local registrado; inicia el módulo si está apagado."""
    try:
        with urllib.request.urlopen(service_url(servicio, ruta), timeout=2) as response:
            return json.load(response)
    except Exception:
        from modulos.Infinity.service_manager import start
        started = start(servicio)
        if started.get("status") not in {"started", "already_running", "starting"}:
            raise RuntimeError(started.get("detail") or started.get("status") or "No se pudo iniciar el módulo")
        deadline = time.monotonic() + 10
        last_error = None
        while time.monotonic() < deadline:
            try:
                with urllib.request.urlopen(service_url(servicio, ruta), timeout=2) as response:
                    return json.load(response)
            except Exception as exc:
                last_error = exc
                time.sleep(0.25)
        raise RuntimeError(f"Módulo iniciado pero endpoint aún no disponible: {last_error}")


def consultar_modulo(servicio, ruta):
    """Muestra datos locales de un módulo sin ejecutar acciones de escritura."""
    try:
        data = obtener_modulo(servicio, ruta)
        print(json.dumps(data, ensure_ascii=False, indent=2)[:20000])
    except Exception as exc:
        print(f"{servicio}: no disponible ({type(exc).__name__}: {exc})")

def nube_activa():
    try:
        nube.consultar("infinity_config", "select=clave", 1)
        return True
    except Exception:
        return False

def banner():
    print()
    for l in LOGO.splitlines():
        print(f"{ORO}{l}{FIN}")
    print(f"{NEG}{PLATA}  K D F - L U X   C L I{FIN}")
    print(f"{MORADO}  Infinity AO · Arquitecto Orquestador{FIN}")
    print(f"{MORADO}  {'─' * 40}{FIN}")
    print(f"{PLATA}  modo {ORO}{modo()}{PLATA} · nube {'●' if nube_activa() else '○'}{FIN}")
    print(f"{PLATA}  {estado()}{FIN}")
    print(f"{MORADO}  /ayuda para ver los comandos{FIN}")

def ejecutar(cmd, t=180):
    r = subprocess.run(cmd, capture_output=True, text=True, timeout=t)
    print((r.stdout + r.stderr).strip() or "listo")

def guardar():
    if not os.path.isdir(os.path.join(ENPRESA, ".git")):
        print("falta iniciar el repositorio KDF-LX-AO en", ENPRESA)
        return
    git = ["env", "-u", "GITHUB_TOKEN", "git", "-C", ENPRESA]
    r = subprocess.run(git + ["status", "--porcelain", "-z", "-uall"], capture_output=True, text=True)
    excluir = []
    for e in r.stdout.split("\0"):
        if len(e) < 4 or e[:2].strip() == "D":
            continue
        f = e[3:]
        ruta = os.path.join(ENPRESA, f)
        try:
            if not os.path.isfile(ruta):
                continue
            tam = os.path.getsize(ruta)
            if tam > MAX_MB * 1024 * 1024:
                excluir.append((f, "pesado"))
            elif tam < 5 * 1024 * 1024 and PATRON.search(open(ruta, "rb").read().decode("utf-8", "ignore")):
                excluir.append((f, "posible llave"))
        except OSError:
            pass
    if excluir:
        with open(os.path.join(ENPRESA, ".gitignore"), "a") as g:
            for f, _ in excluir:
                g.write("/" + f + "\n")
        for f, m in excluir:
            subprocess.run(git + ["rm", "-q", "--cached", "--ignore-unmatch", "--", f], capture_output=True)
            print(f"  no subido ({m}): {f}")
    subprocess.run(git + ["add", "-A"], capture_output=True)
    c = subprocess.run(git + ["commit", "-qm", "KDF-LX-AO: guardado automático"], capture_output=True, text=True)
    if "nothing to commit" in (c.stdout + c.stderr):
        print("sin cambios que guardar")
        return
    try:
        p = subprocess.run(git + ["push", "-q", "-u", "origin", "HEAD"], capture_output=True, text=True, timeout=300)
        ok = p.returncode == 0
        print("guardado en GitHub (KDF-LX-AO)" if ok else "push falló: " + p.stderr[-200:])
    except subprocess.TimeoutExpired:
        ok = False
        print("push tardó demasiado; queda guardado local y se sube la próxima vez")
    try:
        nube.bitacora("terminal", "guardar", {"ok": ok})
    except Exception:
        pass

def comando(linea):
    p = linea.split()
    c = p[0]
    if c == "/ayuda":
        print("/atajos  /estado  /modo offline|online  /skills  /herramientas  /studio  /taller  /terminal  /chatbot  /alpha  /osint <usuario>  /mcp start|stop <servicio>")
        print("/recordar [cubo:] <texto>  /buscar <palabra>  /cubos  /sincronizar  /nube  /radar  /guardar  /off  /salir")
    elif c == "/atajos":
        path = Path(__file__).with_name("atajos.json")
        try:
            shortcuts = json.loads(path.read_text(encoding="utf-8"))["atajos"]
            for shortcut in shortcuts:
                if shortcut.get("activo", True):
                    print(f"{shortcut['nombre']:<20} {shortcut['descripcion']}")
        except (OSError, ValueError, KeyError) as exc:
            print("No pude cargar el registro de atajos:", exc)
    elif c == "/estado":
        print(estado())
    elif c == "/modo" and len(p) == 2 and p[1] in ("offline", "online"):
        ejecutar(["bash", str(module_path(*REGISTRY["entrypoints"]["mode_switch"].split("/"))), p[1]])
    elif c == "/skills":
        d = str(module_path(*REGISTRY["entrypoints"]["skills"].split("/")))
        print("\n".join(sorted(os.listdir(d))) if os.path.isdir(d) else "sin skills")
    elif c == "/herramientas":
        for key in ("studio_tools", "taller_tools", "taller_herramientas"):
            sub = REGISTRY["entrypoints"][key]
            d = str(module_path(*sub.split("/")))
            print(f"{sub}: " + (", ".join(sorted(os.listdir(d))) if os.path.isdir(d) else "-"))
        try:
            with urllib.request.urlopen("http://127.0.0.1:%d/api/tools" % SERVICE_PORTS["alpha"], timeout=3) as response:
                data = json.load(response)
            print("Alpha: " + ", ".join(f"{tool['id']} [{tool['status']}]" for tool in data.get("tools", [])))
        except Exception:
            print("Alpha: servicio apagado (consulta /alpha al iniciarlo)")
    elif c == "/mcp" and len(p) == 3 and p[1] in ("start", "stop") and p[2] in SERVICE_PORTS:
        target = {"server": "inference", "llama": "inference", "ui": "infinity"}.get(p[2], p[2])
        ejecutar([sys.executable, "-m", "modulos.Infinity.service_manager", p[1], target])
    elif c == "/mcp" and len(p) == 3 and p[2] in ("8080", "termux-mcp"):
        print("termux-mcp 8080 es externo y no se inicia, detiene ni modifica desde Infinity.")
    elif c == "/recordar" and len(p) > 1:
        texto = linea.split(None, 1)[1]
        m = re.match(r"^(\w+):\s*(.+)$", texto)
        cubo, texto = (m.group(1), m.group(2)) if m else ("nota", texto)
        try:
            nube.recordar(texto, cubo)
            print(f"guardado en el cubo '{cubo}'")
        except Exception as e:
            print("nube:", e)
    elif c == "/buscar" and len(p) > 1:
        try:
            for f in nube.buscar_texto(p[1]) or []:
                print(f"- [{f['tipo']}] {f['contenido'][:150]}")
        except Exception as e:
            print("nube:", e)
    elif c == "/cubos":
        try:
            cuenta = {}
            for f in nube.consultar("infinity_memoria", "select=tipo", 5000):
                cuenta[f["tipo"]] = cuenta.get(f["tipo"], 0) + 1
            print(", ".join(f"{k}: {v}" for k, v in sorted(cuenta.items())) or "sin memorias todavía")
        except Exception as e:
            print("nube:", e)
    elif c == "/sincronizar":
        try:
            print("herramientas registradas:", nube.sincronizar(MODULOS_DIR))
        except Exception as e:
            print("nube:", e)
    elif c == "/nube":
        try:
            print("memorias:", len(nube.consultar("infinity_memoria", "select=id", 5000)),
                  " herramientas:", len(nube.consultar("infinity_herramientas", "select=nombre", 5000)))
        except Exception as e:
            print("nube:", e)
    elif c == "/radar":
        r = str(module_path(*REGISTRY["entrypoints"]["radar"].split("/")))
        if os.path.exists(r):
            subprocess.run(["python3", r] + p[1:])
        else:
            print("falta herramientas/radar.py")
    elif c == "/studio":
        consultar_modulo("studio", "/tool-catalog")
    elif c == "/taller":
        consultar_modulo("taller", "/tool-catalog")
    elif c == "/terminal":
        consultar_modulo("terminal", "/api/environment")
    elif c == "/chatbot":
        try:
            data = obtener_modulo("infinity", "/agent/tools")
            modules = {"Studio", "Taller", "Terminal", "Seguridad", "Archivos", "Memoria", "Inferencia", "Media", "Estudios", "Sistema"}
            tools = [item for item in data.get("tools", []) if item.get("module") in modules]
            print(json.dumps({"count": len(tools), "tools": tools}, ensure_ascii=False, indent=2)[:20000])
        except Exception as exc:
            print(f"Infinity Chatbot: no disponible ({type(exc).__name__}: {exc})")
    elif c == "/alpha":
        try:
            with urllib.request.urlopen("http://127.0.0.1:%d/api/tools" % SERVICE_PORTS["alpha"], timeout=3) as response:
                print(json.dumps(json.load(response), ensure_ascii=False, indent=2))
        except Exception as e:
            print("Alpha está apagado; inicia el módulo desde el catálogo Infinity o con service_manager start alpha:", e)
    elif c == "/osint" and len(p) == 2:
        if not re.fullmatch(r"[A-Za-z0-9_.-]{1,32}", p[1]):
            print("usuario no válido")
        elif input("Consultar sitios públicos por Internet para %s? [s/N] " % p[1]).strip().lower() not in ("s", "si", "sí"):
            print("consulta cancelada")
        else:
            try:
                body = json.dumps({"username": p[1], "confirm": True}).encode()
                req = urllib.request.Request("http://127.0.0.1:%d/api/osint/username" % SERVICE_PORTS["alpha"], body,
                                             {"Content-Type": "application/json"})
                with urllib.request.urlopen(req, timeout=90) as response:
                    print(json.dumps(json.load(response), ensure_ascii=False, indent=2))
            except Exception as e:
                print("OSINT:", e)
    elif c == "/guardar":
        guardar()
    elif c == "/off":
        ejecutar([sys.executable, "-m", "modulos.Infinity.service_manager", "stop-managed"])
        subprocess.run(["termux-wake-unlock"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        return False
    elif c == "/salir":
        return False
    else:
        print("comando no válido: /ayuda")
    return True

def preguntar(hist):
    cuerpo = json.dumps({"messages": hist, "max_tokens": 512}).encode()
    r = urllib.request.Request(INFINITY_CHAT_URL, cuerpo, {"Content-Type": "application/json"})
    return json.load(urllib.request.urlopen(r, timeout=300))["choices"][0]["message"]["content"]

def main():
    if "--guardar" in sys.argv:
        guardar()
        return
    banner()
    try:
        nube.bitacora("terminal", "inicio", {"modo": modo()})
    except Exception:
        pass
    hist = [{"role": "system", "content": "Eres KDF-LUX CLI (Infinity AO), asistente directo y breve. Responde en español."}]
    while True:
        try:
            t = input(f"\n{ORO}∞ ›{FIN} ").strip()
        except (EOFError, KeyboardInterrupt):
            break
        if not t:
            continue
        if t.startswith("/"):
            try:
                if not comando(t):
                    break
            except Exception as e:
                print("error:", e)
            continue
        hist.append({"role": "user", "content": t})
        try:
            a = preguntar(hist)
        except Exception as e:
            print("error:", e)
            hist.pop()
            continue
        hist.append({"role": "assistant", "content": a})
        print(f"{PLATA}{a}{FIN}")
    # Salir o cerrar stdin no debe crear commits ni publicar cambios.

if __name__ == "__main__":
    main()
