# Constructor autónomo de Infinity

El asistente de cada módulo usa el Constructor central para tareas de implementación. Prepara contexto del repositorio, rutas, herramientas, Skills y catálogo MCP; el modelo propone un parche estructurado y el servidor valida antes de escribir.

## Controles

- Solo rutas permitidas dentro del repositorio; no accede a `.git`, `.ssh`, modelos, descargas ni carpetas de credenciales.
- Solo extensiones de texto permitidas, máximo 12 archivos y 2 MiB por operación; máximo 500 KiB por archivo.
- Valida Python, JSON, JavaScript, shell y llaves CSS cuando corresponde.
- Rechaza claves privadas, tokens conocidos y asignaciones de claves/secretos/password embebidos.
- Exige `main`, remoto Infinity esperado y árbol de trabajo limpio.
- Antes de escribir, hace fetch de `origin/main` y solo permite fast-forward. Si hay commits locales sin publicar o divergencia, se detiene.
- Hace commit, push y una verificación independiente del SHA, rama, archivos y publicación en GitHub.
- No ejecuta los scripts que modifica.

## Flujo sin confirmaciones repetitivas

Las propuestas rutinarias y acotadas del Constructor se aplican automáticamente después de pasar las validaciones del servidor. No se muestra una confirmación adicional para cada parche de código. Si la validación falla, hay secretos, el clon local diverge, falta conectividad o no se confirma el push, la tarea se detiene y presenta hallazgos/evidencia.

Las acciones destructivas/irreversibles, credenciales, pagos, servicios externos no solicitados y permisos físicos siguen requiriendo intervención explícita. La autonomía del Constructor no concede permisos Android ni acceso físico al dispositivo.
