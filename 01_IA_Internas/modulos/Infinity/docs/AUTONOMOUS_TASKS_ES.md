# Supervisor autónomo y refutador de Infinity

Infinity incorpora un ciclo de trabajo supervisado para que los encargos ordinarios
avancen sin pedir al usuario confirmaciones intermedias:

1. El agente ejecutor realiza el trabajo con las herramientas autorizadas.
2. Un verificador independiente inspecciona el resultado y aporta evidencias.
3. Si encuentra defectos, devuelve instrucciones concretas al ejecutor.
4. El ciclo se repite automáticamente hasta aprobar o alcanzar el límite de intentos.
5. Si no se resuelve, la tarea queda como `needs_attention`; nunca se etiqueta como terminada.

## Estados

- `pending`: tarea creada.
- `awaiting_approval`: requiere autorización antes de ejecutar.
- `completed`: el verificador independiente aprobó el resultado.
- `needs_attention`: agotó los intentos automáticos sin aprobar.

## Autonomía y límites

Las tareas rutinarias no requieren confirmaciones intermedias. El supervisor pide
autorización para operaciones destructivas, cambios de credenciales y acciones
externas como compras, envíos o despliegues de producción. Las tareas que fallen
repetidamente se escalan con hallazgos y evidencias para que el usuario solo tenga
que intervenir cuando exista un bloqueo real.

El supervisor es un coordinador: no ejecuta comandos arbitrarios ni concede
permisos por sí solo. El ejecutor debe usar el registro de herramientas/permisos
de Infinity; el verificador debe ser independiente del ejecutor. Los estados se
pueden persistir en JSON con permisos locales restrictivos.

## Integración

Importar `run_supervised` desde `modulos.Infinity.task_supervisor`. Enlazarlo al
agente de tareas y al gestor de herramientas cuando se conecte el runtime de
ejecución. `guardian.py` continúa siendo el supervisor de salud de servicios;
este componente supervisa la calidad de los encargos y sus resultados.
