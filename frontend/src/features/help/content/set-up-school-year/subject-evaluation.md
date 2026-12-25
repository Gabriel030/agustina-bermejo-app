---
title: Definir la evaluación de una materia y encontrar las que no la tienen
section: set-up-school-year
roles: [administrativo, subdirector, director]
status: publicado
screens: ["gestion-academica", "gestion-academica/nueva", "gestion-academica/:id", "gestion-academica/asignar-evaluacion"]
last_review: 2026-12-25
---

## Para qué sirve

Toda materia nueva tiene que tener su evaluación definida desde que se crea. Esta tarea explica dónde se carga, cómo encontrar en el banco las materias que todavía no la tienen y cómo asignarles de una vez el mismo esquema a varias.

## Quién puede

Administrativo y Subdirector crean y editan materias. El filtro «Sin evaluación» del banco de materias está en la pantalla del Administrativo. La asignación a varias materias a la vez la hacen Administrativo y Director.

## Pasos

**Definir la evaluación al crear una materia**

1. En «Carreras y materias», solapa «Banco de materias», tocá «Nueva materia».
2. Completá «Identificación» y «Detalle programático».
3. En el paso «Dictado y evaluación», además de la «Modalidad de calificación», completá el bloque «Evaluación». Sin eso el paso no queda completo y no se puede guardar el borrador.
4. Guardá el borrador y enviala a aprobación como siempre.

**Encontrar las materias sin evaluación (Administrativo)**

1. En «Banco de materias», mirá la columna «Evaluación»: muestra el régimen de cada materia («Promocional», «Final obligatorio» o «Sin final»), o «Sin evaluación» si todavía no tiene.
2. Con el filtro «Filtrar materias por evaluación» elegí «Sin evaluación». La cantidad de cada opción se ajusta a la pestaña de estado que tenés elegida.
3. Tocá el nombre de la materia para abrir su ficha y definirle la evaluación.
4. Si no queda ninguna, aparece «Todas las materias tienen evaluación» y el botón «Ver todas las materias».

**Asignar un esquema a varias materias a la vez (Administrativo o Director)**

1. En «Banco de materias» marcá las materias con su casilla («Seleccionar todas» marca las de la lista visible).
2. En la barra de selección tocá «Asignar evaluación…». Se abre «Asignar evaluación», con tres pasos: «Esquema», «Confirmar» y «Resultado».
3. En «Esquema» elegí el «Esquema de evaluación». Debajo ves sus parciales, TPs, régimen y mínimos. Las comisiones heredan el esquema.
4. Tocá para revisar. En «Confirmar» se lee «Se asigna «…» a N de M materias». Las tablas muestran, materia por materia, la «Evaluación hoy» y qué pasa con cada una.
5. Si todo está bien, tocá «Asignar a N materias». Para cambiar de esquema o de selección, tocá el botón para volver.
6. En «Resultado» ves «Evaluación asignada a N materias» y las que cambiaron o quedaron sin cambios mientras confirmabas. Tocá el botón para volver a «Gestión académica».

## Reglas

- No se puede crear una materia sin evaluación: el sistema responde «La materia necesita una evaluación definida.»
- La evaluación se define en la materia y las comisiones la heredan.
- Desde la ficha de una materia, la evaluación no se puede cambiar si alguna de sus comisiones ya tiene notas cargadas: «No se puede cambiar la evaluación: ya hay comisiones con notas cargadas.» La asignación masiva sí lo permite cuando el esquema nuevo admite las notas que ya están cargadas; si no las admite, la materia queda bloqueada con «Notas incompatibles».
- La asignación masiva deja afuera, y lo explica en la tabla, las materias con «Cursada cerrada», «En revisión», «Ya tiene este esquema» y «Notas incompatibles» (tienen más parciales cargados de los que admite el esquema nuevo).
- Si hay materias con notas cargadas que el esquema nuevo sí admite, no se pierde ninguna nota; las condiciones de aprobación de los alumnos se recalculan con las reglas nuevas.
- Si no queda ninguna materia que admita el cambio, el botón queda deshabilitado y la pantalla dice «Nada para asignar».
- Las materias que ya existían sin evaluación siguen figurando como «Sin evaluación» hasta que se les defina una.

## Qué pasa después

La materia queda con su régimen visible en el banco y sus comisiones heredan la evaluación.

## Errores comunes

- «No pudimos asignar la evaluación»: tocá «Reintentar asignación».
- Entrar a «Asignar evaluación» sin materias elegidas («No elegiste materias»): volvé al banco, marcá materias y repetí.
- Querer enviar a aprobación una materia sin evaluación: completá el bloque «Evaluación» del paso «Dictado y evaluación».
- No ver el filtro «Sin evaluación»: está en el banco de materias del Administrativo, no en la pantalla de Dirección.
