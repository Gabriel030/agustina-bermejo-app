---
title: Versionar el plan de estudios
section: set-up-school-year
roles: [administrativo, subdirector]
status: publicado
screens: ["gestion-academica/carreras/:id"]
last_review: 2026-12-29
---

## Para qué sirve

El plan de estudios es la lista de materias de una carrera, ordenadas por año y cuatrimestre, con sus correlativas. Cada cohorte cursa con un plan. Esta tarea explica cómo armar esa lista y cómo crear, activar y vencer versiones del plan.

![Pestaña Versiones del plan de estudios con los planes y su vigencia](/ayuda/capturas/plan-de-estudios.webp)

## Quién puede

Administrativo y Subdirector. Entran desde «Carreras y materias» (menú «Oferta y calendario»), solapa «Carreras», abriendo la carrera. Las materias están en la solapa «Plan de estudios» y las versiones del plan, en la solapa «Versiones».

## Pasos

En la solapa «Versiones», cada fila muestra cuántas materias tiene y su estado: Borrador, Programada, Vigente, «Vence el» con la fecha, o Vencida. Si una versión todavía no tiene materias, dice «Sin materias». El botón de información explica que cada cohorte nueva toma la versión vigente.

Agregar una materia al plan:

![Plan de estudios con las materias de cada año y sus botones Editar y Correlativas](/ayuda/capturas/plan-de-estudios-por-anio.webp)

1. Abrí la carrera. En «Plan de estudios» hay un bloque por año. Arriba, el selector «Versión» muestra la vigente; para cargar materias en un borrador, elegí el borrador. Las versiones vencidas o bloqueadas se ven en solo lectura.
2. Tocá «Agregar materia», arriba o dentro del año que corresponda.
3. En el panel «Agregar materia», buscá la materia en «Buscar materia activa…» y elegila.
4. Elegí la «Categoría»: Obligatoria, Obligatoria adicional o Electiva.
5. Completá el año, el «Cuatrimestre» (1.° cuatrimestre, 2.° cuatrimestre, Anual o Sin especificar) y, si la carrera usa créditos, los créditos. Si la categoría es Electiva, elegí el «Grupo electivo».
6. Tocá «Agregar». Aparece «Materia agregada al plan».

Definir correlativas:

![Panel Correlativas y co-requisitos con lo que exige cada correlativa para cursar, rendir y promocionar](/ayuda/capturas/correlativas-del-plan.webp)

1. En la fila de la materia tocá «Correlativas».
2. En el panel «Correlativas y co-requisitos» tocá «Agregar una», o «Agregar varias» para elegir varias materias de un mismo año.
3. Elegí la materia correlativa y, para cada momento («Para cursar», «Para rendir el final» y «Para promocionar»), qué se exige: «No exige», «Regularizada» o «Aprobada». Si querés, indicá la «Nota mínima».
4. Tocá «Agregar», o «Crear N correlativas» si elegiste varias.
5. Para cambiar lo que exige una correlativa ya cargada, cambiá los selectores de su tarjeta y tocá «Guardar».
6. Para un co-requisito, tocá «Agregar co-requisito», elegí la materia y tocá «Agregar».
7. Para quitar una correlativa o un co-requisito, usá el botón de papelera y confirmá.

Quitar una materia: en su fila tocá «Quitar del plan» y confirmá con «Quitar del plan». La materia queda inactiva en el plan. Para recuperarla, usá «Volver a agregar al plan».

Crear una versión nueva del plan:

1. En la carrera, abrí la solapa «Versiones» y tocá «Crear versión».
2. Escribí el «Nombre», el «Inicio de vigencia» y elegí en «Copiar de» la versión de la que querés partir (aparece elegida la vigente) o «Sin copiar (en blanco)».
3. Tocá «Crear borrador». La versión queda como «Borrador». Cargale las materias desde «Plan de estudios», eligiéndola en «Versión».
4. Si la versión actual tiene alumnos, aparece «Bloqueada: N alumnos» y no se puede editar. Tocá «Crear versión nueva a partir de esta» para armar una copia.

Activar una versión:

1. En la fila del borrador tocá «Activar». Si no tiene materias, el botón está deshabilitado y dice «Agregá materias para activar».
2. En el paso «Cambios» indicá cuándo vence la versión vigente (se propone el día previo al inicio de la nueva) y, si querés, la «Fecha límite de egreso».
3. Tocá «Continuar», revisá la tabla «Hoy», «Nuevo» y «Diferencia» y tocá «Activar versión». Si empieza más adelante, queda «Programada» hasta su fecha de inicio.

Vencer una versión:

1. En la fila de la versión vigente tocá «Vencer».
2. En «Cambios» indicá la fecha de vencimiento (hoy o futura) y, si querés, la fecha límite de egreso.
3. Tocá «Continuar», revisá la tabla y tocá «Vencer versión».

## Reglas

- Solo se agregan materias activas del banco. Una materia que el director todavía no aprobó no entra al plan.
- Una materia no puede estar dos veces en el mismo plan.
- Una materia obligatoria necesita año y cuatrimestre. Una electiva necesita el grupo electivo, que tiene que estar asignado a la carrera.
- El año tiene que estar entre 1 y la duración de la carrera.
- En una carrera «Con créditos», los créditos son obligatorios al agregar la materia. En una carrera «Sin créditos» el campo no aparece.
- Una materia no se puede desactivar mientras sea correlativa de otra que sigue activa. Primero se quita la correlatividad.
- Una cohorte solo se puede abrir si su plan de estudios está vigente.
- Una versión con alumnos matriculados no se edita como un borrador. El Director puede corregirla (ver «Corregir un plan de estudios con alumnos»). Los alumnos de una versión vencida siguen en ella hasta egresar.
- Activar una versión vence la vigente anterior. Esta pantalla no pasa alumnos de una versión a otra.
- El plan de una cohorte se fija al crearla. La pantalla de cohortes no permite cambiarlo.

## Qué pasa después

Las materias del primer año del plan son las que se controlan al abrir una cohorte: cada una necesita comisión aprobada. Ver «Abrir una cohorte».

## Errores comunes

- «El plan de estudios tiene alumnos matriculados y no se puede editar. Creá una versión nueva del plan.»: aparece al agregar una materia a una versión bloqueada, y «Agregar» queda deshabilitado. Podés crear la versión nueva desde la solapa «Versiones».
- «La materia todavía no está aprobada y no se puede agregar al plan»: pedile al director que la apruebe. Ver «Crear una materia y un curso».
- «Esa materia ya forma parte del plan de esta carrera».
- «Faltan datos que exige la categoría elegida»: completá año, cuatrimestre o grupo según la categoría.
- «La materia es correlativa de otra que sigue activa»: quitá primero la correlatividad.
- «Otra persona ya cambió esta versión»: tocá «Actualizar» para ver el estado actual de las versiones.
- «El plan de estudios no tiene materias»: agregá al menos una materia al borrador antes de activarlo.
