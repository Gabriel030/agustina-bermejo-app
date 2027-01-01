# Índice de la documentación

> Verificado: 2026-10-31, commit `cd1ede80`.

Una línea por documento. Estados: **vigente** (verificado contra el código), **generado** (lo escribe un test; no se edita a mano), **obsoleto** (se conserva hasta que se decida borrarlo). Un test (`DocsIndexTest`) falla si un `.md` de `docs/` no figura acá o si un enlace relativo interno apunta a algo inexistente.

Punto de entrada: [README.md](../README.md) (qué es, cómo levantarlo) y [CLAUDE.md](../CLAUDE.md) (reglas de código y proceso).

## Convenciones para desarrollar (`docs/context/`)

| Documento | Para qué | Estado |
|---|---|---|
| [backend.md](context/backend.md) | Convenciones de backend: entidades, casos de uso, servicios, controllers, migraciones | vigente |
| [data-retention.md](context/data-retention.md) | Retención de datos operativos: jobs, plazos `app.retention.*` y qué se conserva | vigente |
| [frontend.md](context/frontend.md) | Convenciones de frontend, flujo de diseño con `ux-advisor`, rutas por rol | vigente |
| [design-system.md](context/design-system.md) | Sistema de diseño: cómo registrar un diseño nuevo cambiando solo los tokens | vigente |
| [components.md](context/components.md) | Qué componente usar y cómo listarlos en una spec | vigente |
| [ui-criterios.md](context/ui-criterios.md) | Criterios acordados para revisar y alinear pantallas (P1..P21): tablas, filtros, barra superior, móvil/PWA | vigente |
| [orientacion-e62-inventario.md](context/orientacion-e62-inventario.md) | E62: inventario de funciones por rol, menú por tareas y orden real de la configuración inicial | vigente |
| [modules.md](context/modules.md) | Límites entre módulos con Spring Modulith, línea base de violaciones | vigente |
| [overload-protection.md](context/overload-protection.md) | Rate limit, IP real detrás de proxy, timeouts, pool, circuit breakers, bulkhead, límites de entrada y dead letter de la cola de eventos | vigente |
| [testing.md](context/testing.md) | Mapa de herramientas de test y criterio de qué test escribir | vigente |
| [debugging.md](context/debugging.md) | Correr todo local y resolver arranques fallidos | vigente |
| [ci-costos.md](context/ci-costos.md) | Minutos facturables del CI por job, fórmula mensual y tope de gasto | vigente |
| [release-notes.md](context/release-notes.md) | Novedades de versión: regla un archivo por PR, formato, check `sin-novedad` y compilación en el corte del release | vigente |
| [runner-propio.md](context/runner-propio.md) | Runner propio de Actions con la variable `CI_RUNNER`: requisitos, instalación y seguridad | vigente |
| [workflow.md](context/workflow.md) | Git, CI local, commits, PRs, migraciones y backport | vigente |
| [test-users.md](context/test-users.md) | Usuarios de prueba y con cuál probar cada flujo | vigente |
| [specs.md](context/specs.md) | Dónde viven las specs y el roadmap (Obsidian) | vigente |
| [cell.md](context/cell.md) | Célula de agentes: roles, arranque de sesiones, flujo de un ticket, local vs nube | vigente |
| [criterio-agentes.md](context/criterio-agentes.md) | Trabajo autónomo de agentes y sesiones en la nube: qué se decide solo, cuándo y cómo se pregunta | vigente |
| [epic-closure-2026-12-19.md](context/epic-closure-2026-12-19.md) | Cierre de épicas viejas (E2, E3, E5, E17, E19, E21 a E24, E26, E27, E52): evidencia, faltantes por tipo y paquetes lanzables | vigente |
| [cell/decisions.md](cell/decisions.md) | Registro de decisiones de la célula: pendientes para Gabriel y resueltas (lo lee el hook de inicio de sesión) | vigente |
| [plans/2526.md](cell/plans/2526.md) | E62 Orientación: menú por tareas y Primeros pasos, subtareas y contratos | vigente |
| [plans/TEMPLATE.md](cell/plans/TEMPLATE.md) | Plantilla de plan de la célula (`docs/cell/plans/<ticket>.md`) | vigente |
| [handoffs/1643-P7.md](cell/handoffs/1643-P7.md) | Handoff de E34-B P7: hallazgos pendientes de la revisión independiente | vigente |
| [plans/920.md](cell/plans/920.md) | Cierre de la Fase 1 de comunicación masiva: residual derivado | vigente |
| [plans/921.md](cell/plans/921.md) | Residual de la lista de espera: vencimiento de colas de materias y auditoría de promoción automática | vigente |
| [plans/932.md](cell/plans/932.md) | Residual de la Fase 2: variables faltantes en la vista previa, contrato y OR por clave | vigente |
| [plans/933.md](cell/plans/933.md) | Residual de la Fase 3: render por destinatario, baja y retención definitiva | vigente |
| [plans/1953.md](cell/plans/1953.md) | E42: rebanadas de frontend del libro de temas y del régimen de asistencia | vigente |
| [plans/949.md](cell/plans/949.md) | Residual del consentimiento al crear la cuenta: contrato y decisiones | vigente |
| [plans/951.md](cell/plans/951.md) | Cierre de 24-A: tabla final de los hallazgos de la auditoría del 3-nov | vigente |
| [plans/954.md](cell/plans/954.md) | Cierre de 33.4: conteo de consultas en /me y asistencia, con N>50 | vigente |
| [plans/955.md](cell/plans/955.md) | Cierre de 24-B: el dueño aprueba el cambio de email pedido por el personal | vigente |
| [plans/956.md](cell/plans/956.md) | Cierre de 24-D: límites de tamaño de subidas probados con servidor real | vigente |
| [plans/1196.md](cell/plans/1196.md) | E29-D11: invitaciones por oleadas a alumnos importados | vigente |
| [plans/1103-piloto.md](cell/plans/1103-piloto.md) | Piloto por capas de #1103: constancia de materias aprobadas (M1-b), plantilla publicada en todos los documentos (T1d) y excepción por deuda (D1c) | vigente |
| [plans/1103.md](cell/plans/1103.md) | Lo entregado de #1103: M1-b, plantilla publicada en los documentos (T1d) y excepción por deuda (D1c), con cobertura y pendientes | vigente |
| [handoffs/1103-piloto.md](cell/handoffs/1103-piloto.md) | Handoff del piloto por capas de #1103: horas de merge de P0 a P15, denegaciones del clasificador, choques y qué queda | vigente |
| [handoffs/1880-a4-3.md](cell/handoffs/1880-a4-3.md) | Handoff de E34-C A4 (#1880): pendientes de vocabulario, baseline de contrato y contraste; resueltos en el relevo del 7-dic | superado |
| [plans/e22-11-12.md](cell/plans/e22-11-12.md) | E22 22.11 y 22.12: eventos síncronos entre módulos (síncronos a propósito, probados; billing con compuerta) | vigente |
| [plans/1746.md](cell/plans/1746.md) | Plan de #1746: asignar preceptor en comisiones de curso y aviso del 409 de aprobación | vigente |
| [plans/1747.md](cell/plans/1747.md) | Plan de #1747: botón «Nuevo envío» en la lista de Comunicaciones | vigente |
| [plans/1748.md](cell/plans/1748.md) | Plan de #1748: pantalla de versiones de los planes de estudio | vigente |
| [plans/1749.md](cell/plans/1749.md) | Plan de #1749: asignar roles a personas desde «Roles y permisos» | vigente |
| [plans/1777.md](cell/plans/1777.md) | Plan de #1777: pantalla para crear un llamado de mesa de examen | vigente |
| [reports/e18-violaciones.md](cell/reports/e18-violaciones.md) | E18 M0: violaciones de Modulith medidas, ciclos, dependencias hacia arriba y procesos a cortar | vigente |
| [reports/e18-m5-billing.md](cell/reports/e18-m5-billing.md) | E18 M5: plan por etapas para bajar billing→enrollment y billing→academicstructure, con medición y primera rebanada | vigente |
| [reports/e25-b2-invariantes.md](cell/reports/e25-b2-invariantes.md) | E25 B2 S1: invariantes que solo protege el código, candidatas a único parcial o CHECK, con queries de verificación | vigente |
| [progress/1643-P3.md](cell/progress/1643-P3.md) | Estado de E34-B P3: fin de término con 14 días de gracia | vigente |
| [handoffs/2026-11-28/estado-y-plan.md](cell/handoffs/2026-11-28/estado-y-plan.md) | Estado y plan del proyecto al 28-nov-2026 para retomar con otra sesión: cómo se trabaja, épicas, decisiones tomadas, trabajo en vuelo, release 32 y prioridades | vigente |
| [handoffs/2026-11-28/release-32-dossier.md](cell/handoffs/2026-11-28/release-32-dossier.md) | Dossier recalculado del release 32: migraciones V466 a V510, contrato, variables y riesgos | vigente |
| [handoffs/2026-11-28/modularizacion-plan.md](cell/handoffs/2026-11-28/modularizacion-plan.md) | Plan por rebanadas de la modularización restante (ciclos entre matrícula, asistencia, evaluación y facturación) | vigente |
| [handoffs/2026-11-28/restyling-auditoria-etiquetas.md](cell/handoffs/2026-11-28/restyling-auditoria-etiquetas.md) | Inventario de etiquetas y colores de la app para el re-styling | vigente |
| [handoffs/2026-11-28/restyling-auditoria-reglas-movimiento.md](cell/handoffs/2026-11-28/restyling-auditoria-reglas-movimiento.md) | Auditoría de reglas de diseño y movimiento por pantalla para el re-styling (E36-A): tokens, componentes base y decisiones pendientes | vigente |
| [handoffs/2026-12-02/restyling-auditoria-movimiento.md](cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md) | Auditoría de movimiento del re-styling (E36-A, actualización): inventario, reducción de movimiento y escala propuesta | vigente |
| [handoffs/2026-11-28/manual-auditoria.md](cell/handoffs/2026-11-28/manual-auditoria.md) | Auditoría del manual de usuario existente contra la app actual | vigente |
| [handoffs/1643-P3.md](cell/handoffs/1643-P3.md) | Handoff de E34-B P3 parte 2: cierre automático de matrículas por notas | vigente |
| `cell/progress/` | Estado de cada subtarea de la célula; se genera por rama y no se lista uno por uno | vigente |
| [progress/921-1.md](cell/progress/921-1.md) | Estado de la subtarea 921#1 (listas de espera, consulta del personal) | vigente |
| [progress/e2-2-4a.md](cell/progress/e2-2-4a.md) | Estado de E2 2.4a (mapa curricular del alumno: correlativas completas e inscripción vigente) | vigente |
| [progress/22-9d2.md](cell/progress/22-9d2.md) | Estado de T22.9d-2 (attendance: cargar asistencia y cancelar clase al compositor) | vigente |
| [progress/22-9d1.md](cell/progress/22-9d1.md) | Estado de la subtarea T22.9d-1 (attendance: pedidos de cambio y justificaciones al compositor) | vigente |

## Specs (`docs/specs/`)

| Documento | Para qué | Estado |
|---|---|---|
| [e49-publicacion-de-notas.md](specs/e49-publicacion-de-notas.md) | E49: publicación de notas (spec, remanente tras la entrega) | borrador |
| [e39-listados-reportes.md](specs/e39-listados-reportes.md) | E39: listados, exportación y reportes demográficos (spec, remanente: falta el front) | borrador |
| [e64-cohortes-resoluciones.md](specs/e64-cohortes-resoluciones.md) | E64: resoluciones, cohortes con egreso esperado, mapeo de materias entre planes y pase automático de alumnos (spec, sin código) | borrador |
| [e51-matriz-y-reportes-academicos.md](specs/e51-matriz-y-reportes-academicos.md) | E51: reportes académicos restantes tras la matriz de estados (spec, remanente) | borrador |
| [e45-esquema-de-evaluacion.md](specs/e45-esquema-de-evaluacion.md) | E45: esquema de evaluación, ya en la materia por DC-54 (spec, remanente) | borrador |
| [e67-feedback.md](specs/e67-feedback.md) | E67: feedback desde cualquier pantalla, solo para el dueño de la plataforma: captura, entrega a la central, bandeja y mockups (spec, sin código) | borrador |
| [e54-reglas-configurables-de-aprobacion.md](specs/e54-reglas-configurables-de-aprobacion.md) | E54: reglas de aprobación y asistencia configurables por materia: conjuntos de reglas, simulador, asignación, cierre con regla aplicada y explicación al docente y al alumno (spec, sin código) | borrador |
| [e41-comunicacion.md](specs/e41-comunicacion.md) | E41: comunicación: avisos, seguimiento de correo y chat (spec, remanente) | borrador |
| [e68-backoffice-plataforma.md](specs/e68-backoffice-plataforma.md) | E68: backoffice de plataforma, salud y métricas por ambiente e instituto, mantenimiento por instituto y contrato de mensajería para E67 (spec, sin código) | borrador |
| [e53-datos-de-facturacion-de-un-tercero.md](specs/e53-datos-de-facturacion-de-un-tercero.md) | E53: datos de facturación de un tercero (CUIT y condición de IVA): perfil del alumno, corrección del personal con historial y copia por cobro (spec, sin código) | borrador |
| [e46-tope-de-deuda-mesas.md](specs/e46-tope-de-deuda-mesas.md) | E46: tope de deuda para mesas de examen (spec, remanente) | borrador |
| [e57-campanias.md](specs/e57-campanias.md) | E57: Campañas del CRM, definición del catálogo de facturación con vigencia y carrera, difusión y conversión (spec, sin código) | borrador |
| [p3162-inicio-de-cursada-por-curso.md](specs/p3162-inicio-de-cursada-por-curso.md) | E7: cursos con inicio propio, comisiones y facturación separadas del ciclo lectivo (spec, fase 1 en curso) | borrador |
| [p2394-horario-real-al-inscribirse.md](specs/p2394-horario-real-al-inscribirse.md) | Pedido #2394: horario real de la comisión al inscribirse, en lugar del ejemplo del front (spec corta, sin código) | borrador |
| [e43-titulos-intermedios.md](specs/e43-titulos-intermedios.md) | E43: títulos intermedios y analítico (spec, remanente: falta el frontend) | borrador |
| [e65-passkeys.md](specs/e65-passkeys.md) | E65: ingreso con huella (passkeys / WebAuthn): requisito de HTTPS, librería, registro, ingreso, convivencia con el doble factor, esquema V620–V624, endpoints, tests y rebanadas | vigente |
| [p2272-calendario-del-docente.md](specs/p2272-calendario-del-docente.md) | Pedido #2272: calendario del Docente en `/me/calendar` con clases, mesas y plazos (spec corta, sin código) | borrador |
| [e47-reglas-de-materias-y-mesas.md](specs/e47-reglas-de-materias-y-mesas.md) | E47: reglas configurables de materias y mesas (spec, sin código) | borrador |
| [e38-legajo-digital.md](specs/e38-legajo-digital.md) | E38: legajo digital del alumno: documentación, estados y vencimientos (spec, sin código) | borrador |
| [p2391-datos-bancarios-y-qr.md](specs/p2391-datos-bancarios-y-qr.md) | Pedido #2391: datos bancarios y QR para pagos; el backend y la vista del alumno ya existen, faltan pantalla de carga, validación e historial (spec corta, sin código) | borrador |
| [e44-reglas-comerciales-de-cobro.md](specs/e44-reglas-comerciales-de-cobro.md) | E44: reglas comerciales de cobro (spec, el simulador ya existe) | borrador |
| [e70-roles-dinamicos.md](specs/e70-roles-dinamicos.md) | E70: roles dinámicos: roles, rasgos y permisos en base de datos (dinero incluido), reemplazo de los usos de nombres de rol en backend y front, migración de los roles fijos a filas, varios roles por persona y plan de rebanadas mergeables (spec, sin código, sin mockup) | borrador |
| [e70b-permisos-por-persona.md](specs/e70b-permisos-por-persona.md) | E70-B: estado, enmienda de permisos por persona y lo que falta de E70 | aprobada |
| [p2392-reportes-financieros-exportables.md](specs/p2392-reportes-financieros-exportables.md) | Pedido #2392: reportes financieros exportables (paneles del tablero, proyección, libro de cobranzas y facturación emitida) sobre el exportador común (spec corta, sin código) | borrador |
| [e48-centro-de-configuracion.md](specs/e48-centro-de-configuracion.md) | E48: centro de configuración del instituto por áreas (spec) | borrador |
| [e78-web-publica-plan.md](specs/e78-web-publica-plan.md) | E78: sitio público, plan de implementación (spec, sin código) | borrador |
| [e78-web-publica-fase-1-catalogo-publico.md](specs/e78-web-publica-fase-1-catalogo-publico.md) | E78: sitio público, fase 1, imagen de la oferta y sitio de solo lectura (spec, sin código) | borrador |
| [e78-web-publica-fase-2-editor.md](specs/e78-web-publica-fase-2-editor.md) | E78: sitio público, fase 2, editor de contenido (spec, sin código) | borrador |
| [e78-web-publica-fase-3-preinscripcion.md](specs/e78-web-publica-fase-3-preinscripcion.md) | E78: sitio público, fase 3, preinscripción y acceso (spec, sin código) | borrador |
| [e78-web-publica-fase-4-checkout.md](specs/e78-web-publica-fase-4-checkout.md) | E78: sitio público, fase 4, checkout con Mercado Pago (spec, sin código) | borrador |
| [e78-web-publica-fase-5-migracion.md](specs/e78-web-publica-fase-5-migracion.md) | E78: sitio público, fase 5, migración desde WordPress y corte (spec, sin código) | borrador |
| [e78-web-publica-fase-6-checkout-plataforma.md](specs/e78-web-publica-fase-6-checkout-plataforma.md) | E78: sitio público, fase 6, checkout dentro de la plataforma (spec, sin código) | borrador |
| [e79-web-datos-plan.md](specs/e79-web-datos-plan.md) | E79: datos para la web propia, plan de implementación (spec, sin código) | borrador |
| [e79-web-datos-fase-1-credencial-y-catalogo.md](specs/e79-web-datos-fase-1-credencial-y-catalogo.md) | E79: web propia, fase 1, clave de servicio y catálogo de solo lectura (spec, sin código) | borrador |
| [e79-web-datos-fase-2-contenido-de-ficha.md](specs/e79-web-datos-fase-2-contenido-de-ficha.md) | E79: web propia, fase 2, contenido de la ficha web (spec, sin código) | borrador |
| [e29-avisos-borrador-duplicar-plantillas.md](specs/e29-avisos-borrador-duplicar-plantillas.md) | E29: avisos: borrador, duplicar, plantillas, enviar ahora y cancelar el envío sin borrar, en cinco rebanadas (spec, sin código) | borrador |
| [e79-web-datos-fase-3-web-con-copia.md](specs/e79-web-datos-fase-3-web-con-copia.md) | E79: web propia, fase 3, la web consume el catálogo y guarda copia (spec, sin código) | borrador |
| [e79-web-datos-fase-4-consultas.md](specs/e79-web-datos-fase-4-consultas.md) | E79: web propia, fase 4, consultas y «Avisame» (spec, sin código) | borrador |
| [e79-web-datos-fase-5-paginas-y-menu.md](specs/e79-web-datos-fase-5-paginas-y-menu.md) | E79: web propia, fase 5, páginas, menú y novedades (spec, sin código) | borrador |

## Release (`docs/release/`)

| Documento | Para qué | Estado |
|---|---|---|
| [release/migration-smoke.md](release/migration-smoke.md) | Pasos para probar la cadena de migraciones de master (V110) a develop sobre Postgres en Docker | vigente |
| [release/institution-sms-credential.md](release/institution-sms-credential.md) | Qué hacer si `institution.sms_password` tenía una credencial cargada antes de V214 | vigente |
| [release/permission-modes-runbook.md](release/permission-modes-runbook.md) | La grilla de permisos como única fuente: fin de los modos LEGACY/SHADOW/ENFORCE, migraciones irreversibles V528 y V536 y notas por módulo | vigente |
| [deploy/README.md](deploy/README.md) | Runbook de despliegue de producción: primer despliegue, actualización con migraciones, rollback, secretos y logs | vigente |
| [deploy/dossier-instalacion-pc-servidor.md](deploy/dossier-instalacion-pc-servidor.md) | Checklist de instalación en la PC servidor (producción real, red local o dominio, correo, instalación sin tag, primer Director, copia y restauración de prueba, rollback), con cada comando marcado verificado o no verificado | vigente |
| [deploy/local-con-dominio-y-seed.md](deploy/local-con-dominio-y-seed.md) | Runbook para levantar local con dominio (`escuela.localhost`) y datos demo sembrados: variables, Flyway V1 a V484, seed, qué se ejecutó y qué no, y qué depende de Gabriel | vigente |
| [deploy/analisis-entorno-dev.md](deploy/analisis-entorno-dev.md) | Análisis de un entorno DEV/staging en el mismo servidor (E63): qué se prueba hoy, recursos y aislamiento, comparación de cuatro opciones, recomendación y plan; pendiente de decisión del dueño | vigente |
| [deploy/mapa-infraestructura.md](deploy/mapa-infraestructura.md) | Mapa del servidor del instituto (E63): internet, puente, PROD, DEV y el panel futuro; quién entra por dónde, qué hay medido y qué no se verificó | vigente |
| [importacion/datos-alumno-csv.md](importacion/datos-alumno-csv.md) | Datos de alumno para importar por CSV (E63-A): columnas, validaciones, login, alumnos sin mail, límites, hoja para la secretaría, brecha con E61 y plan de carga | vigente |
| [security/plan-produccion.md](security/plan-produccion.md) | Seguridad de producción (Épica 29, bloque G): diagnóstico de sesión, CSP, auditoría y matriz de autorización; planes de cookie HttpOnly, CSP con nonce y audit log | vigente |
| [security/csp-estilos-inventario.md](security/csp-estilos-inventario.md) | Inventario de estilos inline para una CSP estricta (#919): política actual del Caddyfile, orígenes de `style` con conteos reproducibles, qué librerías inyectan `<style>` y propuesta de etapas | vigente |
| [security/audit-2026-11-03-status.md](security/audit-2026-11-03-status.md) | Estado de los hallazgos de la auditoría del 3-nov-2026: 12 cerrados y 4 abiertos (parciales) | vigente |
| [security/audit-24-4-batch-3b-authz.md](security/audit-24-4-batch-3b-authz.md) | Auditoría 24.4 lote 3b: ownership de los `{id}` de `/me`, hallazgo H-3b-1 (rutas de alumno sobre personal con ficha de alumno) y corte hacia 3c | vigente |
| [security/audit-24-4-batch-3c-authz.md](security/audit-24-4-batch-3c-authz.md) | Auditoría 24.4 lote 3c: rutas de personal de `billing`, `graduation`, `notification` e `identity`; verificado sin cambio y un IT de ownership nuevo | vigente |
| [security/audit-24-4b-me-coverage.md](security/audit-24-4b-me-coverage.md) | Auditoría 24.4b (#1697 S1): inventario de las 66 rutas `/me/**` sin id con su test de aislamiento real (17 con aislamiento, 36 solo funcional, 13 sin test) y los «6 endpoints» con tres lecturas posibles | vigente |
| [cell/handoffs/1108-w18.md](cell/handoffs/1108-w18.md) | Handoff de W18 (#1108, 24.4 lote 3c): qué se verificó del lote 3b, qué faltaba y qué buscar | histórico |
| [cell/handoffs/1638-S9b.md](cell/handoffs/1638-S9b.md) | Handoff de E34-A S9b (#1638): motor de simulación de cinco años, causa del 409 de billing en la segunda corrida y expectativas débiles que quedan | vigente |
| [cell/handoffs/1638-S9c.md](cell/handoffs/1638-S9c.md) | Handoff de E34-A S9c (#1638): invariantes SQL y reporte de la simulación de cinco años, sabotaje por invariante y el hallazgo de egreso aceptado sin materias aprobadas | vigente |
| [cell/handoffs/1643-p1b-1.md](cell/handoffs/1643-p1b-1.md) | Handoff de E34-B P1b parte 1 (#1643): matrícula y cohorte apuntan al plan, fixtures que fallaban y qué faltaba correr | histórico |
| [cell/handoffs/1643-p1b-2.md](cell/handoffs/1643-p1b-2.md) | Handoff de E34-B P1b parte 2 (#1643): fixtures corregidos con cohorte y plan, suites corridas y quién depende de `LegacyFixturePlanFiller` | vigente |
| [security/pentest-interno.md](security/pentest-interno.md) | Plan de pentest interno (E29 G7 / 24.6a): reglas de juego, casos por flujo, criterio de aprobación, perfiles ZAP, plantilla de hallazgos y qué queda para el externo | vigente |
| [security/pentest-informe-2026-11.md](security/pentest-informe-2026-11.md) | Informe final del pentest interno (E29 G7-d): alcance, método, resultados L1 a L6, hallazgos con su remediación (#1400, #1403) y riesgos abiertos | vigente |
| [security/secrets-rotation.md](security/secrets-rotation.md) | Procedimiento de rotación de secretos de producción (JWT, base, backups, proveedores): impacto, pasos, verificación, rollback y checklist de ensayo en staging | vigente |
| [security/audit-24-4-batch-1-auth.md](security/audit-24-4-batch-1-auth.md) | Auditoría 24.4 lote 1 (identidad: H6 login, H7 JWT, H20 registro): qué se verificó sin cambio y qué se corrigió (audiencia del JWT, clave con caracteres distintos) | vigente |
| [security/audit-24-4-batch-2-inputs.md](security/audit-24-4-batch-2-inputs.md) | Auditoría 24.4 lote 2 (H8 subidas, H17 LIKE, H18 webhook de Mercado Pago): un hallazgo corregido en la búsqueda de firmantes y el resto verificado sin cambio | vigente |
| [security/audit-24-4-batch-3a-authz.md](security/audit-24-4-batch-3a-authz.md) | Auditoría 24.4 lote 3a (H14 autorización y ownership): filas `ownership` de comisión, mesa, recovery, configuración de evaluación y facturas del alumno; todo verificado sin cambio de producción | vigente |
| [legal/derechos-de-las-personas.md](legal/derechos-de-las-personas.md) | Procedimiento para pedidos de acceso, rectificación y supresión de datos personales (Épica 29, C5): inventario de datos, qué no se puede borrar, plantillas y paquetes futuros; pendiente de abogado | borrador |
| [deploy/backup-and-restore.md](deploy/backup-and-restore.md) | Backups de Postgres, runbook de restauración, prueba automática de restauración, RPO/RTO y variables | vigente |
| [deploy/monitoring.md](deploy/monitoring.md) | Alerta de caída (uptime-check), perfil Prometheus/Alertmanager/Grafana y qué hacer ante una caída | vigente |
| [deploy/glitchtip.md](deploy/glitchtip.md) | Overlay de GlitchTip autoalojado: versión y fuente de los nombres, acceso solo por loopback, primer arranque, retención, actualización, privacidad y recursos (no medidos) | vigente |
| [deploy/jobs-observability-audit.md](deploy/jobs-observability-audit.md) | Auditoría E59 fase A: inventario de los 51 `@Scheduled`, outbox, mails, backups y certificado; brecha de métricas y alertas, opciones de canal de aviso, plan por paquetes y decisiones del dueño | vigente |
| [deploy/runbook-prueba-de-alertas.md](deploy/runbook-prueba-de-alertas.md) | Runbook E59 fase D: probar cada alerta simulando la falla (cadena de aviso, servicios, métricas, certificado, DDNS) y tabla de registro | vigente |
| [deploy/passkeys.md](deploy/passkeys.md) | Runbook del ingreso con huella (E65): prender y apagar, por qué no anda por IP, cambio de dominio (huellas huérfanas), revocación, lista de prueba manual en dispositivos reales y diagnóstico | vigente |
| [deploy/tailscale.md](deploy/tailscale.md) | Acceso por Tailscale al DEV con HTTPS y dominio válido (E69): diagnóstico, opciones serve / funnel / dominio propio, reglas de acceso, paso a paso y checklist de prueba en el celular | vigente |
| [deploy/sentry.md](deploy/sentry.md) | Reporte de errores 5xx del backend a Sentry: cómo activarlo, qué se depura y advertencia de privacidad | vigente |
| [deploy/backup-status.schema.json](deploy/backup-status.schema.json) | JSON Schema (draft 2020-12, `schemaVersion` 1) del archivo de estado que escriben los scripts de backup y lee `GET /backups/status` | vigente |
| [deploy/backup-and-restore.md](deploy/backup-and-restore.md) | Backups de Postgres, runbook de restauración, prueba automática de restauración, RPO/RTO y variables | vigente |
| [deploy/monitoring.md](deploy/monitoring.md) | Alerta de caída (uptime-check), perfil Prometheus/Alertmanager/Grafana y qué hacer ante una caída | vigente |
| [../perf/README.md](../perf/README.md) | Como reproducir la medicion de rendimiento: Postgres con pg_stat_statements, perfil `perf`, presupuestos y k6 | vigente |
| [../perf/complexity-screen-map.md](../perf/complexity-screen-map.md) | Mapa pantalla → complejidad (E32-G): cada pantalla y endpoint del presupuesto con su variable de tamaño, complejidad y si está medida o estimada | vigente |

## Decisiones de arquitectura (`docs/adr/`)

| Documento | Para qué | Estado |
|---|---|---|
| [adr/README.md](adr/README.md) | Lista numerada de ADRs | vigente |
| [adr/0002-patron-de-modulos.md](adr/0002-patron-de-modulos.md) | Patrón de módulos: api, events, model | aceptado |
| [adr/0003-outbox-de-eventos-sin-broker.md](adr/0003-outbox-de-eventos-sin-broker.md) | Eventos con Outbox, sin broker | aceptado |
| [adr/0004-value-objects-money-y-percentage.md](adr/0004-value-objects-money-y-percentage.md) | Money y Percentage compartidos | aceptado |
| [adr/0005-venta-por-instituto-y-modulos-activables.md](adr/0005-venta-por-instituto-y-modulos-activables.md) | Venta por instituto, módulo `platform`, `PLATFORM_ADMIN` | aceptado, sin implementar |
| [adr/0006-modo-espejo-de-facturacion.md](adr/0006-modo-espejo-de-facturacion.md) | Modo espejo de facturación | propuesto |
| [adr/0007-vocabulario-de-roles-y-migracion-de-carpetas.md](adr/0007-vocabulario-de-roles-y-migracion-de-carpetas.md) | Vocabulario de roles (`service` a `specialist`) y migración de carpetas | aceptado |
| [adr/0008-vistas-materializadas.md](adr/0008-vistas-materializadas.md) | Vistas materializadas: no por ahora; qué medición reabre el tema | aceptado |

## Arquitectura de módulos (`docs/architecture/`)

| Documento | Para qué | Estado |
|---|---|---|
| [architecture/README.md](architecture/README.md) | Cómo se regenera esta carpeta (`ModuleDocumentationTest`) | generado |

El resto de la carpeta son artefactos generados, sin documento `.md`: `components.puml` y un par `module-<módulo>.puml` y `module-<módulo>.adoc` por cada módulo (academicrecord, academicstructure, announcement, attendance, billing, config, enrollment, evaluation, graduation, identity, notification, shared).

## Facturación (`docs/billing/`)

| Documento | Para qué | Estado |
|---|---|---|
| [billing/decision-registry.md](billing/decision-registry.md) | Registro de decisiones D-xxx; entrada obligatoria de specs y tests de billing | vigente (lo valida `BillingDecisionRegistryTest`) |
| [billing/policy-catalog.md](billing/policy-catalog.md) | Catálogo de validaciones de facturación | generado (`PolicyCatalogTest`) |
| [billing/mutation-exclusions.md](billing/mutation-exclusions.md) | Mutantes equivalentes excluidos de PIT | vigente |
| [billing/e3-phase6-ui-corrections.md](billing/e3-phase6-ui-corrections.md) | Inventario, paquetes y mockups de las correcciones de UI de facturación (E3 Fase 6) | vigente |
| [billing/e3-phase6-mockups-c-f.md](billing/e3-phase6-mockups-c-f.md) | Mockups, spec del endpoint de forecast y rebanadas de Financiero (Proyección, barras de Cobranza) y del selector de fecha (E3 F6-C y F6-F) | vigente |
| [billing/e3-phase6-handoff.md](billing/e3-phase6-handoff.md) | Estado y relevo de la Fase 6 de E3 al 21-dic-2026 | vigente |
| [billing/saga-and-reversibility-audit.md](billing/saga-and-reversibility-audit.md) | Auditoría de sagas y reversibilidad de billing: inventario, matriz de reversas, brechas, plan y decisiones del dueño (E58 A) | vigente |
| [billing/mirror-mode-endpoint-classification.md](billing/mirror-mode-endpoint-classification.md) | Qué endpoints de billing sirven en MIRROR (lecturas) y cuáles solo en FULL (escrituras) | vigente (lo valida `BillingEndpointModeClassificationTest`) |
| [billing/reversal-ui-verification.md](billing/reversal-ui-verification.md) | Verificación por pantalla de las reversas de billing: botón, rol y efecto por operación, y brechas (E58 V) | vigente |
| [billing/runbook-correcciones.md](billing/runbook-correcciones.md) | Runbook: cómo corregir una nota de crédito parcial de más y una imputación suelta (E58) | vigente |

## API (`docs/api/`)

| Documento | Para qué | Estado |
|---|---|---|
| [api/error-catalog.md](api/error-catalog.md) | Catálogo de códigos de error, reintentables, política de reintentos e idempotencia de las escrituras | generado (`ErrorCatalogTest`) |

## Pruebas

| Documento | Para qué | Estado |
|---|---|---|
| [testing/local-test-log.md](testing/local-test-log.md) | Bitácora de herramientas pesadas que corren solo en local | vigente |
| [testing/ci-time-audit.md](testing/ci-time-audit.md) | Auditoría de tiempos del CI (E60): dónde se va el tiempo, causas, mejoras y decisiones | vigente |

## Otros archivos

| Archivo | Para qué | Estado |
|---|---|---|
| [DDL-v2.png](DDL-v2.png) | Diagrama del esquema DDL v2 anterior al motor de facturación v2 | obsoleto (no se borra; decide Gabriel) |
| [../diagrama_entidades.puml](../diagrama_entidades.puml) | Diagrama de entidades PlantUML de la raíz | obsoleto (no se borra; decide Gabriel) |
| [../contracts/openapi.json](../contracts/openapi.json) | Contrato HTTP versionado, verificado en CI | vigente |
| [handoff/estado-epicas.md](handoff/estado-epicas.md) | Estado de las épicas, PRs abiertos y sesiones para retomar desde otra sesión (21-dic-2026) | vigente |
