# Alpha · Infinity CyberLab

Alpha está integrado al catálogo de módulos como servicio local (`alpha`, puerto registrado 4454). Su interfaz muestra las herramientas y su estado real.

## Herramienta disponible

- **OSINT de nombre de usuario con Sherlock**: consulta fuentes web públicas, pide confirmación antes de acceder a Internet, valida el formato del usuario y limita cada consulta a 25 sitios. Una coincidencia solo indica que un perfil público podría existir; no valida identidad.

El resto de las áreas CyberLab (auditoría de red, seguridad web, Android, forense, contraseñas y NetHunter) permanece desactivado hasta integrar herramientas comprobables. `install.sh` de NetHunter es manual e independiente; no se ejecuta al iniciar Infinity.

## Dependencias

El endpoint `/health` y la interfaz funcionan sin Sherlock instalado. Para activar búsquedas, instala las dependencias de ejecución de la API en el mismo Python de Infinity:

```sh
python -m pip install -r 01_IA_Internas/modulos/Alpha/requirements.txt
```

Consulta `/api/tools` para comprobar el estado antes de usar OSINT. Las búsquedas no se ejecutan sin confirmación explícita. La exportación XLSX del CLI original de Sherlock requiere aparte `pandas` y `openpyxl`; Alpha no los necesita para las búsquedas web.
