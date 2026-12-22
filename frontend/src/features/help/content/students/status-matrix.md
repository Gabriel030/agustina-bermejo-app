---
title: Consultar la matriz de estados por materia
section: students
roles: [administrativo, subdirector, director]
status: publicado
screens: ["reportes/matriz-de-estados"]
last_review: 2026-12-21
---

## Para qué sirve

Muestra a cada alumno de un plan de estudios, materia por materia, con su estado en cada una (aprobada, cursando, final pendiente, etc.). Sirve para ver el avance de una cohorte y para exportarlo. Se abre desde el índice de reportes (ver «Consultar el índice de reportes académicos»).

## Quién puede

- **Administrativo, Subdirector y Director.** Hace falta el permiso de reportes; sin él la pantalla avisa «No tenés permiso para ver esta matriz» y hay que pedirlo a Dirección.
- Exportar requiere además el permiso de exportar reportes. Sin él, el botón **Exportar** queda desactivado.

## Pasos

1. Entrá a **Reportes** y abrí **Matriz de estados por materia**.
2. En el bloque **Parámetros** elegí la **Carrera** y después el **Plan de estudios**. Hasta elegir el plan no se muestra la matriz.
3. Si querés acotar, usá **Cohorte**, **Año de ingreso**, **Estado en una materia** y **Orden** (**Por apellido** o **Por avance**). También podés tildar **Materias restantes**, **Finales pendientes** o **Recursantes**.
4. Para buscar a una persona, escribí en **Buscar alumno**.
5. Para sacar todos los parámetros, tocá **Limpiar todos**.
6. Para llevarte la matriz, tocá **Exportar** y elegí **PDF con membrete** o **Planilla**. Con **Firmantes del reporte** ves, o si tenés permiso configurás, quiénes firman el PDF.

## Reglas

- Cada fila es un alumno y cada columna una materia del plan. Los estados posibles son **Aprobada**, **Final pendiente**, **Recursa**, **Cursando**, **Aprobación pendiente** y **Sin cursar**.
- Se ven 25 alumnos por página.
- Lo que exportás respeta los parámetros y la búsqueda que tenés puestos.
- La exportación incluye el DNI de los alumnos solo si tu rol tiene permiso sobre datos personales, y queda registrada en auditoría.

## Qué pasa después

- Se descarga el archivo elegido, con la fecha de emisión y los parámetros usados.
- Los estados se calculan con los datos de ese momento: si cambian las notas, cambia la matriz al volver a abrirla.

## Errores comunes

- **«Elegí un plan para ver la matriz»:** falta elegir carrera y plan.
- **«No hay alumnos con estos filtros»:** quitá algún parámetro con **Limpiar filtros**.
- **«Este plan todavía no tiene alumnos»:** todavía no hay inscriptos en ese plan.
- **«Tu rol puede ver este reporte pero no exportarlo»:** pedí el permiso a Dirección.
