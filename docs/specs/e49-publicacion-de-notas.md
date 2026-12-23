# E49 — Circuito de publicación de notas con autorización y bandeja

Estado: **spec para revisión del dueño** (no hay código nuevo). Issue [#1962](https://github.com/Gabriel030/agustina-bermejo-app/issues/1962). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). **Hallazgo principal: la épica está entregada en lo esencial** (A, B y C del issue); esta spec cubre solo el remanente: finales en el circuito (D), cierre con notas sin publicar (P5), corrección posterior (P6) y los desvíos menores contra el mockup.

## 1. Estado real (verificado)

- **Entregado en `develop`:** `61469d088` (modelo y caracterización del circuito directo; migración **V549**, circuito por materia con default `DIRECT`, tablas de envíos con historial), #2070 y #2086 (enviar a autorización, autorizar y devolver con motivo, permiso `evaluation.authorize_grade_publication`), #2087 (bandeja «Notas por publicar»), #2121 (estado expuesto y pantallas: campo de circuito en el asistente de materias con confirmación Hoy/Nuevo, envío y reenvío en la planilla docente, bandeja con filtros, publicar en lote y devolver con motivo, tarjeta en Inicio, destino de la notificación). Mockup aprobado por Gabriel.
- **Decisiones aplicadas** (comentario de entrega): P2(a), P3(a), P4(b) (los pendientes siguen su circuito al cambiar). **No implementadas:** P5 (cierre con notas sin publicar), P6 (corrección posterior) y P7(a).
- **Pendiente según el propio comentario de entrega:** historial global, campo del circuito en el formulario de **materia de curso** (el endpoint existe), exámenes **finales** dentro del circuito, y cuatro desvíos menores vs mockup (pastilla «N pendientes» en el título de la bandeja, copy de 403 y de error de carga, autor y fecha de la devolución —requiere backend—, error de envío dentro del diálogo).
- Las notas de examen final siguen **sin publicación** (`GradeItemFinder`: se ven al cargarse).
- Último Flyway en `origin/develop`: V673.

## 2. Solapamientos

- **E47 (mesas y acta):** los finales en el circuito (D) y la nota de acta (E47-C) tocan la misma carga; D **depende de E47-C** (acta con escrita y oral). Sin E47-C, D solo podría aplicar el circuito a la nota final ya calculada. Ver Q1.
- **E54 (reglas de aprobación y asistencia):** el cierre y la regularidad son de E54; P5 («no cerrar con notas sin publicar») modifica el cierre y por eso se resuelve junto con E54, con un único dueño de la política de cierre (`ClosureConditionPolicy`).
- **E45 (evaluación en la materia):** el campo del circuito convive con el paso 3 de evaluación del asistente; el formulario de materia de curso debe usar el mismo componente (`GradePublicationCircuitField`), no uno nuevo.
- **E37 (aula):** las notas que vengan del aula entran como propuesta y **no** pasan por este circuito hasta que un docente las acepta; coordinar con E37-S5 (Q3 de esa spec).
- **E42 (libro de temas):** sin solapamiento.
- **E64:** un pase de plan que conserva notas no re-dispara el circuito (las notas conservadas ya están publicadas).
- **E50 (#1964, planillas de notas):** toca las mismas planillas; no en paralelo con S2.

## 3. Rebanadas (remanente)

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 | Desvíos menores del mockup + autor y fecha de la devolución (backend) + campo del circuito en materia de curso | ≤60k | 0–1 | Sin pantalla nueva |
| S2 (P6) | Corrección de una nota ya publicada en materia con autorización: vuelve a la bandeja con el valor anterior visible | ≤90k | 1 | **Mockup chico** (estado «corrección pendiente» en la bandeja y en la planilla) |
| S3 (P5) | Cierre de cursada avisa o bloquea con notas pendientes de publicar (política en `ClosureConditionPolicy`, coordinada con E54) | ≤60k | 0 | Aviso en el cierre: **mockup chico** |
| S4 (D) | Finales dentro del circuito (CA-16, CA-17 del issue) | ≤100k | 1 | Planilla de final; espera a E47-C |
| S5 (historial) | Pestaña de historial global de envíos y publicaciones | ≤60k | 0 | **Mockup** |

S1 primero (cierra lo prometido). S3 y S4 esperan a E54 y E47 respectivamente. Total: 2 migraciones estimadas.

## 4. Criterios de aceptación (Given-When-Then)

CA-1 a CA-15 del issue están cubiertos por #2070/#2086/#2087/#2121 (S1 los re-verifica con una corrida de la suite de caracterización; CA-15 se resuelve en S2 y CA-7 en S3). CA-16 y CA-17 (finales) pasan a S4. Se agregan:

- **CA-18** Dada una devolución con motivo, cuando el docente abre la planilla, entonces ve quién devolvió, cuándo y el motivo (hoy falta el autor y la fecha).
- **CA-19** Dada una materia de curso con autorización, cuando el docente envía, entonces el circuito se comporta igual que en materia de carrera (mismo endpoint y mismos estados).
- **CA-20** Dada una nota ya publicada y corregida en una materia con autorización (P6 = b), cuando el docente guarda la corrección, entonces el alumno sigue viendo el valor publicado anterior hasta que el Director autoriza la corrección, y en la bandeja se ve «valor anterior → valor nuevo».
- **CA-21** Dada una corrección rechazada, cuando el Director la devuelve con motivo, entonces vuelve a borrador la corrección y la nota publicada original no cambia.
- **CA-22** Dada una cursada con una evaluación pendiente de autorización (P5 = a), cuando se intenta confirmar el cierre, entonces se rechaza con la lista de evaluaciones pendientes y un enlace a la bandeja; con P5 = (b) se confirma con advertencia.
- **CA-23** Dada una materia con autorización y un Director que carga notas propias (P7 = a), cuando las publica, entonces no pasan por la bandeja y la acción queda auditada con el actor.
- **CA-24** Dado el aviso de nota publicada, cuando una corrección se autoriza, entonces el alumno recibe una notificación de «nota corregida» distinta de la de «nota nueva», una sola.

## 5. Pantallas y mockups

El mockup de la bandeja y de la planilla ya está aprobado; S2, S3 y S5 necesitan mockups chicos (estado de corrección pendiente, aviso de cierre, historial) por `mockup-direccion-b` y `ux-advisor`, con aprobación de Gabriel. Pantallas hermanas: la bandeja de notas por autorizar ya implementada, la planilla del docente y el cierre de cursada. Claro/oscuro, 1280 y 390, PWA.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) Los finales entran al circuito con E47-C (acta) | Recomendada |
| Q2 (P5) | (a) No se cierra una cursada con notas sin publicar | Gabriel |
| Q3 (P6) | (a) Corregir una nota ya publicada no vuelve a la bandeja, como hoy (`PublishedGradeCorrector`) | Gabriel |
| Q4 (P7) | (a) El Director publica sus cargas sin pasar por la bandeja | Gabriel |
| Q5 | (a) Alcanza el historial por nota | Recomendada |
| Q6 | (a) La épica se da por cerrada con S1–S3 y D pasa a E47 | Recomendada |

## 7. Observabilidad y seguridad

Cada envío, devolución, publicación y corrección queda en auditoría con actor, fecha y motivo (ya existe); la nota publicada no cambia hasta la autorización (CA-20); métricas de bandeja (pendientes, tiempo hasta publicar) con enum local de tags; permisos sin cambios (`evaluation.authorize_grade_publication`).
