# Runtime de herramientas de Infinity

## Qué incorpora

`agent_runtime.py` registra adaptadores allowlisted para:
- Inventario de módulos/capacidades, estado de servicios, caché offline y modelos GGUF con perfiles/roles.
- Búsqueda y lectura acotada del workspace.
- Búsqueda de memoria local.
- Preparación de contexto del Constructor.
- Entorno y proyectos de Studio, creación de proyectos Android nuevos y compilación.
- Diagnóstico, catálogo, detalles y listado de aplicaciones de Taller.
- Listado de automatizaciones sin ejecutarlas.

Cada invocación pasa por `run_supervised`, produce un estado y una bitácora de evidencia con hash de resultado. Las verificaciones específicas revisan estructura de módulos, contratos de respuesta, integridad de archivos leídos y existencia/hash del APK y estructura Gradle cuando corresponde. No ejecuta comandos shell arbitrarios ni ejecuta scripts descubiertos por el inventario.

## API

- `GET /agent/tools`: catálogo de herramientas disponibles.
- `POST /agent/execute`: ejecuta una herramienta registrada con `tool`, `arguments` y `task_id` opcional.
- `GET /tasks/{task_id}/evidence`: recupera la bitácora y verifica su integridad.

## Integración con conversación

El endpoint de chat detecta un conjunto pequeño de intenciones de solo lectura inequívocas (estado de servicios, inventario, caché, diagnóstico Taller, catálogo, proyectos Studio, automatizaciones, búsqueda en workspace y memoria). Cuando coincide, Infinity ejecuta la herramienta, incorpora el resultado real al contexto del modelo y expone la evidencia en los metadatos de la respuesta.

No intenta inferir ni ejecutar automáticamente instrucciones destructivas. La creación de proyectos Android y compilación están disponibles en el catálogo para invocación explícita; no se disparan por coincidencia ambigua en lenguaje natural.

## Límites

Este es el primer conjunto de adaptadores, no todas las herramientas de los repositorios fuente. Las funciones que requieren permisos USB/ADB, Android SDK, modelos, conectividad o servicios externos solo funcionarán cuando esas dependencias estén realmente disponibles. La autonomía de edición general del repositorio y la orquestación multi-paso de todas las herramientas siguen siendo trabajo pendiente.


## Modelos locales

`model_registry.py` es la fuente única de selección. Clasifica modelos de chat, programación, análisis, visión, proyección, mejora de prompts y embeddings. El servidor de inferencia solo permite seleccionar modelos reconocidos para chat; un GGUF de visión/embedding no se carga como chat por accidente. Gemma 3 270M queda en cuarentena por el error de límites de archivo observado, sin borrarlo. IA-LuX queda pendiente de verificar arquitectura y tokenizer.


## Aprendizaje operativo

`learning_store.py` registra únicamente herramienta, estado, duración y clase genérica de error. No almacena prompts, contenido de archivos ni resultados privados. Infinity usa estas métricas para observar fiabilidad y latencia; no modifica pesos GGUF ni se reescribe silenciosamente.


## Caché offline utilizable

El runtime expone `offline.cache_file` y `offline.read_cached`. Solo copia archivos locales no sensibles dentro del workspace y valida la copia mediante lectura posterior y SHA-256. La cuota es independiente por módulo/categoría: 200 MiB. No copia credenciales ni descarga firmware/modelos de fuentes no verificadas.


## Media

El runtime conecta proveedores, perfil de aprendizaje, generación/edición/análisis de imagen y generación/edición de vídeo. Los archivos producidos se comprueban en `Media/outputs` y se registran en la bitácora con SHA-256. La generación de vídeo puede quedar en respaldo local si Veo no está configurado; el resultado declara el modo real.
