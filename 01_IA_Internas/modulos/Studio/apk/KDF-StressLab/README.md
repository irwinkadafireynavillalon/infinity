# KDF-StressLab · Suite CLI 'encargate'

Suite de Pruebas, Emulación y Estrés Extremo para Android CLI (Termux / Android 14).

## Características Principales

1. **Comando Global `encargate`:**
   Disponible globalmente en el sistema ejecutando `encargate` desde cualquier directorio.
2. **5 Niveles de Pruebas:**
   - **Nivel 1 (Sintaxis & Bytecode):** Verificación de números mágicos DEX (035/037/038/039), checksum, consistencia de archivos, esquema y badging de `AndroidManifest.xml` con `aapt`/`aapt2`, análisis sintáctico AST de scripts.
   - **Nivel 2 (Superficie & Componentes):** Lanzamiento de Activities, verificación de `ClassNotFoundException` o `NoSuchMethodError`, Fuzzing de Intents con valores frontera.
   - **Nivel 3 (Caos & Fatiga Extrema):** Inyección de eventos masivos UI (Monkey), simulación de baja memoria (Low Memory Killer / `RUNNING_CRITICAL`), saturación multihilo de CPU para exponer condiciones de carrera y bloqueos.
   - **Nivel 4 (Cazador de Excepciones Ocultas):** Monitoreo continuo de `logcat` capturando crashes fatales, señales nativas (`SIGSEGV`, `SIGABRT`), ANRs y excepciones silenciadas en bloques `try-catch` (`System.err` / `CoroutineExceptionHandler`).
   - **Nivel 5 (Resiliencia & Reportes):** Puntuación automatizada de 0 a 100, veredicto de estabilidad y exportación de reportes en formatos JSON y Markdown a `/data/data/com.termux/files/home/Enpresa-O/05_Boveda_y_Documentacion/KDF-Reports/`.

## Comandos Rápidos

```bash
# Diagnóstico de binarios y dependencias del sistema
encargate doctor

# Listar el catálogo completo de pruebas
encargate list

# Análisis sintáctico y de estructura DEX/XML sin instalación
encargate syntax /ruta/a/la/app.apk
encargate syntax /ruta/a/codigo_fuente/

# Ejecutar la suite completa de pruebas
encargate test /ruta/a/la/app.apk --events 1500 --duration 30

# Modo de estrés extremo y caos
encargate stress /ruta/a/la/app.apk --events 3000 --duration 60
```
