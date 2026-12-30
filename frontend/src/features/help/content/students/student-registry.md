---
title: Consultar el padrón y el legajo del alumno
section: students
roles: [preceptor, administrativo, subdirector, director]
status: publicado
screens: ["alumnos", "alumnos/:id", "alumnos/nuevo", "oferta-academica/ciclos/:cycleId/comisiones/:sectionId/inscriptos"]
last_review: 2026-12-29
---

## Para qué sirve

El **Padrón de alumnos** lista a todos; el legajo muestra la ficha completa de cada uno.

![Pantalla Padrón de alumnos con la lista de alumnos activos y sus datos](/ayuda/capturas/padron-de-alumnos.webp)

## Quién puede

- **Preceptor, Administrativo, Subdirector y Director.**

## Pasos

1. Entrá a **Alumnos**. Buscá por nombre, apellido, DNI o legajo.
2. Los filtros muestran quiénes tienen asistencia en riesgo, libres por inasistencias, email sin verificar o documentación pendiente.
3. La pestaña de prospectos lista a los alumnos dados de alta sin confirmar.
4. Abrí un alumno para ver el legajo. Tiene cinco pestañas: **Datos personales**, **Académico**, **Evaluación**, **Plan de estudio** y **Financiero**.
5. Para dar de alta a alguien, tocá **Nuevo alumno**.
6. Para ver los inscriptos de una comisión, abrí la comisión desde **Ciclos y comisiones**: **Inscriptos y asistencia**.

## Reglas

- En el listado y en la ficha se ve el estado de la cuenta: **Cuenta activa**, **Invitación pendiente** (tiene una contraseña temporal vigente) o **Nunca ingresó**.
- A quien todavía no activó la cuenta se le puede tocar **Reenviar invitación**. Si tiene el email sin verificar, **Reenviar verificación**.

- En **Académico** ves créditos (o las obligatorias pendientes, si la carrera no usa créditos), promedio, condición y, por materia, si es elegible para egresar.
- Una materia puede figurar como **Promocionada · falta aprobar**: queda pendiente mientras falte aprobar una correlativa. Se aprueba sola cuando se aprueba esa correlativa.
- Pendiente de #1775: la promoción pendiente vence a los 5 años por defecto (configurable). Esta frase no vale hasta que se mergee ese PR.
- Un alumno menor de edad lleva la marca **Menor de edad**.
- Un alumno dado de baja se ve como **Dado de baja**. Se puede **Reactivar alumno** con un motivo: conserva su historia, pero no se reactivan las carreras finalizadas o dadas de baja.

## Qué pasa después

- Dar de baja o reactivar queda registrado con su motivo.

## Errores comunes

- Buscar por un dato que no coincide: «No se encontraron alumnos que coincidan con la búsqueda».
- Esperar ver un alumno recién dado de alta en la lista principal: si no confirmó, está en prospectos.
