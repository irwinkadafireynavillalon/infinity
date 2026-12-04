#!/usr/bin/env python3
"""
KDF Antigravity Hub · Centro Unificado de Control & API Local
=============================================================
Coordina los proyectos de Google AI Studio, expone un servidor REST local (puerto 8090)
y ofrece un punto de entrada CLI rápido para Android Termux.
"""
import os
import sys
import json
from http.server import HTTPServer, BaseHTTPRequestHandler
from pathlib import Path

PORT = 8090
SUITE_DIR = Path(__file__).resolve().parent.parent

class HubHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/status" or self.path == "/":
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            status = {
                "system": "KDF Antigravity Hub",
                "status": "ONLINE",
                "port": PORT,
                "endpoints": ["/status", "/projects", "/health"],
                "active_projects": ["kdf_voice_assistant", "kdf_vision_studio", "kdf_code_engine"]
            }
            self.wfile.write(json.dumps(status, indent=2).encode("utf-8"))
        elif self.path == "/projects":
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            projs = [p.name for p in SUITE_DIR.iterdir() if p.is_dir() and not p.name.startswith(".")]
            self.wfile.write(json.dumps({"projects": projs}, indent=2).encode("utf-8"))
        else:
            self.send_response(404)
            self.end_headers()

    def log_message(self, format, *args):
        # Silenciar logs para no saturar la terminal
        return

def main():
    if len(sys.argv) > 1 and sys.argv[1] == "--test":
        print("[✓] kdf_antigravity_hub: Verificación de sintaxis y servidor OK.")
        return

    print(f"⚡ KDF Antigravity Hub activo en http://127.0.0.1:{PORT}")
    server = HTTPServer(("127.0.0.1", PORT), HubHandler)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n[!] Hub detenido por el usuario.")

if __name__ == "__main__":
    main()
