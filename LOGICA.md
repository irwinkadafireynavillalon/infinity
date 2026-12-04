# LOGICA KDF-LX-AO v1 — CONGELADA (no se cambia sin autorización expresa del dueño)

## 1. Principio
Cada pieza hace UNA especialidad. Ningún modelo hace todo. Nada avanza hasta que la pieza anterior responde.

## 2. Piezas y especialidad
| Pieza | Puerto | Especialidad |
|---|---|---|
| Orquestador (interfaz + KDF-LUX CLI) | 4445 / terminal | recibe lo que pides, lo divide y reparte; no hace trabajo pesado |
| Llama local | 4444 | razonar y conversar (un solo modelo cargado) |
| API | 4446 | inferencia, embeddings, RAG |
| Studio | 4443 | crear aplicaciones |
| Taller | 4442 | reparar / flashear |
| Media | 4447 | crear y editar imágenes y video |
| Memory | 4448 | memoria local; Supabase es la copia en la nube |
| termux-mcp | 8080 | manos: ejecuta comandos en el teléfono |
| Revisor | (sin puerto) | verifica CADA salida antes de aceptarla |

## 3. Protocolo obligatorio
SOLICITUD -> ACUSE -> RESULTADO -> REVISIÓN -> ACEPTADO
- Cada mensaje lleva id, de, para, tarea y estado, y queda en infinity_bitacora.
- Sin ACUSE en 5 s o sin RESULTADO en el plazo de la tarea: 1 reintento; si falla, se detiene y se avisa. Nunca se sigue a ciegas.
- Ningún paso oculta errores (nada de || true).
- El Revisor puede devolver el trabajo; se corrige y repite, máximo 3 vueltas; luego se avisa al dueño.
- Nadie instala, borra ni cambia configuración sin el "sí" del dueño.

## 4. Memoria
- Viva: Supabase, en cubos. Conversaciones con canal cli | servidor | app (separadas, misma base).
- Tres cachés locales de ~200 MB: [1] guía local (zona, noticias, mapas, avisos), [2] técnica (Termux, Android, modelos y configuraciones), [3] por definir antes de crearla. Se renuevan cada semana: sale lo viejo, entra lo nuevo.

## 5. Recursos (propuesta pendiente del "sí" del dueño; cifras aproximadas, Moto G24 con ~1.4 GB libres)
- llama 1B Q4: ~0.8 GB; cada servicio Python: ~60-100 MB.
- Un solo modelo cargado. Siempre encendidos: llama, orquestador, memory. Media, Studio y Taller bajo demanda y se apagan al terminar.

## 6. Qué está congelado
Puertos, roles, protocolo y cachés (secciones 1 a 4). Cambiarlos = versión nueva (v2) con autorización.
