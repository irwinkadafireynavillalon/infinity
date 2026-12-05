# Estudios · módulo de aprendizaje

Estudios integra las funciones útiles de LinguaFlow como un módulo nativo de Infinity, separado de Studio (construcción de aplicaciones) y Taller (diagnóstico y reparación de dispositivos).

## Funciones

- Tutor IA local con selección de GGUF por tarea, explicación, ejemplos y comprobación de comprensión.
- Sesiones por materia y objetivo, apuntes y respuestas guardadas en SQLite local.
- Planes de estudio, reglas configurables, recuperación activa, repetición espaciada y técnica Feynman.
- Seguimiento de progreso por sesiones, notas y materias.
- Dictado con SpeechRecognition del navegador y lectura con speechSynthesis.
- Estado de modelos locales y caché offline de 200 MiB por módulo/categoría.
- Catálogo de funciones heredadas de LinguaFlow con estado de integración.

## API

- `GET /`: interfaz Estudios.
- `GET /health`, `GET /capabilities`, `GET /offline-cache`, `GET /models`.
- `GET/POST /sessions`, `GET /sessions/{id}`, `POST /sessions/{id}/notes`, `POST /sessions/{id}/complete`.
- `POST /tutor/ask`, `POST /tutor/plan`.
- `GET/POST /rules`, `GET /progress`.

## Datos y privacidad

La base SQLite vive en `~/.local/share/infinity/estudios.sqlite3` (permisos 0600 cuando el sistema lo permite). Las preguntas y respuestas se guardan cuando pertenecen a una sesión; la consulta libre no se persiste. El módulo usa Inferencia Infinity en 4444 y no necesita credenciales de proveedores externos.

La bóveda heredada de LinguaFlow no se migró porque requiere auditoría criptográfica. La pantalla de camuflaje se conserva como referencia visual, no como ocultación de identidad o procesos.
