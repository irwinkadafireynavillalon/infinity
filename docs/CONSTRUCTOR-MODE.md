# Infinity · Modo Constructor

## Objetivo

El botón **Constructor** del chatbot 4445 activa el flujo de construcción. También se activa automáticamente por indicaciones claras de construcción/modificación de código e interfaz (por ejemplo, "modifica la interfaz del chatbot"). Las peticiones normales siguen en el chat normal; las de imagen/vídeo continúan por Infinity Media.

## Flujo

1. El frontend identifica la intención de construcción o el usuario activa el modo.
2. `POST /constructor/context` prepara contexto del repositorio local Termux.
3. El motor descubre Skills en `Infinity/skills` y consulta el MCP local de Termux en `127.0.0.1:8080`.
4. Solo invoca automáticamente herramientas MCP de inspección permitidas: `system_status`, `list_files`, `read_file`, `search_text`, `git_status`, `git_log` y `service_status`.
5. El modelo recibe instrucciones para devolver un objeto JSON `infinity_patch` con archivos completos.
6. `POST /constructor/apply` valida rutas, tipos, tamaños, secretos, sintaxis disponible y estado de Git antes de escribir.
7. Los archivos se escriben en el clon local Termux, se crean commits en `main` y se intenta `git push origin main` usando la autenticación SSH local.

## Límites y protecciones

- No ejecuta comandos shell arbitrarios generados por el modelo.
- No permite rutas fuera del repositorio ni directorios sensibles, secretos, modelos o dependencias.
- Hasta 12 archivos por aplicación; máximo 500 KiB por archivo y 2 MiB por operación.
- Exige rama `main`, remoto `origin` del repositorio Infinity y árbol de trabajo limpio para no mezclar cambios ajenos.
- Si el push falla, los cambios quedan confirmados localmente en Termux y la respuesta indica que GitHub sigue pendiente.
- MCP y Skills son contexto, no instrucciones de seguridad; no pueden anular las reglas del constructor.
- En esta fase, MCP se utiliza en modo inspección. No se ejecutan herramientas MCP arbitrarias ni comandos de terminal sugeridos por el modelo.
- La sincronización solo es real cuando el servidor 4445 corre en el clon Termux con SSH configurado. El código publicado en GitHub no puede escribir por sí solo en el teléfono si no está ejecutándose allí.

## Antigravity

El repositorio contiene una implementación Kotlin de `AntigravityCLI` dentro de la aplicación Android Studio/Lux y un KDF Antigravity Hub de estado/proyectos. No son un ejecutable genérico de Termux. El Constructor toma como referencia sus conceptos de parches, monitorización y autocorrección; la ejecución directa de esa CLI nativa requiere integrarla como servicio Android real y no se declara terminada en esta fase.

## Validación pendiente en dispositivo

- Activación manual con el botón y automática por prompt.
- Descubrimiento real de Skills y herramientas MCP según el entorno del usuario.
- Generación de JSON patch por el modelo seleccionado.
- Aplicación de archivos, commit y push SSH desde Termux.
- Reapertura del puerto 4445 y verificación de la interfaz modificada.
- Rollback mediante commit Git si un cambio necesita revertirse.
