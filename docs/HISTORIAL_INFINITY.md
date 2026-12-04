# HISTORIAL MAESTRO — INFINITY + DEFINITY

> **DOCUMENTO VIVO Y FUENTE DE VERDAD DEL PROYECTO.**
> Aquí se conserva la especificación acordada, las decisiones, los cambios realizados, los resultados comprobados y los acuerdos de trabajo. Cada avance futuro debe agregarse con fecha, archivos afectados, motivo, pruebas y estado. No se deben borrar entradas históricas; las correcciones se agregan como nuevas entradas.

## 1. Objetivo principal

**Infinity es el único cerebro orquestador. Infinity y Definity se fusionan en un solo sistema cuyo nombre visible y producto final es INFINITY.** Definity deja de ser un cerebro/producto paralelo; sus capacidades útiles se integran en Infinity sin duplicar motores, servicios, catálogos ni interfaces.

Infinity coordina capacidades internas y módulos especializados. No se considera terminado por tener archivos o endpoints: cada capacidad debe estar conectada, responder con lógica real, informar su estado y manejar errores de forma clara.

## 2. Capacidades obligatorias del cerebro Infinity

Estas capacidades forman parte del núcleo orquestador y deben existir como funciones integradas, reutilizando los avances que ya hay:

1. **Modelos fundacionales:** inventario, selección y enrutamiento de modelos locales y remotos.
2. **Inferencia:** ejecución de modelos, streaming, selección por tarea y gestión de contexto.
3. **Agentes:** agentes especializados, coordinación, delegación y supervisión.
4. **RAG:** ingesta, recuperación, contexto y referencias a fuentes.
5. **Embeddings:** generación, indexación y consulta semántica.
6. **MCP:** cliente/catálogo único para herramientas y servidores MCP existentes.
7. **Observabilidad:** salud, eventos, latencia, errores, modelos activos y trazabilidad.
8. **Memoria:** memoria conversacional y persistente, preferencias y recuperación controlada.
9. **Automatización:** tareas, flujos, trabajos en segundo plano y ejecución con permisos.
10. **Base vectorial:** almacenamiento, consulta, mantenimiento y estadísticas de vectores.
11. **Programación:** análisis, escritura, revisión, reparación y compilación asistida.
12. **Búsqueda e investigación:** búsqueda local y externa, análisis y síntesis con fuentes.
13. **Diseño, edición y creación de imagen o vídeo:** capacidades multimedia locales/remotas, con aprendizaje de preferencias y correcciones aprobadas.
14. **Productividad y contenido:** documentos, resúmenes, redacción, organización y herramientas de trabajo.

> Nota: el usuario enumeró 13 rubros; Productividad y contenido se conserva como el rubro adicional expresamente indicado al final. No se elimina ni se fusiona silenciosamente.

## 3. Arquitectura modular e interfaces

- **Primero:** terminar y estabilizar el cerebro Infinity: arranque, configuración, registro de capacidades, enrutamiento, permisos, comunicación entre componentes, salud, errores y chat.
- **Después:** agregar módulo por módulo. Cada módulo tendrá su propia interfaz y una integración explícita con Infinity.
- El cerebro no debe duplicar la lógica que ya pertenece a un módulo especializado; debe descubrirla, invocarla y devolver resultados.
- Cada capacidad debe indicar: disponible, degradada, no disponible o requiere autorización. No simular funciones inexistentes.
- Las operaciones destructivas, instalaciones, descargas, cambios del sistema y acciones sensibles requieren confirmación explícita del usuario.
- Los puertos de los servicios locales deben enlazarse exclusivamente a `127.0.0.1`.

## 4. Puertos definitivos acordados

| Puerto | Servicio |
|---:|---|
| 4442 | Taller |
| 4443 | Studio |
| 4444 | Llama / inferencia |
| 4445 | Infinity / chat principal y punto de entrada |
| 4447 | Media |
| 4448 | Seguridad |
| 4449 | Sistema |
| 4450 | Archivos |
| 4451 | Cliente y catálogo MCP (no crear un segundo servidor MCP) |
| 8080 | `termux-mcp` existente: **NO MODIFICAR** |

Memoria, RAG, embeddings, observabilidad y automatización son capacidades del cerebro/servicios internos y no deben conservar un puerto contradictorio con esta tabla. El antiguo uso de 4448 para Memoria debe integrarse sin apropiarse del puerto reservado a Seguridad. La API 4446 no forma parte de la asignación definitiva actual.

## 5. Reglas de trabajo y seguridad

- Trabajar directamente en `main` del repositorio principal; no crear ramas de prueba ni módulos duplicados.
- Inspeccionar antes de editar; reutilizar código existente y preservar subrepositorios, submódulos y directorios `.git`.
- No usar operaciones masivas destructivas ni borrar archivos por suposición.
- No exponer, copiar ni volver a introducir tokens, API keys o secretos en el historial. Los secretos se leen desde variables de entorno o almacenamiento seguro.
- No modificar el servicio `termux-mcp` en 8080.
- No declarar una función terminada si solo existe su archivo: comprobar integración y pruebas disponibles.
- En este dispositivo, las capacidades que requieran root o hardware/servicios no disponibles deben reportarse como **no disponible**, no simularse.
- Mantener cambios pequeños, coherentes y verificables; registrar los SHA de commits y resultados reales.
- El historial registra decisiones y resúmenes de conversación relevantes, no credenciales ni datos secretos.

## 6. Especificación funcional de módulos

### Infinity — 4445
Chat principal; historial; copiar/compartir; reproducción, pausa y continuación de voz; entrada por texto/audio; transcripción y síntesis; adjuntos de texto, fotos, vídeos y documentos (máximo 10, sin envío automático); lectura de archivos; edición y creación de imagen/vídeo; resultados dentro del chat; streaming y estado de trabajo; tareas en primer/segundo plano; internet y herramientas; caché de conocimiento de 200 MB actualizable. Cuando requiera una herramienta o permiso, debe solicitar autorización antes de actuar.

Fuentes y zonas de interés para información local: Soledad de Graciano Sánchez, Villa de Pozos, San Luis Potosí Centro / La Pila, Charcas, Ciudad Valles, Cárdenas, Rayón (SLP), Tula de Allende (Hgo), Comonfort / Escobedo (Gto). Temas: gobierno y noticias local/estatal/federal, agua (Interapas), clima (Conagua), industria (GM, Goodyear, Pemex Tula). Fuentes indicadas: gob.mx, slp.gob.mx, interapas.mx, conagua.gob.mx, pemex.com, pulsoslp.com.mx, elsoldesanluis.com.mx, planoinformativo.com, criteriohidalgo.com, periodicocorreo.com.mx.

### Studio — 4443
Fábrica de APK/AAB, PWA, web (Vite + React + TypeScript + Tailwind), híbridas y ZIP; prompt/JSON Blueprint v3.4/bocetos; SDKs configurables; editor y linter; modelos locales/nube y parámetros; inyección de código/logcat; bóveda de prompts; configuración, arquitectura, sandbox/preview y QA/diff; compilación/firma según soporte real de Termux; publicación en catálogo; evolución y auto-reparación supervisadas; temas y editor visual. Caché de herramientas de 200 MB.

### Taller — 4442
Diagnóstico de pantalla, multitouch, cámaras, audio, sensores, GPS, Bluetooth, señal, batería y conectividad; USSD/MMI y modo ingeniero cuando el dispositivo lo permita; logs; extracción/compartición APK; gestión de bloatware con avisos; reparación asistida y compilación/firma; Enpresa-O; bitácora de equipos, pruebas, fallas, refacciones y estado. Funciones no soportadas por el dispositivo deben indicarse.

### Seguridad — 4448
Protección del propio teléfono: perfiles APN; VPN; DNS seguro; alertas de cambios; privacidad/antirrastreo; monitor de red; protección Wi-Fi/Bluetooth/NFC/USB/ADB; excepciones y lista blanca; bóveda de activos; gestión de paquetes por riesgo. No prometer protecciones que Android/Termux no permita aplicar. Los códigos de diagnóstico proporcionados por el usuario se documentan, no se ejecutan automáticamente.

### Sistema — 4449
Inventario de aplicaciones y permisos; estado de RAM/heap/cache/swap/ZRAM; limpieza con vista previa; perfiles de rendimiento; alertas, sonido, vibración, accesibilidad y volcados. Las acciones que requieran privilegios se marcan no disponibles o requieren autorización.

### Archivos — 4450
Explorador del almacenamiento autorizado; workspace; crear/copiar/mover/renombrar/pegar/compartir/eliminar con confirmación; bóveda de configuraciones, modelos GGUF y APK; importación y sincronización de activos; separación de proyectos/modelos/copias/temporales; limpieza no destructiva.

### MCP, Skills y Tools — 4451
Cliente/catálogo unificado que consume el `termux-mcp` existente en 8080. Un solo catálogo, sin duplicados, con origen, estado, alcance, reglas y playbooks. Confirmación previa para instalar o ejecutar cambios.

## 7. Estado conocido del repositorio al iniciar esta etapa

Repositorio: `irwinkadafireynavillalon/infinity`, rama `main`.
SHA de árbol consultado: `4e6c698a255e42ff8dfe83fbad7e3992d27b0e3c`.

Avances identificados en el árbol y archivos consultados (no equivalen por sí solos a validación en el teléfono):
- Núcleo `01_IA_Internas/modulos/Infinity` con agentes de inferencia, embeddings, RAG y editor; modelos locales; voz; librerías de nube y enrutador.
- API/UI del servidor con endpoints de chat, voz, embeddings, RAG, memoria, investigación, MCP, observabilidad, automatización y proxy multimedia.
- Módulos existentes de Studio, Taller, Media y MCP.
- Sistema incluye automatización y gestión de workspace/archivos.
- Seguridad tiene herramientas y scripts, pero se debe confirmar una interfaz/servicio independiente.
- Se había documentado Memoria en 4448 y un catálogo MCP 4451; ambos deben alinearse a la tabla definitiva.
- Portal existente en 3333; su permanencia/función debe integrarse sin contradecir la arquitectura definitiva.
- El archivo `01_IA_Internas/ESTADO.md` registra pruebas históricas en Termux del 4 de diciembre de 2026; son antecedentes, no una comprobación del estado vivo actual.

## 8. Historial de decisiones y conversación

### 2026-12-04 — Especificación consolidada
**Decisión del usuario:** “Así debe quedar”; crear un archivo permanente en el repositorio que conserve historial de cambios, modificaciones y acuerdos de conversación, subrayando lo importante y agregando futuros avances.

**Decisión del usuario:** Infinity y Definity se fusionan y forman un solo producto llamado **Infinity**.

**Decisión del usuario:** el cerebro debe incluir los componentes enumerados en la sección 2. El usuario reconoce que ya hay avances y pide aprovecharlos.

**Decisión del usuario:** cada módulo tendrá su propia interfaz; primero debe quedar funcionando el cerebro Infinity con lógica y después se integrarán los módulos uno por uno con sus interfaces.

**Autorización:** el usuario autoriza realizar los cambios necesarios hasta terminar la configuración y funciones del cerebro orquestador Infinity.

### Acuerdos previos conservados
- El chat principal debe conectar con Llama y admitir voz a texto y texto a voz.
- Debe poder crear/editar imágenes y vídeos usando IA local, externa, skills o MCP según disponibilidad.
- Supabase sigue siendo una integración existente a preservar; no cambiar credenciales ni tablas sin una necesidad concreta y autorización.
- Revisar repositorios y herramientas existentes para reutilizar capacidades, evitando reconstruir lo que ya existe.
- El editor multimedia debe aprender de preferencias, correcciones y aprobaciones; no modificar pesos/modelos automáticamente sin control.
- No crear ramas de prueba ni pedir al usuario que repita tareas de inspección ya autorizadas.

## 9. Registro incremental de cambios

| Fecha | Cambio | Archivos | Verificación | Commit |
|---|---|---|---|---|
| 2026-12-04 | Creación del historial maestro y consolidación de la especificación vigente | `docs/HISTORIAL_INFINITY.md` | Pendiente de verificar el commit | Pendiente |

## 10. Plantilla obligatoria para cada avance futuro

### AAAA-MM-DD — Título del avance
- **Objetivo:**
- **Decisión/acuerdo relacionado:**
- **Archivos modificados:**
- **Qué cambió y por qué:**
- **Capacidades conectadas:**
- **Pruebas ejecutadas y resultado:**
- **Limitaciones/pendientes:**
- **Commit/SHA:**

> **Regla de cierre:** marcar como terminado únicamente lo que haya sido integrado y verificado. Mantener pendientes explícitos para lo demás.
