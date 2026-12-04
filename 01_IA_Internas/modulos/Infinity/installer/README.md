# Infinity Bootstrap

Instalador y reparador multiplataforma para Android/Termux, Linux, Windows y macOS.

Desde `01_IA_Internas`:

```bash
python -m modulos.Infinity.installer.bootstrap
```

La primera ejecución:
- detecta sistema, arquitectura y versión de Python;
- instala/actualiza el núcleo Python (FastAPI, Uvicorn, HTTPX y Pydantic);
- intenta instalar `llama-cpp-python` únicamente mediante wheel binaria compatible;
- inventaría los modelos GGUF de la ruta registrada;
- guarda el diagnóstico en `~/.config/infinity/installation.json`.

Reparación del núcleo:

```bash
python -m modulos.Infinity.installer.bootstrap --repair
```

Reintentar backend local:

```bash
python -m modulos.Infinity.installer.bootstrap --install-backend
```

## Seguridad y límites

- Nunca elimina modelos, archivos del usuario ni configuraciones existentes.
- No compila llama.cpp automáticamente ni instala aceleradores sin validar soporte.
- Si no existe wheel compatible, informa el motivo en vez de dejar una compilación nativa a medias.
- No descarga modelos GGUF automáticamente: el tamaño, licencia, arquitectura y memoria requerida deben validarse antes de elegirlos.
- La instalación de un backend no significa que el modelo esté cargado; la comprobación final debe pasar por `/health` y una generación real.

La selección de un backend binario alternativo para Android y los instaladores nativos por plataforma quedan como siguientes etapas; no se anuncia soporte que todavía no se haya validado.
