#!/usr/bin/env python3
"""
KDF AI Photo Enhancer & Gemini Studio v6.0 — CLI Completa (16 Herramientas IA)
==============================================================================
"""

import os
import sys
import argparse
from pathlib import Path
from typing import List

STUDIO_ROOT = Path("/data/data/com.termux/files/home/KDF-MediaStudio")
if STUDIO_ROOT.exists():
    sys.path.insert(0, str(STUDIO_ROOT))
sys.path.insert(0, str(Path(__file__).resolve().parent))

from engine.media_engine import (
    MAX_MEDIA_FILES,
    AI_MODES,
    text_to_image,
    text_to_video,
    edit_images_from_media,
    create_video_from_media,
    extend_existing_video,
    generate_sequential_character_scenes,
    save_direct_reference,
    chat_assistant_process,
    enhance_prompt_with_ai,
    load_api_keys,
    save_api_keys,
    get_output_dir,
)

C_CYAN = "\033[96m"
C_GOLD = "\033[93m"
C_GREEN = "\033[92m"
C_RED = "\033[91m"
C_BOLD = "\033[1m"
C_RESET = "\033[0m"


def print_banner():
    print(f"{C_CYAN}{C_BOLD}")
    print("╔══════════════════════════════════════════════════════════════════════════╗")
    print("║  ✨ KDF AI PHOTO ENHANCER (8 Tools) + GEMINI STUDIO (8 Tools) v6.0      ║")
    print("║  Upscale · Denoise · Deblur · Restaurar · Colorear · Lotes · @Ref · IA   ║")
    print("╚══════════════════════════════════════════════════════════════════════════╝")
    print(f"{C_RESET}")


def interactive_enhancer_menu():
    print(f"\n{C_CYAN}{C_BOLD}🛠️  FUNCIONES DE AI PHOTO ENHANCER (Mejoramiento y Restauración):{C_RESET}")
    print("  1) 🔍 Aumento de resolución (Upscaling HD/4K)")
    print("  2) 🧹 Reducción de ruido y granulado (Denoise)")
    print("  3) 🎯 Corrección de desenfoque (Deblur)")
    print("  4) 🕰️  Restauración de fotos antiguas (Old Photo Restoration)")
    print("  5) 🌈 Coloreado de imágenes B/N (Image Colorization)")
    print("  6) ☀️  Corrección de iluminación y color (Lighting & Color)")
    print("  7) 📦 Procesamiento por lotes (Batch Processing de varias fotos)")
    print("  8) 🪄 Eliminación de objetos y fondos (Object & BG Removal)")
    opt = input(f"\n{C_GOLD}Elige función [1-8]: {C_RESET}").strip()
    mode_map = {
        "1": "upscale",
        "2": "denoise",
        "3": "deblur",
        "4": "restore_old",
        "5": "colorize",
        "6": "lighting_color",
        "7": "batch_enhance",
        "8": "remove_object_bg",
    }
    mode = mode_map.get(opt, "upscale")
    raw_files = input("📂 Introduce ruta(s) de foto(s) (separadas por coma si son varias): ").strip()
    files = [f.strip().strip("'\"") for f in raw_files.split(",") if f.strip()]
    if not files:
        return
    remove_p = ""
    if mode == "remove_object_bg":
        remove_p = input("➖ ¿Qué objeto o fondo deseas eliminar? (Enter para limpiar fondo automático): ").strip()
    print(f"{C_CYAN}[⏳] Ejecutando AI Photo Enhancer ({mode}) en {len(files)} archivo(s)...{C_RESET}")
    res = edit_images_from_media(files=files, remove_prompt=remove_p, effect=mode)
    if res.get("ok"):
        print(f"{C_GREEN}🤖 {res.get('assistant_reply')}{C_RESET}")
        for out_f in res.get("output_files", []):
            print(f"  📄 {C_BOLD}{out_f}{C_RESET}")
    else:
        print(f"{C_RED}❌ {res.get('error')}{C_RESET}")
    input("\nPresiona Enter para continuar...")


def interactive_gemini_menu():
    print(f"\n{C_CYAN}{C_BOLD}✨ HERRAMIENTAS DE GEMINI PARA IMÁGENES Y VÍDEOS (Creación y Generación):{C_RESET}")
    print("  1) 🖼️  Generación de imágenes a partir de texto (Text-to-Image)")
    print("  2) 🎨 Edición de imágenes generadas o subidas (Tatuaje, Uniforme, Caricatura, Mirada...)")
    print("  3) 👥 Generación secuencial manteniendo la consistencia de personajes")
    print("  4) 🔤 Renderizado de texto específico en diseños visuales")
    print("  5) 🎬 Generación de vídeos a partir de texto, imágenes o audio")
    print("  6) ⏩ Edición y extensión de vídeos existentes")
    print("  7) 🏷️  Guardar / Usar referencias directas (@rostro, @sujeto, @personaje, @voz)")
    print("  8) 📐 Ajuste de relación de aspecto en imágenes y diseños (16:9, 9:16, 1:1, 4:5, 21:9)")
    opt = input(f"\n{C_GOLD}Elige herramienta [1-8]: {C_RESET}").strip()

    if opt == "1":
        p = input("📝 Describe la imagen a generar (puedes usar @sujeto si guardaste referencia): ").strip()
        ratio = input("📐 Relación de aspecto [16:9, 9:16, 1:1, 4:5, default=16:9]: ").strip() or "16:9"
        res = text_to_image(prompt=p, aspect_ratio=ratio)
    elif opt == "2":
        f = input("📂 Ruta de la imagen a editar: ").strip().strip("'\"")
        p = input("📝 ¿Qué deseas editar, quitar o agregar? (ej. 'agrégale un tatuaje', 'ponle uniforme de fútbol'): ").strip()
        res = edit_images_from_media(files=[f], prompt=p, effect="ai_edit")
    elif opt == "3":
        f = input("📂 Ruta de la foto de tu personaje base: ").strip().strip("'\"")
        s_raw = input("📝 Escribe las escenas separadas por '|' (ej. 'en un estadio de fútbol | levantando un trofeo'): ").strip()
        scenes = [s.strip() for s in s_raw.split("|") if s.strip()]
        res = generate_sequential_character_scenes(reference_file=f, scene_prompts=scenes)
    elif opt == "4":
        txt = input("🔤 ¿Qué texto exacto quieres que aparezca escrito en el diseño?: ").strip()
        style = input("🎨 Describe el diseño visual alrededor del texto: ").strip()
        res = text_to_image(prompt=f'{style}, with the exact text "{txt}" clearly written in bold modern typography', title_text=txt)
    elif opt == "5":
        f_raw = input("📂 Ruta de imagen y/o archivo de audio (.mp3/.wav) [Enter si es solo desde texto]: ").strip()
        files = [x.strip().strip("'\"") for x in f_raw.split(",") if x.strip()]
        p = input("📝 Describe el video: ").strip()
        res = create_video_from_media(files=files, prompt=p) if files else text_to_video(prompt=p)
    elif opt == "6":
        v = input("📂 Ruta del video MP4 existente a extender: ").strip().strip("'\"")
        p = input("📝 ¿Qué debe ocurrir en la continuación del video?: ").strip()
        res = extend_existing_video(video_file=v, extension_prompt=p)
    elif opt == "7":
        tag = input("🏷️  Nombre de la etiqueta (ej. @rostro, @sujeto, @voz): ").strip() or "@sujeto"
        f = input("📂 Ruta de la foto o audio a vincular con esta etiqueta: ").strip().strip("'\"")
        res = save_direct_reference(tag, f)
    else:
        f = input("📂 Ruta de la imagen a ajustar de formato: ").strip().strip("'\"")
        ratio = input("📐 Nuevo formato [16:9, 9:16, 1:1, 4:5, 21:9]: ").strip() or "9:16"
        res = edit_images_from_media(files=[f], aspect_ratio=ratio, effect="lighting_color")

    if res.get("ok"):
        print(f"\n{C_GREEN}[✅] {res.get('assistant_reply', 'Operación completada')}{C_RESET}")
        if res.get("output_path"):
            print(f"  📄 Archivo: {C_BOLD}{res['output_path']}{C_RESET}")
    else:
        print(f"\n{C_RED}[❌] Error: {res.get('error')}{C_RESET}")
    input("\nPresiona Enter para continuar...")


def interactive_menu():
    while True:
        print_banner()
        print(f"  Carpeta de salida: {C_GREEN}{get_output_dir()}{C_RESET}\n")
        print(f"  {C_BOLD}1){C_RESET} 🛠️  Funciones de AI Photo Enhancer (Las 8 herramientas de mejora y restauración)")
        print(f"  {C_BOLD}2){C_RESET} ✨ Herramientas de Gemini para Imágenes y Vídeos (Las 8 herramientas creativas + @Ref)")
        print(f"  {C_BOLD}3){C_RESET} 🤖 Chat Bot IA Multimodal (Sube Foto/Video/Audio y pide lo que quieras)")
        print(f"  {C_BOLD}4){C_RESET} 🌐 Iniciar Servidor Local para la APK (127.0.0.1:8460)")
        print(f"  {C_BOLD}0){C_RESET} Salir\n")

        choice = input(f"{C_GOLD}Selecciona una opción [0-4, default=1]: {C_RESET}").strip() or "1"
        if choice == "0":
            break
        elif choice == "1":
            interactive_enhancer_menu()
        elif choice == "2":
            interactive_gemini_menu()
        elif choice == "3":
            f = input("📂 Ruta de foto/video/audio opcional (Enter para omitir): ").strip().strip("'\"")
            msg = input("💬 Escribe tu mensaje al Chat Bot IA: ").strip()
            res = chat_assistant_process(message=msg, files=[f] if f else [])
            print(f"\n{C_GREEN}🤖 {res.get('assistant_reply', '')}{C_RESET}")
            print(f"📄 {res.get('output_path', res.get('error', ''))}")
            input("\nPresiona Enter para continuar...")
        elif choice == "4":
            from server import run_server
            run_server()


def main():
    parser = argparse.ArgumentParser(
        description="KDF AI Photo Enhancer (8 funciones) + Gemini Studio (8 herramientas) v6.0"
    )
    parser.add_argument(
        "--action",
        choices=[
            "chat",
            "text_to_image",
            "text_to_video",
            "edit_images",
            "media_to_video",
            "extend_video",
            "sequential_character",
            "save_ref",
            "server",
        ],
        help="Acción directa por CLI.",
    )
    parser.add_argument("--prompt", "-p", default="", help="Instrucción o mensaje.")
    parser.add_argument("--remove", default="", help="Qué quitar de la imagen.")
    parser.add_argument("--add", default="", help="Qué agregar a la imagen.")
    parser.add_argument("--files", "-f", nargs="*", default=[], help="Archivos de imagen, video o audio.")
    parser.add_argument("--tag", default="@sujeto", help="Etiqueta para save_ref (ej. @rostro, @voz).")
    parser.add_argument("--engine", default="auto", help="Motor de IA.")
    parser.add_argument("--ratio", default="16:9", choices=["16:9", "9:16", "1:1", "4:5", "21:9"], help="Relación de aspecto.")
    parser.add_argument("--mode", "--effect", dest="effect", default="ai_edit", help="Modo de AI Photo Enhancer o Gemini.")
    parser.add_argument("--title", default="", help="Texto específico a renderizar o superponer.")
    parser.add_argument("--duration", type=float, default=3.5, help="Duración en segundos.")
    parser.add_argument("--scenes", type=int, default=3, help="Cantidad de escenas.")
    parser.add_argument("--speed", type=float, default=1.0, help="Velocidad de video.")
    parser.add_argument("--collage", action="store_true", help="Combinar en collage.")
    parser.add_argument("--out", default=None, help="Ruta de salida.")

    args = parser.parse_args()
    if not args.action:
        interactive_menu()
        return

    if args.action == "server":
        from server import run_server
        run_server()
        return

    out_path = Path(args.out) if args.out else None

    if args.action == "save_ref":
        res = save_direct_reference(args.tag, args.files[0] if args.files else "")
    elif args.action == "extend_video":
        res = extend_existing_video(args.files[0] if args.files else "", args.prompt, args.duration, args.ratio)
    elif args.action == "sequential_character":
        scenes = [s.strip() for s in args.prompt.split("|") if s.strip()] or [args.prompt]
        res = generate_sequential_character_scenes(args.files[0] if args.files else "", scenes, args.ratio)
    elif args.action == "chat":
        res = chat_assistant_process(args.prompt, args.files, args.ratio, args.effect)
    elif args.action == "text_to_image":
        res = text_to_image(args.prompt, args.engine, args.ratio, args.effect, args.title, out_path)
    elif args.action == "text_to_video":
        res = text_to_video(args.prompt, args.engine, args.ratio, args.effect, args.scenes, args.duration, args.title, out_path)
    elif args.action == "edit_images":
        res = edit_images_from_media(
            args.files, args.prompt, args.engine, args.ratio, args.effect,
            True if args.collage else None, args.title, args.remove, args.add
        )
    elif args.action == "media_to_video":
        res = create_video_from_media(
            args.files, args.prompt, args.ratio, args.effect, args.duration,
            args.speed, args.title, args.remove, args.add, args.engine, True, out_path
        )

    import json
    print(json.dumps(res, indent=2, ensure_ascii=False))
    sys.exit(0 if res.get("ok") else 1)


if __name__ == "__main__":
    main()
