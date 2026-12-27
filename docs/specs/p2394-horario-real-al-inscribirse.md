# Pedido 2394 — Horario real al inscribirse a una comisión

> Spec corta, funcional y técnica, sin código. Issue [#2394](https://github.com/Gabriel030/agustina-bermejo-app/issues/2394), tarjeta 2 del tablero; DC-74 (18-dic-2026) lo pasó al próximo lote de gestión. Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`). Cambia contrato de forma **aditiva** (campo nuevo en dos respuestas): no es contract-break.

## 1. Qué se pide

Que el alumno, al elegir comisión para inscribirse a una materia, vea los **días y horarios reales** de cada comisión y que la advertencia de superposición con lo que ya cursa se calcule sobre esos horarios, no sobre un ejemplo inventado.

## 2. Relevamiento (verificado)

| Qué | Hoy | Evidencia |
|---|---|---|
| Pantalla de inscripción a materias | Usa un horario **de ejemplo** generado por el id de la comisión y compara superposición sobre ese ejemplo | `frontend/src/features/enrollment/lib/horarioMock.js` (`horarioMockDeComision`, `seSuperponen`) y su uso en `components/InscripcionMaterias.jsx` |
| Horario estructurado | **Existe** en el backend: `SectionScheduleSlot` (día, hora de inicio, hora de fin, aula) para comisiones de materia y de curso | `academicstructure/entity/SectionScheduleSlot.java`; `SectionSlotView` en el contrato |
| Dónde se expone | `slots` está en `CycleSectionResponse`, `TeachingSectionResponse`, `ChangeSectionCandidateResponse` y otros del personal | `contracts/openapi.json` |
| Lo que lee el alumno | `GET /subjects/{id}/sections?status=ACTIVE` (`SubjectSectionResponse`) y `GET /me/section-enrollments` (`SectionEnrollmentResponse`) traen solo `schedule`, texto libre | `contracts/openapi.json`; hooks `useSeccionesDeMateria` y `useMisInscripciones` |
| Control en el servidor | `StudentScheduleOverlapGuard` rechaza la inscripción que se superpone (`SectionScheduleOverlapException`, mensaje `SECTION_SCHEDULE_OVERLAP` en `domainErrorMessages.js:188`) | `enrollment/service/StudentScheduleOverlapGuard.java` |

Conclusión: el dato estructurado ya está cargado y validado en el servidor; falta **exponerlo** al alumno y **usarlo** en la pantalla. El mock del front dice textualmente que se reemplaza cuando exista el campo real.

## 3. Diseño (PROPUESTA)

- Backend: sumar `slots: List<SectionSlotView>` a `SubjectSectionResponse` y a `SectionEnrollmentResponse` (lista vacía si la comisión no tiene horarios cargados). Se reutiliza `SectionSlotView` y el lector que ya arma `slots` para el personal; no se crea un tipo nuevo. Sin migración. Contrato: `contracts/openapi.json`, mocks y `domainErrorMessages.js` en el mismo PR (el error `SECTION_SCHEDULE_OVERLAP` ya tiene mensaje).
- Frontend: reemplazar `horarioMock.js` por una función pura que arma el rótulo («Lunes 18:00–20:00», varios tramos separados) y calcula superposición entre listas de tramos; la inscripción de cursos usa el mismo componente. Se borra el mock.
- La superposición del front es una **ayuda visual**; la decisión sigue siendo del servidor (CA-4).
- Dos comisiones que comparten día y se tocan en el borde (una termina 20:00 y la otra empieza 20:00) **no** se superponen.

## 4. Rebanadas

| Rebanada | Entrega | Tamaño | Migración |
|---|---|---|---|
| S1 | `slots` en las dos respuestas, contrato, mocks y test de integración con comisión con y sin horarios | ≤60k | 0 |
| S2 | La pantalla usa `slots`, función pura de rótulo y superposición con tests de borde, se borra `horarioMock.js`, y el rótulo aparece también en «Mis comisiones» del alumno | ≤70k | 0 |

S2 depende de S1. No hay pantalla nueva: es una pantalla existente que deja de usar datos de ejemplo, así que no pide mockup nuevo; sí pasa por `revision-pantalla` (claro y oscuro, 1280 y 390).

## 5. Criterios de aceptación

- **CA-1** Dada una comisión con dos tramos (martes 18:00–20:00 y jueves 18:00–20:00), cuando el alumno ve las comisiones de la materia, entonces cada tarjeta muestra los dos tramos reales.
- **CA-2** Dada una comisión sin horarios cargados, entonces la tarjeta dice «Horario a confirmar» y no se marca superposición.
- **CA-3** Dado un alumno cursando una comisión los martes 18:00–20:00, cuando mira otra con martes 19:00–21:00, entonces esa comisión aparece deshabilitada con el nombre de la materia con la que choca; con martes 20:00–22:00 queda habilitada.
- **CA-4** Dado que el front dejó pasar una inscripción que el servidor considera superpuesta (datos cambiados entre pantalla y confirmación), cuando confirma, entonces el servidor responde `SECTION_SCHEDULE_OVERLAP` y el alumno ve el mensaje en castellano.
- **CA-5** Dado el repositorio, cuando se busca `horarioMock`, entonces no hay resultados en `frontend/src` (`git grep -n horarioMock -- frontend/src` vacío).
- **CA-6** Dado el contrato, cuando se corre `scripts/contract-diff.sh`, entonces solo aparecen los dos campos nuevos y no hay cambios incompatibles.

## 6. Verificación

Backend: `backend/dev-test` con la clase de integración nueva y la de contrato. Frontend: `npx vitest run src/features/enrollment` y lint/build.

## 7. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| 1 | (a) Una comisión sin horario admite inscripción con «Horario a confirmar» | Gabriel |
| 2 | (a) La superposición bloquea, como hoy en el servidor | Recomendada |
| 3 | (a) Las comisiones de cursos entran en el mismo cambio | Recomendada |

