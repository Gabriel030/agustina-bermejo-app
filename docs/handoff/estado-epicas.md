# Estado de las épicas y traspaso (21-dic-2026)

Documento para retomar el trabajo desde otra sesión de Claude. Sin claves, IPs ni accesos: esos los da el dueño. Los porcentajes marcados «est.» son estimaciones de las sesiones, no mediciones.

## Cómo trabajar
- Leer `CLAUDE.md` y `docs/context/*.md` antes de programar. Rama propia desde `origin/develop`, PR `--base develop`, etiqueta de épica en el título, por ejemplo `(E64 S2)`.
- Identificadores y tests en inglés, cero comentarios y javadoc, UI en castellano, `Money` y `Percentage` para plata.
- Migraciones: número mayor al último de `origin/develop` y de `origin/master`. Hoy `develop` llega a **V629**. Reservas por épica en el issue #2535.
- Cambio de contrato = `contracts/openapi.json` + mocks + `domainErrorMessages.js` en el mismo PR.
- Pantallas nuevas: mockup aprobado por el dueño antes de codificar. Plata, permisos y seguridad: dejar el PR abierto para revisión del dueño.
- Seguimiento: cada épica tiene un issue con UN comentario que empieza con `REPORTE-TABLERO`; se edita con `gh issue comment <n> --edit-last`.

## Estado de producción
- `master` = release 54 (`f02fe8600`), **sin desplegar**: producción sigue en el release 53. Desplegar lo decide el dueño.
- `develop` lleva 33 commits y migraciones nuevas (V622, V624–V629) sobre `master`: falta cortar el release 55 con smoke de migración.

## Épicas

| Épica | Issue | Avance | Falta |
|---|---|---|---|
| E61 Acceso y primer ingreso | #2525 | 60% est. | PR #2593 (ADMIN, logos, panel de ADMINs, calendario) con 10 checks rojos; revisión del dueño; probar el correo real de contraseña temporal |
| E62 Menú por tareas y Primeros pasos | #2526 | 35% est. | #2584 (contrato rojo), #2596 y #2597 (CI sin correr); subtareas T#2, T#5, T#6; plan en `docs/cell/plans/2526.md` |
| E63 Datos de alumno y DEV | #2527 | 70% est. | Pendientes de seguridad y copias de respaldo fuera del servidor; alinear contrato de importación con E61 |
| E64 Cohortes, resoluciones y plan de estudios | #2530 | 25% est. | S1 backend mergeada (#2595, V628–V629); falta pantalla 1 (mockup con ux-advisor), seed demo, S2–S11 |
| E65 Ingreso con huella | #2539 | 57% | S0–S3 mergeadas; faltan S4 revocación (V623), S5 prueba con autenticador virtual, S6 runbook/ayuda; prueba en celular real con HTTPS |
| E66 Foto de perfil | #2540 | 95% | Solo pruebas manuales en iPhone y Android (lo hace el dueño) |
| E67 Feedback desde cualquier pantalla | #2541 | 20% (spec 100%) | Confirmar 3 puntos con E68; implementar S1–S7 (~22 días) |
| E68 Backoffice de plataforma | #2542 | 20% (spec 100%) | Verificar el puente real; rebanadas S1–S8 (V640 reservada) |
| E69 Acceso por Tailscale | #2574 | 0% | Habilitar puertos en la cuenta dueña del servidor; lo resuelve el dueño |
| LEGAL Aceptación única al primer ingreso | #2578 | 100% código | Probar en DEV con un usuario nuevo y cerrar el issue |
| E3 F6 Facturación (UI) | ver `docs/billing/e3-phase6-ui-corrections.md` | ~95% | C4–C7 forecast, D, E, J; PRs de plata para revisión del dueño |
| E40/E57 CRM y descuentos | — | ~57% (19-dic) | E57-B a G; #2606 en CI |
| E58 Billing sagas | — | 75% | P4 anulación por lote |
| E42 Asistencia docente | — | sin medir | Rebanadas tras S1 y D |
| E59 Observabilidad | — | 55% | C5–C8, decisiones del dueño |

## PRs abiertos (al 21-dic)
| PR | Qué es | Estado | Qué hacer |
|---|---|---|---|
| #2593 | E61 ADMIN, logos, calendario | 10 checks rojos | Traer `develop`, regenerar contrato, corregir tests |
| #2584 | E62 `user_ui_state` | rojo: `backend`, `backend-contract` | Actualizar contrato; revisar número de migración |
| #2594 | Fix `suspendedSince` nullable | rojo: `backend`, `backend-contract` | Contrato + test; plata |
| #2591 | E23 23.3 Subdirector decide | rojo: `backend`, `backend-tests (2)` | Reintentar job; permisos |
| #2596, #2597 | E62 T#1 y T#4 | CI sin correr | Disparar CI de nuevo |
| #2605 | E3 F6-A pantalla de estados de cuenta | CI corriendo | Esperar |
| #2606 | E57 ofertas de descuento | CI corriendo | Esperar; plata y permisos |

## Otros repos
- Diseño: repositorio privado `Gabriel030/agustina-bermejo-design` (prototipos HTML por rol, especificación de componentes, tokens y contrato visual).

## Qué no está verificado
- Los % «est.»; el correo real de contraseña temporal en producción; la foto de perfil y las passkeys en celulares; copia de respaldo fuera del servidor y restauración.
- El estado del CI cambia cada pocos minutos: mirar `gh pr checks <n>` antes de actuar.

## Sesiones en la nube (estado al 21-dic, tarde)
«Terminada» = su paquete está mergeado en `develop`. Las sesiones de nube no avisan al terminar: el estado sale de los PRs y de los issues.

| Sesión | Estado | PRs |
|---|---|---|
| E3 F6-A Estados de cuenta global (P32) | Terminada | backend #2577 y pantalla #2605, mergeados |
| E3 F6-B Emisión mensual (P55) | Terminada | #2572, #2583, #2603 |
| E3 F6-C1+C2 barras de Cobranza | Terminada | #2600, #2604 |
| E3 F6-C3..C7 Proyección (forecast) | **A medias**: solo C3 (dominio del forecast) | #2601 mergeado; faltan C4–C7 |
| E3 F6-C/F mockups | Terminada | #2571 |
| E3 F6-D+H Descuentos y montos | Terminada | #2570, #2576 |
| E3 F6-E+J migas de Corridas y seed demo | Terminada | #2569 |
| E3 F6-F1..F3 selector de fecha | Terminada | #2590, #2599, #2602 |
| CRM E40-D asistencia y «Pasar al embudo» | Terminada | #2551, #2557 |
| CRM E40-M módulo CRM apagable | Terminada | #2553 (migración V627) |
| CRM E57-B ofertas de descuento | Terminada | #2606 |
| CRM Cobranza (E57-F) | Terminada | entró en el release 53 |
| CRM recorrido demo e informes de contrato visual | **A medias**: había 10 informes «NO PASA» anteriores a las correcciones; falta re-sembrar la base demo y recorrer las 10 pantallas | sin PR |
| E58 P4 anulación por lote | Terminada | #2524 |
| E58 P5 / P5b tests de doble entrega y corte a mitad | Terminadas | #2554, #2564 |
| E15 Analítica | **Esperando decisión del dueño**: R2 (riesgo combinado) necesita 3 decisiones; falta quitar la columna «Otra baja» | issue #2369 |
| Mails por DonWeb (SMTP) | Sin verificar aquí; el correo real de producción ya sale por SMTP | — |
| Corregir texto legal que nombra a Brevo | Sin verificar aquí | — |

**Sesiones de seguimiento («Actualizar tablero general de épicas»):** son ejecuciones de una tarea programada cada ~30 minutos; las que aparecen en la lista son corridas viejas, no trabajo pendiente.

## Criterios para mockups y pantallas
Leer antes de diseñar: `.claude/skills/revision-pantalla/` (flujo, criterios P, estándares y consistencia), `.claude/skills/mockup-direccion-b/` (cómo armar el mockup; el único diseño vigente es la Dirección B) y el agente `.claude/agents/ux-advisor.md`. Todo mockup se muestra como Artifact y necesita aprobación del dueño antes de codificar.
