---
title: Crear una materia y un curso
section: set-up-school-year
roles: [administrativo, subdirector, director]
status: publicado
screens: ["gestion-academica", "gestion-academica/nueva", "gestion-academica/:id", "gestion-academica/cursos/nueva", "gestion-academica/cursos/:id", "gestion-academica/cursos/:id/editar"]
last_review: 2026-12-30
---

## Para qué sirve

La materia es la unidad que se suma al plan de una carrera. Se crea en el banco de materias y necesita la aprobación del director antes de poder usarse. El curso es una oferta aparte, con su propio cupo, cuota y temario, que no depende de una carrera.

![Pantalla Gestión académica con el resumen de carreras, cursos y materias](/ayuda/capturas/crear-materia-y-curso.webp)

![Banco de materias con el estado, la carrera y la carga horaria de cada una](/ayuda/capturas/banco-de-materias.webp)

## Quién puede

- Administrativo y Subdirector: crean y editan materias y cursos. Entran por «Carreras y materias», en el menú «Oferta y calendario».
- Director: aprueba o rechaza las materias. En «Carreras y materias» ve la lista «Pendientes de aprobación».

## Pasos

Crear una materia (Administrativo o Subdirector):

1. Entrá a «Carreras y materias». La solapa «Banco de materias» es la primera.
2. Tocá «Nueva materia».
3. Paso «Identificación»: completá «Código» (hasta 4 caracteres) y «Nombre».
4. Paso «Detalle programático»: cargá las «Horas semanales teóricas» o las «Horas semanales prácticas». Alcanza con una de las dos. Podés sumar una «Descripción».
5. Paso «Dictado y evaluación»: elegí la «Modalidad de calificación» (Numérica 1–10 o Aprobado / Desaprobado) y completá el bloque «Evaluación» (obligatorio; ver «Definir la evaluación de una materia»). Si querés, indicá los «Intentos máximos de examen final».
6. Tocá «Guardar borrador». Si falta algo, debajo del botón dice «Para guardar falta completar:» y lo que falta.
7. En el paso «Aprobación» tocá «Enviar a aprobación».

Aprobar una materia (Director):

1. Entrá a «Carreras y materias». Aparece «Pendientes de aprobación».
2. En la fila de la materia tocá «Aprobar». Aparece «Materia aprobada».
3. Para rechazarla tocá «Rechazar», escribí el motivo y confirmá. Administración ve ese motivo en la materia rechazada y puede corregirla y volver a enviarla con «Volver a enviar a aprobación».

En la ficha de la materia, **Programa** abre su programa (ver «Cargar y publicar el programa de una materia o módulo») y **Opciones de la materia** define si cuenta para egresar, si entra en el promedio y si se puede rendir libre.

Dar de baja o reactivar una materia: en su ficha, «Dar de baja» y «Reactivar». Una materia dada de baja pasa a la solapa «Inactivas» del banco.

Crear un curso (Administrativo o Subdirector):

1. En «Carreras y materias» elegí la solapa «Cursos» y tocá «Nuevo curso».
2. Paso «Datos básicos»: completá «Nombre del curso», «Período académico», «Cupo», «Cuota mensual» y «Responsable». Si tu precio necesita aprobación, completá también «Rige desde» (una fecha posterior a hoy). Elegí la «Categoría» (obligatoria) y, si querés, la «Modalidad». Ver «Asignar la categoría a una carrera o un curso».
3. En «Responsable» elegí al menos un preceptor. Es el preceptor de todo el curso.
4. Tocá «Continuar».
5. Paso «Detalle»: completá «Duración (meses)». Si querés, agregá «Horario», «Carga horaria (horas)», «Inicio de inscripción» y «Cierre de inscripción». Al final están «Título que otorga» (hasta 200 caracteres), «A quién va dirigido y qué se aprende» y «Requisitos de admisión»: son opcionales y el alumno los ve en el catálogo.
6. Tocá «Crear curso». Aparece «Curso creado» y se abre la ficha.
7. En la ficha, en «Temario», tocá «Agregar módulo» para cargar los módulos: «Nombre» (obligatorio), «Hs. semanales», «Orden», «Recurrencia» y «Tipo de calificación». Tocá «Agregar».

La ficha del curso es la misma para todos los roles. Con «Editar» se cambian los datos, se revisan y se aplican. En «Publicación» están la imagen, «Desactivar» o «Activar», y «Publicar en catálogo» o «Retirar del catálogo». Cada persona ve las acciones que sus permisos habilitan; el Director y el Preceptor la abren desde «Ciclos y comisiones».

Para cambiar el título, a quién va dirigido o los requisitos de un curso ya creado, tocá «Editar»: están en el bloque «Título y perfil». Si dejás un campo vacío, deja de mostrarse en el catálogo.

## Reglas

- El código de la materia tiene como máximo 4 caracteres. Una vez aprobada, el código no se puede cambiar.
- El código y el nombre no se pueden repetir en el banco.
- Una materia pendiente de aprobación no se puede editar hasta que el director la revise.
- Una materia aprobada con comisiones previas no puede cambiar la modalidad de calificación, los intentos ni las horas.
- No se pueden abrir comisiones de una materia en borrador. Tiene que estar aprobada y activa.
- El curso necesita al menos un preceptor responsable. Sin eso, el paso «Datos básicos» no deja continuar y aparece «Elegí al menos un preceptor.».
- Si no sos director ni subdirector, el precio espera la aprobación del director. Hasta entonces el curso no aparece en el catálogo ni acepta inscripciones, y la ficha muestra «Precio pendiente». Si la fecha de «Rige desde» llega sin decisión, el precio vence; si el director lo rechaza o vence, cargá uno nuevo desde «Editar».
- El cupo del curso es un número entero de al menos 1. La cuota tiene que ser mayor que cero.
- El cierre de inscripción del curso no puede ser anterior a la apertura.

## Qué pasa después

Una materia aprobada y activa se puede agregar al plan de una carrera y abrir en comisiones. Un curso creado se ofrece desde «Ciclos y comisiones», donde el preceptor arma su ciclo y las comisiones.

## Errores comunes

- «Ya existe una materia con ese código o ese nombre».
- «La materia está pendiente de aprobación y no se puede editar hasta que dirección la revise».
- «Faltan datos obligatorios: cargá al menos un tipo de horas semanales y la modalidad de calificación». Pasa al enviar a aprobación con la materia incompleta.
- Intentar abrir comisiones de una materia que sigue en borrador: la pantalla de comisiones muestra que el director tiene que aprobarla antes.

**Pendiente de verificar:** quién ve la materia rechazada y dónde se muestra el motivo para Administración (el cartel «Dirección rechazó esta materia» está en el asistente de la materia). Tampoco se verificó si el Subdirector puede dar de baja o reactivar materias, ni cómo se asigna una materia al curso más allá del temario por módulos.
