# Biblioteca offline y protección del orquestador

Infinity mantiene una cuota combinada de 200 MiB para cada área `studio`, `taller`, `chat` y `terminal`. Las categorías de un área comparten esa cuota. El contenido se almacena bajo `~/.cache/infinity/offline/` y queda disponible sin conexión.

La sincronización es manual y solo guarda texto de fuentes oficiales permitidas, con TLS, límite de 8 MiB por fuente y validación de redirecciones. No descarga ejecutables, modelos, firmware ni archivos binarios. Conexión:

- `infinity cache sync` actualiza las cuatro bibliotecas.
- `infinity cache sync studio|taller|chat|terminal` actualiza una.
- `infinity cache status` reporta cuota/uso.
- `infinity cache search chat "consulta"` busca localmente.
- `infinity cache read studio archivo.txt` lee un recurso guardado.

Fuentes: Android Developers (Studio, Gradle, ADB y USB host), PyTorch, ONNX Runtime, iFixit, OpenAI API, Hugging Face, Ollama, llama.cpp, Termux, Python y Git. Sincronizar con `--sync` no se lanza automáticamente; ejecución solo cuando el usuario llama al comando.

El radar queda en `Taller/herramientas/radar.py`. Sin `--run` opera sobre caché local y estado local. Las consultas privadas van en `~/.config/infinity/radar.json` (permisos 0600); el repositorio no contiene nombres personales. `--run` activa las consultas de red configuradas.

`infinity protect lock` sella SHA-256 de `registry.json` y del código central del orquestador (registro, gestor de servicios, runtime de herramientas, catálogo de modelos, guardia y CLI), restringe archivos a solo lectura y el directorio `modulos/Infinity` a solo lectura. Las copias verificadas quedan en `~/.config/infinity/protected-backups/`; el sello está en `~/.config/infinity/orchestrator-lock.json`. Infinity verifica y restaura una copia al cargar. `infinity protect status` valida; Al cargar, Infinity recupera automáticamente la copia si el registro falta o cambió. `infinity protect restore` también fuerza esa recuperación; `infinity protect unlock` lo quita si el sello coincide para permitir mantenimiento. En Android rootless, el mismo dueño del UID aún puede cambiar permisos: el bloqueo evita cambios accidentales y detecta alteraciones, no es una barrera contra el propio dueño ni contra root.
