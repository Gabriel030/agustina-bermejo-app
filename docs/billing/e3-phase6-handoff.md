# E3 Fase 6: estado y relevo (21-dic-2026)

Para retomar en otra sesión. Fuente de verdad: los `REPORTE-TABLERO` del Issue #1603 y los PRs; este documento es una foto del momento del corte.

## Hecho y mergeado

| Paquete | PR | Qué dejó |
|---|---|---|
| Inventario y paquetes F6-A..J | #2474 | `docs/billing/e3-phase6-ui-corrections.md` |
| F6-E + F6-J | #2569 | Migas de Corridas; doc del seed demo con rate limit |
| F6-D | #2570 | Descuentos alineados a P54 (nota: el backend no tiene «activar» descuento; se usó «Cerrar» y «Proponer cierre») |
| F6-H | #2576 | Un único formateador de montos (P18) |
| F6-B | #2572 y #2583 | Emisión mensual: ítems con alumno, correo, concepto e importe; «Ejecutar» solo Director, con diálogo y foco en Cancelar |
| Mockups y spec de C y F | #2571 | `docs/billing/e3-phase6-mockups-c-f.md` |

Mockups aprobados por el dueño: A y B el 19-dic (https://claude.ai/artifact/GJwwndudPU1A4PmNRXwNor) y C y F el 21-dic con los defaults del doc, opción (a) (https://claude.ai/artifact/6UagKXGnrTSV4SEbqd2bvF).

## En curso al momento del corte

Las sesiones en la nube siguen trabajando solas y con merge autorizado con `backend` y `frontend` verdes. Antes de retomar nada, mirá sus `REPORTE-TABLERO` en #1603: pueden estar más adelantadas que esta foto.

| Sesión | Paquete | Estado al corte |
|---|---|---|
| e3-f6-a | F6-A Estados de cuenta global | PR de backend #2577 abierto con CI rojo en 2 checks; frontend escrito, espera el contrato; falta PR de frontend, `reviewer` y `mockup-contrast` |
| e3-f6-c12 | F6-C1 y C2 (barras de Cobranza) | C1 backend implementado con tests verdes, sin PR todavía; luego C2 |
| e3-f6-c37 | F6-C3 a C7 (Proyección) | C3 en implementación (el forecast reutiliza el motor de emisión en una variante sin locks) |
| e3-f6-f | F6-F1 a F3 (selector de fecha) | F1 en el PR #2590; F2 y F3 pendientes |

## Pendientes conocidos

- Contraste visual renderizado de Emisión mensual contra el mockup: ningún agente pudo renderizar.
- Actualizar el diseño versionado: las sesiones no tuvieron acceso a `Gabriel030/agustina-bermejo-design`.
- No se pudo leer la bóveda de Obsidian (spec «Administrativo, facturación» y fases 6.x) ni las skills `revision-pantalla` (P57..P63), `vidrio-liquido-mockup` y `mockup-direccion-b`; si la spec dice otra cosa, manda la spec.
- Revisión de las pantallas del Alumno, modo oscuro y PWA: no se hizo.
- La rama `e3-f6-ui-corrections` quedó en el remoto sin PR y se puede borrar.
- F6-C3 a C7 es plata: pedir revisión del orquestador en cada PR de backend; C5 lleva migración Flyway (`scripts/next-migration.sh` y `--check` antes del merge).

## Cómo retomar

1. Leer los `REPORTE-TABLERO` de #1603 y `gh api repos/Gabriel030/agustina-bermejo-app/pulls` filtrando por `E3 F6`.
2. Si una sesión quedó trabada o terminó, relanzar solo el paquete que falte con el prompt del doc de su rebanada.
3. Al cerrar F6-A, C y F, correr la verificación por pantalla con el seed demo (ver `docs/context/debugging.md`) y cerrar el diferido de E3 en #1603.
