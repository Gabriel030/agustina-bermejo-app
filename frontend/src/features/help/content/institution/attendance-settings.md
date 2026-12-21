---
title: Configurar los tipos de inasistencia y las reincorporaciones
section: institution
roles: [director]
status: borrador
screens: ["configuracion-de-asistencia"]
last_review: 2026-12-21
---

## Para qué sirve

Para definir cuánto pesa cada tipo de inasistencia en el límite de inasistencias de una comisión y cuántas veces puede reincorporarse un alumno libre por inasistencias en un ciclo.

## Quién puede

Solo el Director. Se entra desde el menú Instituto, en «Configuración de asistencia». El Subdirector y el Preceptor asignan el tipo a cada inasistencia desde las faltas del alumno; la reincorporación la deciden el Director y el Subdirector.

## Pasos

1. Entrá a «Configuración de asistencia». Arriba ves los tipos de inasistencia con su ponderación y su estado.
2. Tocá «Nuevo» para crear un tipo. Escribí el nombre y elegí «No cuenta», «Media falta», «Falta completa» u «Otro valor» entre 0 y 1.
3. Tocá una fila para cambiar el nombre o la ponderación de un tipo, o para desactivarlo o reactivarlo.
4. Abajo, en «Reincorporaciones», activá «Permitir reincorporaciones», escribí el «Tope por alumno y ciclo» (número entero de 1 o más) y tocá «Revisar cambios».
5. En la confirmación mirá la tabla «Hoy / Nuevo / Diferencia» y tocá «Aplicar tope».

## Reglas

- Un tipo que ya se usó no puede cambiar su ponderación: si necesitás otra, creá un tipo nuevo.
- Un tipo desactivado deja de ofrecerse, pero las inasistencias que ya lo tienen conservan su ponderación.
- Una inasistencia sin tipo cuenta completa.
- No hay un tope por defecto: mientras no lo fijes, nadie puede reincorporar alumnos.
- Una vez habilitadas las reincorporaciones, solo se puede cambiar el tope.

## Qué pasa después

- El límite de inasistencias de cada comisión se calcula con la ponderación de cada inasistencia.
- Un alumno reincorporado deja de figurar como libre en esa comisión; sus faltas y su historial no se modifican.

## Errores comunes

- «Ya existe un tipo de inasistencia con ese nombre»: elegí otro nombre.
- «El alumno ya alcanzó el tope de reincorporaciones de este ciclo»: pedile a la Dirección que suba el tope si corresponde.
