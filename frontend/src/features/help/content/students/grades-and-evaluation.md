---
title: Cargar notas y revisar la evaluación
section: students
roles: [docente, director]
status: publicado
screens: ["oferta-academica/ciclos/:cycleId/comisiones/:sectionId/notas", "esquemas-evaluacion", "revisar-configuracion/:sectionId", "aprobaciones/configuracion-evaluacion"]
last_review: 2026-12-21
---

## Para qué sirve

El docente configura cómo se evalúa su comisión y carga las notas. El Director define los esquemas y aprueba las configuraciones.

![Pantalla Esquemas de evaluación con la lista de esquemas y el formulario Nuevo esquema](/ayuda/capturas/esquemas-de-evaluacion.webp)

## Quién puede

- **Docente:** envía la configuración de su comisión y carga y publica notas.
- **Director:** crea esquemas de evaluación y aprueba o rechaza configuraciones.

## Pasos

Docente, configuración:

1. En **Mis comisiones** tocá **Configurar evaluación**.
2. Revisá el esquema institucional (mínimo para la cursada regular, nota para aprobar el final, si es promocional). Lo define Dirección y no se edita acá.
3. Cargá las fechas de parciales y entregas de TP. La vista de calendario ayuda.
4. **Guardar borrador** o **Enviar a aprobación**.

Docente, notas:

1. Abrí la comisión y entrá a **Evaluación**.
2. Cargá cada nota de 1 a 10 (admite coma, por ejemplo 7,5).
3. **Guardar notas**.
4. Cuando están guardadas, tocá **Publicar** el parcial, TP o final. Antes de publicar se pide confirmación.

Director:

1. En **Esquemas de evaluación**, **Nuevo esquema** con nombre, cursada regular, nota de aprobación, parciales, final y promoción (nota de corte).
2. En **Aprobaciones**, abrí la configuración enviada y tocá **Aprobar configuración** o **Rechazar configuración** (con motivo).

## Reglas

- Una nota publicada queda bloqueada: si hay un error, se pide a Dirección.
- La nota final de un examen final se carga desde la mesa de examen, no desde esta grilla.
- Un esquema **En uso** no se edita: se crea uno nuevo.
- La nota de promoción no puede ser menor que la de aprobación ni la de regularidad.
- Las fechas no pueden caer fuera del cuatrimestre, en un feriado ni en domingo. Los llamados a final tienen que ser posteriores al último parcial.
- Si venció el plazo, el docente puede enviar igual la configuración: Dirección la ve marcada como **Fuera de plazo** y decide si la aprueba.
- Si un alumno recursa la materia, un ícono de reciclado junto a su nombre indica el intento. Tocalo o pasale el mouse por encima para verlo.
- La columna **Condición** muestra el estado: Cursando, Cursada regular, Libre por inasistencias, Aprobado, Desaprobado o **Promocionada · falta aprobar**.
- **Promocionada, falta: X**: la promoción queda pendiente mientras falte aprobar una correlativa. La grilla indica cuál falta. Se aprueba sola cuando el alumno aprueba esa correlativa.
- Pendiente de #1775: la promoción pendiente vence a los 5 años por defecto (configurable). Esta frase no vale hasta que se mergee ese PR.

## Qué pasa después

- Una configuración aprobada habilita la carga de notas. Una rechazada vuelve al docente.
- Las notas publicadas alimentan la condición del alumno y el cierre de la comisión.

## Errores comunes

- Aviso de plazo vencido al configurar: se puede enviar igual, queda marcada como fuera de plazo.
- «Una de las fechas cae en domingo» o «Los llamados a final tienen que ser posteriores al último parcial»: corregí las fechas marcadas.
- Cambiar de pestaña con notas sin guardar.
- Una comisión sin esquema: no hay parciales ni final para calificar. Pedile a Dirección que lo asigne.
