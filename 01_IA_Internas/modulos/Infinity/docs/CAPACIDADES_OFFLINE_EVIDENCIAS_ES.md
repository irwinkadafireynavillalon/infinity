# Capacidades compartidas: inventario, caché offline y evidencias

Esta capa añade infraestructura común para todos los módulos sin reemplazar sus herramientas.

## Inventario de capacidades

`capability_inventory.py` descubre herramientas en `tools/`, `herramientas/`, `scripts/` y `suite/` de todos los directorios de módulos. Incluye archivos Python, Shell, JavaScript, JSON, Kotlin y Java. No importa ni ejecuta el código descubierto. Un archivo encontrado se etiqueta como descubierto, no como funcional ni autorizado.

Studio y Taller exponen `GET /capabilities` para consultar su inventario real.

## Caché offline

`offline_cache.py` proporciona almacenamiento por módulo y categoría con una cuota predeterminada independiente de **200 MiB por carpeta**. Guarda bytes de forma atómica, calcula SHA-256, permite lectura local y reporta uso/cuota. Studio y Taller exponen `GET /offline-cache`.

No descarga firmware ni modelos por su cuenta: los proveedores y gestores de modelos deben solicitar los recursos y entregarlos a esta capa tras validar origen, tamaño y permisos.

## Evidencias y refutador

`evidence_store.py` guarda una bitácora JSONL por tarea en almacenamiento privado local, con hashes SHA-256 por evento, redacción básica de secretos, huellas de archivos y verificación de integridad.

`task_supervisor.py` ahora registra recepción de tareas, aprobación requerida, intentos de ejecución, resultados de refutación, finalización y escalamiento en esa bitácora cuando se invoca. El supervisor no acepta como final una tarea que el verificador rechaza.

## Integración pendiente

El endpoint /constructor/apply ya utiliza este supervisor para aplicar cambios, verificar commit/archivos/push y guardar evidencias. El ejecutor genérico del chat todavía debe conectar el inventario de herramientas y los adaptadores de cada módulo al mismo ciclo. No se debe anunciar autonomía de extremo a extremo hasta que el chat use este supervisor para ejecutar tareas reales en todos los módulos.
