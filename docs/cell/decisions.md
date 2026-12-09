# Registro de decisiones de la célula

Fuente única de lo que Gabriel ya decidió y de lo que falta que decida. Lo lee `scripts/cell-session-start.sh` al arrancar, retomar o compactar una sesión. Procedimiento: skill `cell-decisions`. Los ids de acá son DC-xx para no chocar con los D-xxx de `docs/billing/decision-registry.md` (decisiones de facturación, que este registro no reemplaza, validado por CI).

Formato de las secciones (el script lee los títulos `### P-` de «Pendientes»; no los cambies):

- **Pendientes** — `### P-<nn> · <título corto>` con: Pregunta (cerrada), Opciones, Recomendación, Contexto (PR, Issue o doc).
- **Resueltas** — tabla `id | fecha | decisión | quién | fuente`. Una decisión resuelta no se vuelve a preguntar: si cambia, se agrega una fila nueva que dice qué reemplaza.

## Pendientes

Sembradas el 2-dic-2026 desde los docs del repo, sin inventar. Su vigencia se confirma al abrirlas: algunas pueden haberse resuelto en una conversación que no quedó escrita. Al preguntarlas, agrupar de a 4 con `AskUserQuestion` (skill `cell-decisions`).

### P-10 · Modularización: orden de objetivos
- Pregunta: ¿primero «sin ciclos» (8 PRs) y recién después «todas las listas en cero» (+4)?
- Opciones: A) Sí (Recomendado) · B) Todo junto
- Contexto: `docs/cell/handoffs/2026-11-28/modularizacion-plan.md` §5.1. Billing está congelado (DC-01): las rebanadas que lo tocan no corren.

### P-11 · Modularización: regla que falla el build ante dependencias hacia arriba
- Pregunta: ¿se agrega una regla automática con cero tolerancia desde que se cierre el hito 1?
- Opciones: A) Sí (Recomendado) · B) No
- Contexto: mismo doc, §5.5.

### P-12 · Modularización: deuda interna de cada módulo
- Pregunta: ¿la deuda interna (controllers que llaman servicios, ciclos dentro de billing) entra en el objetivo o va como frente aparte?
- Opciones: A) Frente aparte (Recomendado) · B) Dentro del objetivo
- Contexto: mismo doc, §5.6.

### P-13 · `JWT_ACCEPT_MISSING_AUDIENCE` en el release 32
- Pregunta: ¿qué valor lleva `JWT_ACCEPT_MISSING_AUDIENCE` al desplegar el release 32, dado que master todavía no emite `aud`?
- Opciones: A) `true` en este release y `false` en el siguiente, como dice el README (Recomendado) · B) `false` ya, aceptando desloguear a todos unos 15 minutos
- Contexto: `docs/cell/handoffs/2026-11-28/release-32-dossier.md` (riesgos de despliegue). El despliegue es de Gabriel; confirmar si el release 32 ya se desplegó antes de preguntar.

### P-15 · Reuniones informativas: listado de inscriptos, exportación y motivo de cancelación (S6b)
- Pregunta: ¿se hacen en un backend aparte (S6b) el listado de inscriptos, la exportación CSV y el motivo de cancelación con aviso a los inscriptos, dado que implican datos personales (posibles menores) y el permiso `manage` quizá no baste?
- Opciones: A) Hacerlos aparte como S6b, tras definir la privacidad (Recomendado) · B) No hacerlos
- Contexto: Issue de S6b (refs #1570). Pantalla de Reuniones informativas aprobada el 4-dic-2026 (DC-24).

### P-16 · Inicio nuevo para Preceptor
- Pregunta: ¿se extiende el Inicio nuevo (saludo, resumen, «Empezar por lo más urgente») también al Preceptor?
- Opciones: A) Sí, en una tanda posterior · B) No, se mantiene el Inicio actual
- Recomendación: sin recomendación registrada.
- Contexto: DC-30. Gabriel decidió el 5-dic que el Inicio nuevo llega solo a Administrativo y Subdirector; el Preceptor queda para después.

## Resueltas

| id | fecha | decisión | quién | fuente |
|---|---|---|---|---|
| DC-01 | 2-dic-2026 | Billing congelado: no se toca ni se avanza trabajo de facturación; las rebanadas de modularización que lo tocan tampoco | Gabriel | Conversación del 2-dic; ya vigente desde `docs/cell/handoffs/2026-11-28/estado-y-plan.md` §3 |
| DC-02 | 2-dic-2026 | Manual de usuario aprobado: 55 textos publicados | Gabriel | Conversación del 2-dic |
| DC-03 | 2-dic-2026 | Paleta del re-styling: petróleo `#0B5D69` más coral | Gabriel | Conversación del 2-dic; confirma paleta A del #1724 |
| DC-04 | 2-dic-2026 | La altura de los controles se mantiene; los 40 px quedan diferidos hasta medir pantallas densas | Gabriel | Conversación del 2-dic |
| DC-05 | 2-dic-2026 | Los baselines visuales se regeneran una sola vez por tanda, después de la tanda D; la célula prepara la rama y Gabriel dispara `update_baselines` | Gabriel | Conversación del 2-dic |
| DC-06 | 2-dic-2026 | #1185: el segmento ADMINISTRATIVO incluye SUBDIRECTOR | Gabriel | Conversación del 2-dic |
| DC-07 | 2-dic-2026 | #1169: `dataimport.download` NO pasa a sensible por ahora | Gabriel | Conversación del 2-dic |
| DC-08 | 2-dic-2026 | Tribunal de mesa (#1782): «habilitado» = tiene o tuvo asignación en alguna comisión de la materia; «dado de baja» = persona no ACTIVE; solo se bloquean asignaciones nuevas; el rol no importa | Gabriel | Conversación del 2-dic |
| DC-09 | 2-dic-2026 | `contract-break-approved` autorizado para el release 34 (#1795): 5 rupturas, 4 de grade-grid con APPROVAL_PENDING y `GET /data-imports` paginado | Gabriel | Conversación del 2-dic |
| DC-10 | 2-dic-2026 | #1746 aprobado con todas las recomendaciones: se cierra al llegar el release 34 a master; el 409 de aprobación pasa a aviso persistente en ticket aparte con mockup; Administrativo y Subdirector NO asignan preceptor | Gabriel | Conversación del 2-dic |
| DC-11 | 2-dic-2026 | #1747 aprobado con todas las recomendaciones: botón también en el estado vacío; el asistente vuelve a la lista; botón por rol y 403 | Gabriel | Conversación del 2-dic |
| DC-12 | 2-dic-2026 | #1748 aprobado con todas las recomendaciones: 4ª pestaña Versiones y selector en Plan; la versión anterior vence el día previo al inicio de la nueva; borrador copiando cualquier versión; versión con alumnos = bloqueada; solo Administrativo y Subdirector | Gabriel | Conversación del 2-dic |
| DC-13 | 2-dic-2026 | #1749 aprobado con todas las recomendaciones: se mantiene el nombre; el Director NO pasa a Docente/Preceptor; el Subdirector NO ve «Por persona»; se cierra al llegar a master | Gabriel | Conversación del 2-dic |
| DC-14 | 2-dic-2026 | #1777 aprobado con todas las recomendaciones: se cierra al llegar a master con el manual actualizado; aviso «sin acceso» al docente en la ruta de alta | Gabriel | Conversación del 2-dic |
| DC-15 | 2-dic-2026 | Las correcciones de manual de #1749, #1777 y #1747 se hacen y Gabriel las lee en el PR | Gabriel | Conversación del 2-dic |
| DC-16 | 2-dic-2026 | Escala de movimiento única de 120, 200 y 300 ms, sin ninguna animación por encima de 300 ms (P-01) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 1 (E36-C) |
| DC-17 | 2-dic-2026 | Se retira el hover con desplazamiento de Login, Registro y Recuperar contraseña y el rebote del interruptor de tema (P-02) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 2 |
| DC-18 | 2-dic-2026 | El paso activo del `Stepper` deja de latir y se distingue por tono y marca (P-03) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 3 |
| DC-19 | 2-dic-2026 | Entrada escalonada (`enter`, hasta 6 tarjetas) solo en el Inicio; el resto de las pantallas de trabajo no (P-04) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 4 |
| DC-20 | 2-dic-2026 | Spinner con `prefers-reduced-motion`: texto «Cargando…» más pulso lento de opacidad (P-05) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 5 |
| DC-21 | 2-dic-2026 | Escala tipográfica del re-styling: piso de 12 px y seis tamaños (caption, label, body, subtitle, title, display); excepción para la grilla de notas si no entra (P-06) | Gabriel | Conversación del 2-dic; `docs/cell/handoffs/2026-11-28/restyling-auditoria-reglas-movimiento.md` §6.1 |
| DC-22 | 2-dic-2026 | #1570 E7-A: el hero rotativo (S4) SÍ se hace, con mockup, `ux-advisor` y OK de Gabriel antes de codificar | Gabriel | Conversación del 2-dic |
| DC-23 | 2-dic-2026 | DC-10, DC-13 y DC-14 («se cierra al llegar a master») quedaron cumplidas al mergearse el release 34 en master | Célula | Merge del release 34 en master (c77b590a) |
| DC-24 | 4-dic-2026 | Resuelve P-14: se hace la pantalla de Reuniones informativas (#1570) con el mockup aprobado. Tarjeta móvil propia con fecha destacada (componente nuevo); entrada de menú «Reuniones informativas» con ícono CalendarClock solo para Director y Preceptor, dentro del grupo «Inscripciones» junto a «Listas de espera» (Gabriel, 4-dic: el link suelto desbordaba la barra superior del Director; en Preceptor el grupo también incluye «Solicitudes de ingreso»); pestañas Tabs line Próximas / Realizadas / Canceladas; cancelar solo desde el diálogo de edición; «Realizadas» = SCHEDULED con fecha pasada. Quedan fuera el listado de inscriptos, la exportación y el motivo de cancelación: van a S6b (P-15) | Gabriel | Conversación del 4-dic; mockup https://claude.ai/artifact/U7BKq3B1ATQ3Ry2YAcGPAb; PRs de implementación: pendientes, se enlazan al abrirlos |
| DC-25 | 4-dic-2026 | WhatsApp por API del Director (#995, pieza 4): pantalla propia «WhatsApp» en el grupo Institución (`/director/whatsapp`), solo Director. Encender sin plantillas aprobadas = advertir con costo y exigir motivo, sin bloquear; motivo obligatorio de 5 a 500 caracteres; diálogo de confirmación hermano en vez de generalizar `SettingChangeDialog`; plantillas solo lectura; sin estimación de costo hasta que haya precio por mensaje; excepción para interruptores: un solo diálogo de confirmación; `StatCard` a 11 px sin variante (subir a 12 px sería ticket aparte) | Gabriel | Conversación del 4-dic; mockup https://claude.ai/artifact/GisqyenPHdrKc67LB6mpwt |
| DC-26 | 4-dic-2026 | «Pregrado» (UNDERGRADUATE) se deja como está | Gabriel | Conversación del 4-dic |
| DC-27 | 4-dic-2026 | Reuniones informativas: el menú del Director y del Preceptor agrupa las entradas en «Inscripciones» (Listas de espera y Reuniones informativas; en Preceptor también Solicitudes de ingreso) en lugar de un link de primer nivel, porque la barra del Director desbordaba (medido 736 px contra 896 px) | Gabriel | Conversación del 4-dic; complementa DC-24 |
| DC-28 | 5-dic-2026 | Títulos de las pantallas públicas (Login, Registro, Recuperar contraseña, Activar cuenta, etc.) pasan de 18 px a 24 px (28 px en pantalla ancha) con `AuthCardTitle`, igual que el título de página del resto de la app; los avisos pasan a `Notice` (texto `ink`, con ícono de alerta en los errores de Login y Registro) | Gabriel | Conversación del 5-dic; PR #1859 |
| DC-29 | 5-dic-2026 | `StatusPill` pasa de 11 a 12 px en toda la app, incluida Facturación (unas 19 pantallas, +2 px de alto, sin cambio de lógica), para cumplir el piso de 12 px de DC-21; `StatCard` queda en 11 px según DC-25 | Gabriel | Conversación del 5-dic; PR #1865 |
| DC-30 | 5-dic-2026 | E36-E: el Inicio nuevo (saludo, resumen, «Empezar por lo más urgente») se extiende solo a Administrativo y Subdirector; el Preceptor queda pendiente (P-16); alumno y docente conservan su Inicio actual | Gabriel | Conversación del 5-dic (corrección del coordinador); PR pendiente (E36-E2) |
| DC-31 | 4 y 5-dic-2026 | Acordeón de Avisos pasa a `DataTable` con `expandOnRowClick` (tocar la fila despliega; el chevron queda como equivalente de teclado) y `expandLabel` por fila; cambio aditivo de componente compartido | Coordinador (autorizado) | PR #1860 |
| DC-32 | 4 y 5-dic-2026 | Cambios aditivos en `DataTable` (`meta.cardAction`, `scope="col"`, grupo accesible de tarjetas con caption) y `KpiSegmentedGroup` (último chip a dos columnas con 3 o 5 chips bajo `sm`) | Gabriel | PRs #1863 y #1865 |
| DC-33 | 7-dic-2026 | E34-C (#1880), cobertura de comisiones cuando falta un preceptor. D1: al dar de baja a un preceptor sus asignaciones se CONSERVAN (quedan huérfanas, sin contar como cobertura, hasta reasignar). D2: se avisa a los Directores, Administrativos y Subdirectores activos. D3: el aviso de la baja es solo por bandeja, sin email. D4: reasignan en lote y crean reemplazos Director y Administrativo con el permiso nuevo `academicstructure.manage_preceptor_coverage`; es una excepción puntual a DC-10 solo para cobertura de comisiones (Administrativo y Subdirector siguen sin asignar preceptor fuera de eso) y el Subdirector NO reasigna. D5: el titular conserva su acceso durante la licencia. D6: el reemplazante ve lo mismo que el titular sobre esas comisiones. D7: las solicitudes pendientes no se mueven (cuelgan de la comisión). D8: al vencer el reemplazo las solicitudes siguen en la comisión y las ve el titular. D9 (reemplaza la versión previa): el reemplazo temporal vale SOLO para titulares activos (licencia o ausencia, con fecha de fin obligatoria); las bajas se cubren siempre con reasignación en lote. El aviso de baja llega por bandeja a Directores, Administrativos y Subdirectores activos; el enlace a la pantalla de comisiones sin preceptor activo es solo para Director y Administrativo, y el Subdirector recibe el aviso informativo sin enlace. D10: sin tope de duración, con fecha de fin obligatoria. D11: no puede ser reemplazante quien ya tiene la comisión (409) | Gabriel | Gabriel, 7-dic-2026, conversación; Issue #1880 |
| DC-34 | 7-dic-2026 | Regla permanente: una vez aprobado un mockup, toda pantalla que se crea en código se contrasta contra él por un agente (`mockup-contrast`, `.claude/agents/mockup-contrast.md`) después de implementar y antes del merge; el PR cita el Artifact y el informe, y los desvíos mantenidos se justifican por escrito en el PR | Gabriel | Conversación del 7-dic |
| DC-35 | 7-dic-2026 | Resuelve P-07, P-08 y P-09 (E36, #1724) con «Aprobar las tres (Recomendado)». P-09: se confirma el significado de los tonos (pendiente = aviso, en curso = acento, cerrado, vencido o ausente = neutro) y se consolidan los alias: `brand` a `primary`; `accent` (utilidad) a `accent-soft` y `accent-foreground` a `ink`; `destructive` a `danger`; `secondary` a `neutral-bg` (`secondary-foreground` a `neutral-ink`, `muted-foreground` a `ink-faint`). La consolidación de `muted` (fondo) a `neutral-bg` queda DIFERIDA, no resuelta: ver P-17. P-07: los radios se colapsan a control, card, dialog y full (`xl` pasa a card, `2xl` a control). P-08: el renombre `GlassCard` a `Card` va en un PR aparte, fuera de la épica | Gabriel | Cuestionario del 7-dic, opción «Aprobar las tres (Recomendado)»; recomendaciones de `docs/cell/handoffs/2026-11-28/restyling-auditoria-etiquetas.md` §6 y `restyling-auditoria-reglas-movimiento.md` §6; Issue #1724 |
| DC-36 | 8-dic-2026 | Ventana de reversión de una decisión de asistencia: 7 días (opción recomendada, no 8) | Gabriel | Cuestionario del 8-dic |
| DC-37 | 8-dic-2026 | Las épicas E3 (Paneles operativos de staff) y E17 (Observabilidad) se cierran «con diferidos»: lo que falta pasa a Issues sueltos o al Issue #1603 de diferidos. Diferido de E3: Fase 6, correcciones UI de facturación, hasta que se encienda la facturación (#1603). Lo diferido de E17 no está registrado en el repo ni en #1603: queda por identificar | Gabriel | Cuestionario del 8-dic; Issue #1603 (diferidos del 26-nov); `.github/epic-board.json` |
| DC-38 | 8-dic-2026 | Resuelve P-17: el fondo `muted` (`bg-muted`) se resuelve con la opción B (recomendada): las 21 cajas neutras se migran a `Card` en la rebanada de familia que las toque, con captura antes y después aprobada. No se sube el techo de `noHandMadeNoticeBox` ni se ajusta la guarda; la consolidación de `muted` a `neutral-bg` queda descartada | Gabriel | Cuestionario del 8-dic; PR #1901; completa DC-35 |
| DC-39 | 8-dic-2026 | Radios restantes de E36: solo `md` y `lg` colapsan a `control` (sin cambio visual). `sm`, `3xl`, `4xl`, `rounded` sin sufijo y los literales quedan sin tocar hasta tener mockup | Gabriel | Cuestionario del 8-dic; complementa DC-35 (P-07) |
| DC-40 | 8 y 9-dic-2026 | Precisa DC-38 (P-17, rebanadas R3 a R5): se migran a `Card` solo las cajas claras (R3 hecha en #1914). El resto (zonas punteadas, tiles y chips, calendario, bloques de código, monto anidado) queda como excepción justificada, ya documentada en `docs/context/design-system.md` | Gabriel | Conversación del 8 y 9-dic; PR #1914; DC-38 |
| DC-41 | 8 y 9-dic-2026 | Sufijo del alta de reemplazo: se deja «· activo/a» | Gabriel | Conversación del 8 y 9-dic |
| DC-42 | 8 y 9-dic-2026 | Precisa DC-01: el congelamiento de billing no incluye migrar los permisos de billing a la grilla de permisos. Es solo seguridad; billing sigue apagado y se destraban P1108 R12 y R13 | Gabriel | Conversación del 8 y 9-dic; DC-01 |
| DC-43 | 8 y 9-dic-2026 | P1108: el alumno queda fuera de la grilla de permisos (regla fija, con excepción explícita en ArchUnit). Se aprueban P3 a P6 de la spec «P1108 - Cierre», incluida la autorización de una vez para tocar `archunit-frozen/` (solo bajas) y para el cambio de contrato con la etiqueta `contract-break-approved` en R14 (la pone el coordinador) | Gabriel | Conversación del 8 y 9-dic; spec «P1108 - Cierre» (Obsidian); Issue #1108 |
| DC-44 | 8 y 9-dic-2026 | E30: se reemplaza `sonner` por un toast propio sin estilos en línea. No se permite por hash | Gabriel | Conversación del 8 y 9-dic; `.github/epic-board.json` (E30) |
| DC-45 | 8 y 9-dic-2026 | E32: se hacen 32-G y 32-H y se cierra la épica con diferidos. La virtualización (32-D), el endpoint agregado (32-J) y la medición contra base real (32-I) quedan en #1603 | Gabriel | Conversación del 8 y 9-dic; Issue #1603; `.github/epic-board.json` (E32) |
| DC-46 | 9-dic-2026 | E32-H (benchmarks de complejidad en el nightly, #1920): informar hasta el 23-dic-2026 y desde esa fecha fallar por factor (salto de x10 en el tamaño mayor a x25 en lo que debe ser lineal). Durante la ventana informativa el job no bloquea el marcado de develop como verificado | Gabriel | Cuestionario del 9-dic |
| DC-47 | 9-dic-2026 | E29 (salida a producción): el despliegue se hace con scripts `deploy/deploy.sh` y `deploy/rollback.sh` que corren en el servidor (opción A). Sin workflow de GitHub Actions por SSH y sin claves de producción en GitHub; la opción B se puede sumar después sobre los mismos scripts. `--yes` no salta las confirmaciones destructivas (`--accept-destructive`, `--accept-drop-database`) | Gabriel | Conversación del 9-dic; `docs/deploy/README.md`, «Desplegar con deploy.sh» |
| DC-48 | 9-dic-2026 | P1108: `PLATFORM_ADMIN` y `DOCENTE` (este solo en endpoints `/me/*` de autoservicio) quedan como roles fijos fuera de la grilla, con excepción explícita en ArchUnit, extendiendo DC-43 | Gabriel | Cuestionario del 9-dic (R6 y R7); Issue #1108 |
| DC-49 | 9-dic-2026 | P1108 R12: el Director gana acceso a elegir el plan de pago de una inscripción (`POST /course-enrollments/{id}/payment-plan` y `POST /program-enrollments/{id}/payment-plan`) por la migración a la grilla (`billing.select_payment_plan`); el alumno sigue limitado a lo propio | Gabriel | Cuestionario del 9-dic; Issue #1108 |
