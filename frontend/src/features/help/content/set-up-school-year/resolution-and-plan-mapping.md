---
title: Cargar la resolución y mapear el plan nuevo
section: set-up-school-year
roles: [administrativo, director]
status: publicado
screens: ["gestion-academica/planes/:planId/resolucion"]
last_review: 2026-12-23
---

## Para qué sirve

Cuando una resolución cambia el plan de estudios de una carrera, la nueva versión del plan tiene que quedar ligada a esa resolución y tiene que decir qué pasa con cada materia de la versión anterior. Esta tarea carga la resolución y arma el mapeo entre los dos planes.

## Quién puede

Administración y Dirección. Para ver la resolución hace falta el permiso de resoluciones; para armar y publicar el mapeo, el permiso de mapeo.

## Pasos

Para llegar, en la carrera abrí la pestaña **Versiones** y usá **Resolución y mapeo** en la fila del plan. Ahí hay dos pasos.

1. **Resolución**: completá el número, el organismo, la fecha de emisión y desde cuándo rige para los ingresantes. Si reemplaza a otra resolución, elegila en **Reemplaza a**. Al guardar, la resolución queda ligada al plan y pasás al paso 2.
2. **Armar el plan**: revisá el chequeo previo, armá el mapeo de materias y publicalo.

En el mapeo, cada fila compara una materia de la versión vigente (a la izquierda) con la materia nueva (a la derecha, resaltada). Elegí el tipo: misma materia, equivalente, reemplazada, se quita o nueva. En una materia reemplazada, **Aprueba** indica si los alumnos que ya la aprobaron la siguen teniendo aprobada. **Regularidad** indica si una cursada regular sin final pasa al plan nuevo. **Correlativas** abre las correlativas de la materia nueva.

Cuando dos materias vigentes se convierten en una sola, la tabla muestra un bloque de **fusión**: elegís una vez si hace falta aprobar todas las materias de origen (**Todas aprobadas**) o alcanza con una (**Alcanza con una**). **Ver solo lo que cambió** oculta las filas sin cambios.

## Reglas

- El chequeo previo advierte, pero solo los créditos bloquean: si las materias no alcanzan los créditos requeridos, el plan no se puede activar. Una carrera «Sin créditos» no tiene ese bloqueo.
- **Guardar cambios** guarda el borrador. **Recalcular propuestas** vuelve a calcular los tipos sugeridos.
- **Publicar mapeo** solo se habilita cuando no quedan errores.
- Publicar no cambia de plan a ningún alumno: solo habilita la vista previa y el pase.
- Una versión publicada no se edita. Para cambiarla, usá **Armar una versión nueva**.

## Qué pasa después

Al publicar, el mapeo queda como versión publicada del plan. Las aprobaciones de la resolución, la lista de alumnos afectados y el pase de alumnos llegan en una próxima entrega.

## Errores comunes

- **Faltan créditos**: agregá materias al plan o revisá los créditos requeridos. El mensaje indica cuántos faltan.
- **Una materia no tiene destino**: en el mapeo, asigná a la materia un tipo y, si corresponde, su destino.
- **El mapeo publicado está desactualizado**: una materia cambió desde que se publicó. Armá una versión nueva para cubrirla.
