# E54 — Reglas de aprobación y asistencia configurables por materia

> Spec funcional y técnica, sin código. Épica E54 ([#1968](https://github.com/Gabriel030/agustina-bermejo-app/issues/1968)). Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`, último Flyway V689). El issue ya traía alcance, criterios y decisiones P1 a P8; esta spec los contrasta con el código de hoy, los reparte en rebanadas y deja explícito qué cambió desde el 10-dic. Toca **notas y condición de cursada**: ningún PR de implementación se mergea sin que Gabriel responda las decisiones del final.

## 1. Qué se pide y qué no

Decisión del dueño (10-dic-2026): todo es configurable. Cada instituto arma desde la app **conjuntos de reglas con nombre** que dicen cómo queda un alumno en una materia (promociona, va a final, recursa, libre, reincorpora) y cómo se calcula su nota final, los prueba con notas de ejemplo y los asigna a materias. Dos familias: reglas de **notas** y reglas de **asistencia**.

No se hace: fórmulas escritas a mano ni lenguaje propio; recalcular cierres ya confirmados; correlativas, redondeo, mesas y documentación obligatoria (E47); deuda como módulo (solo se consume el dato).

## 2. Relevamiento (verificado)

| Qué | Hoy | Consecuencia |
|---|---|---|
| Orden de decisión del cierre | Fijo en `evaluation/policy/ClosureConditionPolicy.java`: desaprobado, libre por faltas, obligado a final, promoción (condicionada si hay deuda, documentos o requisitos pendientes), va a final | La plantilla por defecto reproduce este orden; deuda y documentos quedan **por encima** de las reglas (P4) |
| Promoción y regularidad | `PromotionPolicy` y `RegularityPolicy`; promedio de parciales y TP, nota de regular y de promoción del esquema | Se convierten en reglas de la plantilla por defecto |
| Esquema de evaluación | `evaluation/entity/EvaluationScheme`: parciales (1 a 4), TP esperados, `hasFinal`, `aggregationMethod`, `minRegularGrade`, `minApprovalGrade`, `promotionMinGrade`, `recoveryQuota` | No tiene condiciones ni resultados; sigue siendo la fuente de **qué instancias existen** y de los umbrales |
| Dónde se asigna el esquema | **Cambió**: E45 (DC-54, `1ddbefdd3`, #2037) lo asigna en la materia (`Subject.evaluationSchemeId`, `CourseSubject.evaluationSchemeId`) y la comisión lo hereda (`effectiveEvaluationSchemeId()` en `SubjectSection` y `CourseSubjectSection`) | El conjunto de reglas se asigna igual: materia, con herencia a la comisión |
| Error #1963 (materia sin final con promedio entre regular y aprobación) | **Cerrado** (`631a117dd`, #1984): sin final aprueba o desaprueba por la nota de aprobación | La plantilla por defecto se fija **sobre el comportamiento ya corregido**, no el del issue; P7 deja de bloquear |
| Asistencia | Porcentaje máximo de faltas por comisión (`CourseSubjectSection.getMaxAbsenceRate()`); `SectionFreeByAbsencesFinder`; régimen por carrera `AttendanceRegime` = `PER_CLASS` o `PER_HOUR` (`ProgramAttendanceRegimeController`); `Attendance.justificationReason` y `AttendanceJustificationStatus` | La parte C se apoya en E42 (#1953, en obra): tipos de inasistencia y reincorporación todavía no existen como dato |
| Cierre | `CommissionClosure`, `CommissionClosureStudent`, `ClosureFinalCondition` | El cierre guarda la regla que decidió (sección 4, S3) |
| Conjuntos de reglas | No existen | Todo es nuevo |

## 3. Modelo (PROPUESTA)

- `grading_rule_set`: id, nombre, familia (`GRADES` o `ATTENDANCE`), estado (`DRAFT`, `ACTIVE`, `RETIRED`), versión, `valid_from_cycle_id`, auditoría. Un conjunto asignado no se borra: se copia o se da de baja para nuevas asignaciones.
- `grading_rule`: conjunto, posición, nombre, resultado (para notas: `PROMOTES`, `GOES_TO_FINAL`, `FAILED`, `IN_PROGRESS`; para asistencia: `REGULAR`, `REGULAR_NO_PROMOTION`, `REINCORPORATES`, `RETAKES`, `FREE`), fórmula de nota final (`AVERAGE_OF`, instancias elegidas) y marca «en cualquier otro caso» (obligatoria, la última).
- `grading_rule_condition`: regla, orden, conector (`AND` / `OR`), instancia (parcial N, TP, promedio de parciales, promedio total, porcentaje de inasistencia total, justificada, injustificada, certificado vigente), comparador (`>=`, `>`, `<=`, `<`, `=`) y umbral como `Grade` o `Percentage`. Sin texto libre: todo sale de listas.
- Asignación: `Subject.gradingRuleSetId` y `CourseSubject.gradingRuleSetId` (una por familia), con excepción por comisión (P1 recomendada).
- Evaluación: servicio puro `RuleSetEvaluator` (sin Spring): recibe notas, asistencia y el conjunto; devuelve condición, nota final y **qué regla se aplicó**. La plantilla por defecto es un conjunto sembrado que corre por el mismo camino, y un test de caracterización compara su salida con `ClosureConditionPolicy`, `PromotionPolicy` y `RegularityPolicy` sobre los casos 8-9-TP5, 6-9-TP5, 2-9-TP5, 8-9-TP3, falta un parcial y con deuda antes de borrar las políticas viejas.
- Cierre: `CommissionClosureStudent` suma `grading_rule_set_version` y `grading_rule_id`; el cierre confirmado no se recalcula.
- Dinero y notas: `Grade` y `Percentage`, sin redondeos propios. Mientras E47-D no defina el redondeo se usa el de `shared/domain/Grade` (decisión Q1 de E47, abajo).

## 4. Rebanadas

Se recomienda hacerlas en serie; S1 no tiene migración y se puede lanzar ya.

| Rebanada | Entrega | Tamaño | Migración | Pantalla |
|---|---|---|---|---|
| S1 (A) | `RuleSetEvaluator`, plantilla por defecto en código, test de caracterización y `POST /grading-rule-sets/simulations` (no guarda nada) | ≤90k | 0 | Simulador de solo lectura: **mockup** |
| S2 (B1) | Persistencia, alta, copia, orden, baja y validaciones (CA-6, CA-9, CA-12), versionado por ciclo, auditoría | ≤100k | 1 a 2 | Listado y editor: **mockup** |
| S3 (B2) | Asignación a materia y comisión, el cierre usa el conjunto y guarda regla y versión, política de cambio con cursada en curso (P3) | ≤100k | 1 | Asignación en la materia: **mockup** |
| S4 (C) | Reglas de asistencia con tipos de inasistencia y certificados; migra el máximo de faltas a la plantilla de asistencia | ≤100k | 1 | Mismo editor |
| S5 (D) | Resumen en texto para Docente (su comisión) y Alumno (su materia) y motivo del resultado al cerrar | ≤70k | 0 | Resumen en comisión y materia: **mockup** |

Todas cambian contrato (`contracts/openapi.json`, mocks, `domainErrorMessages.js`). Los permisos nuevos (`GRADING_RULES_READ` y `GRADING_RULES_MANAGE`) se alinean con E70 (roles dinámicos) en cuanto se responda P2.

## 5. Criterios de aceptación

Rigen CA-1 a CA-19 del issue #1968. Con los cambios del relevamiento:

- **CA-4** pasa a decir: dada una materia sin final con promedio entre regular y aprobación, la plantilla por defecto da exactamente lo que da hoy (`631a117dd`) y el simulador lo muestra con la regla aplicada. La parte «nunca vacío» se conserva: un conjunto sin «en cualquier otro caso» se rechaza (CA-6).
- **CA-20** Dado un alumno con deuda vencida cuyo conjunto lo dejaría en `PROMOTES`, cuando se cierra, entonces queda `PROMOTION_CONDITIONAL` como hoy; las reglas no pueden quitar ese chequeo (P4).
- **CA-21** Dado un conjunto de asistencia con tipos de inasistencia aún inexistentes (E42 sin mergear), cuando se intenta publicar, entonces se rechaza con mensaje en castellano; el de notas no depende de eso.
- **CA-22** Dado el simulador, cuando se ejecuta dos veces con las mismas entradas, entonces devuelve lo mismo y no escribe en base (test que cuenta filas antes y después).

## 6. Pantallas

Mockup obligatorio (Artifact con `mockup-direccion-b`, revisado por `ux-advisor`, aprobado por Gabriel): listado de conjuntos, editor de reglas, simulador, asignación a materias, resumen en comisión y en materia del alumno. Pantallas hermanas a copiar: el esquema de evaluación del Director, el asistente de materias y el régimen de asistencia por carrera. Las reglas se arman con frases y listas desplegables (P6), que sirven en el celular.

## 7. Observabilidad y seguridad

Cada alta, edición, asignación y baja se audita con quién, cuándo y antes/después. Métrica «cierres por regla aplicada» con enum local de tags. El simulador no escribe y tiene límite de tamaño de entrada. El Docente y el Alumno reciben solo el texto de las reglas de su comisión o materia, nunca el conjunto completo ni el de otras.

## 8. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| P1 | (b) El conjunto se asigna en la materia, con cambio por comisión | Recomendada |
| P2 | (b) Arman y editan las reglas el Director y el Subdirector | Gabriel |
| P3 | (a) Un cambio de regla rige desde el próximo ciclo | Gabriel |
| P4 | (a) Deuda y documentación impiden promocionar, fijo: el instituto no puede quitarlas | Gabriel |
| P5 | (a) Las correlativas siguen en E47 | Recomendada |
| P6 | (a) Las reglas se arman con frases y listas | Recomendada |
| P7 | Resuelta por #1984: se mantiene lo ya corregido como plantilla | Sin acción |
| P8 | (a) Primero las notas (S1 a S3) | Recomendada |
| P9 | (a) E47-D (redondeo) va primero y E54 se apoya en él | Recomendada |
| P10 | (b) Los certificados no entran como condición de asistencia en la primera versión | Recomendada |

