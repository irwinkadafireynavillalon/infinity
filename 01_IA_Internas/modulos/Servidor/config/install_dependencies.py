#!/usr/bin/env python3
"""Instalador guiado por plataforma para las dependencias de Infinity.

Por defecto solo muestra qué se necesita. Usa --install para pedir confirmación
y ejecutar el perfil detectado. No instala llama-cpp-python ni audio pesado.
"""
from __future__ import annotations
import argparse
import platform
import subprocess
import sys
from pathlib import Path

HERE=Path(__file__).resolve().parent

def detect()->str:
    import os
    if os.getenv("TERMUX_VERSION") or (sys.platform.startswith("linux") and os.getenv("ANDROID_ROOT")):
        return "android"
    return {"windows":"windows","darwin":"macos","linux":"linux"}.get(platform.system().lower(),"unsupported")

def commands(profile:str)->list[list[str]]:
    if profile=="android":
        native=["pkg","install","-y","python","python-pip","python-numpy","python-pillow","ffmpeg","git","openssl","curl"]
        return [native,[sys.executable,"-m","pip","install","--upgrade","fastapi","uvicorn","httpx","pydantic"]]
    filename={"linux":"requirements-linux.txt","windows":"requirements-windows.txt","macos":"requirements-macos.txt"}.get(profile)
    if not filename:
        raise RuntimeError("Este sistema no tiene perfil de servidor nativo.")
    return [[sys.executable,"-m","pip","install","-r",str(HERE/filename)]]

def main()->int:
    parser=argparse.ArgumentParser()
    parser.add_argument("--install",action="store_true",help="Solicitar confirmación e instalar el perfil detectado.")
    parser.add_argument("--yes",action="store_true",help="Confirmar instalación sin preguntar.")
    args=parser.parse_args()
    profile=detect()
    print("Infinity · perfil:",profile)
    try:
        plan=commands(profile)
    except RuntimeError as exc:
        print(exc);return 2
    for command in plan:
        print(" ".join(command))
    if not args.install:
        print("Modo consulta: no se instaló ni cambió ningún paquete. Usa --install para continuar.")
        return 0
    if not args.yes and input("¿Autorizas instalar estas dependencias en este dispositivo? [s/N] ").strip().lower() not in {"s","si","sí","y","yes"}:
        print("Instalación cancelada.");return 1
    for command in plan:
        try:subprocess.run(command,check=True)
        except (OSError,subprocess.CalledProcessError) as exc:
            print("La instalación se detuvo:",exc);return 1
    print("Perfil base instalado. Las dependencias opcionales se instalan por separado.")
    return 0

if __name__=="__main__":
    raise SystemExit(main())
