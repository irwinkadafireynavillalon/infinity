# Skill: Infinity Cam (registro para la memoria de Infinity)

Solo informativo: Infinity puede copiarlo a su carpeta de skills/memoria con su flujo normal. No modifica nada por sí solo.

## Qué es
App Android de cámara (Flutter) que funciona sola. Infinity/Definity solo se conectan para: licencias Pro, actualizaciones, feedback y consultas a la IA local.

## Herramientas y dónde viven (todo dentro de Termux)
| Herramienta | Ruta | Para qué |
|---|---|---|
| `infinity-licencia.py` | `~/scripts/` (o la carpeta oficial de scripts) | Emitir/verificar licencias, buzón de feedback, leerlo |
| `infinity-doctor.sh` | `~/scripts/` | Diagnóstico de solo lectura del llama (4444/4250) |
| Datos | `~/.infinity/licencia/` y `~/.infinity/feedback/` | Llave privada (respaldada al rotar), registro de licencias emitidas, feedback recibido |

## Comandos
- `infinity-licencia emitir --device <ID> --plan lifetime|monthly|yearly|trial [--dias N]`
- `infinity-licencia verificar <clave>`
- `infinity-licencia feedback-server [--port 4446]` y `infinity-licencia feedback [N]`
- `infinity-licencia rotar --si` (respalda la llave anterior; hay que pegar la nueva pública en la app)

## Control de la cámara desde Infinity (Intent de Android)
`am start -a android.intent.action.VIEW -d "infinitycam://shot?mode=micro&zoom=3&flash=torch"`
Modos: photo, video, hdr, night, micro, faces, lab. (micro/faces/lab requieren Pro.)
Manifiesto completo: `infinity-cam-tools.json` en el repositorio.

## Reglas que respeta
- Nada se borra ni se sobrescribe sin respaldo; el registro de licencias solo se agrega.
- Los entregables de la app (fotos/videos) van a la galería, en el álbum "Infinity Cam".
- La llave privada nunca viaja a la app ni a GitHub.
