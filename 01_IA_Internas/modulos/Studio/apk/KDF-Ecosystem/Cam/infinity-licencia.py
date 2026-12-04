#!/usr/bin/env python3
"""Infinity · licencias y buzón de feedback para Infinity Cam.

Instalar en Termux:
    pkg install python python-cryptography
    cp infinity-licencia.py ~/bin/infinity-licencia && chmod +x ~/bin/infinity-licencia

Uso:
    infinity-licencia emitir --device ID --plan lifetime
    infinity-licencia emitir --device ID --plan monthly            # 30 días
    infinity-licencia emitir --device ID --plan yearly             # 365 días
    infinity-licencia emitir --device ID --plan trial --dias 7
    infinity-licencia verificar IC1.xxxxx.yyyyy
    infinity-licencia rotar                                        # nueva llave (pega la pública en la app)
    infinity-licencia feedback-server [--port 4446]                # buzón: guarda lo que manda la app
    infinity-licencia feedback [N]                                 # lee los últimos N mensajes

El ID de dispositivo lo ve el cliente en Ajustes → Licencia Pro (botón copiar).
"""
import argparse
import base64
import json
import os
import sys
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

from cryptography.hazmat.primitives import serialization as ser
from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey

HOME = Path(os.environ.get("INFINITY_HOME", Path.home() / ".infinity"))
KEY_FILE = HOME / "licencia" / "clave_privada.b64"
FB_FILE = HOME / "feedback" / "feedback.jsonl"
LOG_FILE = HOME / "licencia" / "emitidas.jsonl"
# Llave inicial (coincide con la pública incluida en la app). Cámbiala con `rotar`.
DEFAULT_SEED = "pPZtt8ISiu97EVaBjGwVuiNU/Q7+mzxMvNN2+M4vgbw="
DAYS = {"monthly": 30, "yearly": 365, "trial": 7}


def b64u(b: bytes) -> str:
    return base64.urlsafe_b64encode(b).decode().rstrip("=")


def load_key() -> Ed25519PrivateKey:
    KEY_FILE.parent.mkdir(parents=True, exist_ok=True)
    if not KEY_FILE.exists():
        KEY_FILE.write_text(DEFAULT_SEED)
        KEY_FILE.chmod(0o600)
    return Ed25519PrivateKey.from_private_bytes(base64.b64decode(KEY_FILE.read_text().strip()))


def pub_b64(k: Ed25519PrivateKey) -> str:
    raw = k.public_key().public_bytes(ser.Encoding.Raw, ser.PublicFormat.Raw)
    return base64.b64encode(raw).decode()


def emitir(a):
    k = load_key()
    exp = 0
    if a.plan != "lifetime":
        dias = a.dias or DAYS[a.plan]
        exp = int(time.time()) + dias * 86400
    if a.device == "*":
        print("AVISO: la clave '*' sirve en cualquier dispositivo; úsala solo para pruebas.", file=sys.stderr)
    payload = json.dumps({"dev": a.device, "plan": a.plan, "exp": exp, "iat": int(time.time())}, separators=(",", ":")).encode()
    token = f"IC1.{b64u(payload)}.{b64u(k.sign(payload))}"
    print(token)
    # Trazabilidad (solo se agrega, nunca se borra). No guarda la clave, solo quién/qué/cuándo.
    LOG_FILE.parent.mkdir(parents=True, exist_ok=True)
    with LOG_FILE.open("a") as f:
        f.write(json.dumps({"ts": int(time.time()), "dev": a.device, "plan": a.plan, "exp": exp}) + "\n")
    try:
        os.system(f"command -v termux-clipboard-set >/dev/null && printf %s '{token}' | termux-clipboard-set")
    except Exception:
        pass


def verificar(a):
    k = load_key()
    try:
        _, p, s = a.token.strip().split(".")
        pad = lambda x: x + "=" * (-len(x) % 4)
        msg = base64.urlsafe_b64decode(pad(p))
        k.public_key().verify(base64.urlsafe_b64decode(pad(s)), msg)
        print("VÁLIDA:", msg.decode())
    except Exception as e:
        print("NO VÁLIDA", e)
        sys.exit(1)


def rotar(a):
    if not a.si:
        print("Esto reemplaza la llave de licencias (la actual se respalda, no se borra).")
        print("Confirma con:  infinity-licencia rotar --si")
        sys.exit(1)
    k = Ed25519PrivateKey.generate()
    KEY_FILE.parent.mkdir(parents=True, exist_ok=True)
    if KEY_FILE.exists():
        bak = KEY_FILE.with_name(f"clave_privada.{int(time.time())}.bak")
        bak.write_text(KEY_FILE.read_text())
        bak.chmod(0o600)
        print("Respaldo de la llave anterior:", bak)
    seed = k.private_bytes(ser.Encoding.Raw, ser.PrivateFormat.Raw, ser.NoEncryption())
    KEY_FILE.write_text(base64.b64encode(seed).decode())
    KEY_FILE.chmod(0o600)
    print("Nueva llave creada. Pega esta PÚBLICA en lib/core/license_key.dart y recompila la app:")
    print(pub_b64(k))
    print("(Las licencias emitidas con la llave anterior dejarán de funcionar en la app nueva.)")


class FB(BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get("Content-Length", 0))
        try:
            data = json.loads(self.rfile.read(n))
            data["recibido"] = time.strftime("%Y-%m-%dT%H:%M:%S")
            FB_FILE.parent.mkdir(parents=True, exist_ok=True)
            with FB_FILE.open("a") as f:
                f.write(json.dumps(data, ensure_ascii=False) + "\n")
            self.send_response(200)
        except Exception:
            self.send_response(400)
        self.end_headers()

    def log_message(self, *a):
        pass


def fb_server(a):
    print(f"Buzón de feedback en http://127.0.0.1:{a.port}/feedback  →  {FB_FILE}")
    HTTPServer(("127.0.0.1", a.port), FB).serve_forever()


def fb_leer(a):
    if not FB_FILE.exists():
        print("Sin feedback todavía.")
        return
    for line in FB_FILE.read_text().splitlines()[-a.n:]:
        d = json.loads(line)
        print(f"[{d.get('recibido','')}] ★{d.get('rating')} v{d.get('ver')} {d.get('plan')} · {d.get('text')}")
        if d.get("errors"):
            print("   errores:", d["errors"][-300:].replace("\n", " | "))


def main():
    ap = argparse.ArgumentParser(description="Licencias y feedback de Infinity Cam")
    sp = ap.add_subparsers(dest="cmd", required=True)
    e = sp.add_parser("emitir")
    e.add_argument("--device", required=True)
    e.add_argument("--plan", choices=["lifetime", "monthly", "yearly", "trial"], default="lifetime")
    e.add_argument("--dias", type=int)
    e.set_defaults(f=emitir)
    v = sp.add_parser("verificar")
    v.add_argument("token")
    v.set_defaults(f=verificar)
    ro = sp.add_parser("rotar")
    ro.add_argument("--si", action="store_true", help="confirmar el cambio de llave")
    ro.set_defaults(f=rotar)
    s = sp.add_parser("feedback-server")
    s.add_argument("--port", type=int, default=4446)
    s.set_defaults(f=fb_server)
    r = sp.add_parser("feedback")
    r.add_argument("n", nargs="?", type=int, default=10)
    r.set_defaults(f=fb_leer)
    a = ap.parse_args()
    a.f(a)


if __name__ == "__main__":
    main()
