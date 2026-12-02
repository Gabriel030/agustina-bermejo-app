# Registro de decisiones de la célula

Fuente única de lo que Gabriel ya decidió y de lo que falta que decida. Lo lee `scripts/cell-session-start.sh` al arrancar, retomar o compactar una sesión. Procedimiento: skill `cell-decisions`. Los ids de acá son DC-xx para no chocar con los D-xxx de `docs/billing/decision-registry.md` (decisiones de facturación, que este registro no reemplaza, validado por CI).

Formato de las secciones (el script lee los títulos `### P-` de «Pendientes»; no los cambies):

- **Pendientes** — `### P-<nn> · <título corto>` con: Pregunta (cerrada), Opciones, Recomendación, Contexto (PR, Issue o doc).
- **Resueltas** — tabla `id | fecha | decisión | quién | fuente`. Una decisión resuelta no se vuelve a preguntar: si cambia, se agrega una fila nueva que dice qué reemplaza.

## Pendientes

Sembradas el 2-dic-2026 desde los docs del repo, sin inventar. Su vigencia se confirma al abrirlas: algunas pueden haberse resuelto en una conversación que no quedó escrita. Al preguntarlas, agrupar de a 4 con `AskUserQuestion` (skill `cell-decisions`).

### P-01 · Escala de duraciones de movimiento
- Pregunta: ¿120, 200 y 300 ms es la escala única de animaciones, sin ninguna por encima de 300 ms?
- Opciones: A) Sí (Recomendado) · B) Otra escala (cuál)
- Recomendación: A; ya está en los tokens, falta confirmarla como regla.
- Contexto: `docs/cell/handoffs/2026-12-02/restyling-auditoria-movimiento.md` §6 decisión 1 (E36-C).

### P-02 · Retirar hover con desplazamiento y rebote del tema
- Pregunta: ¿se retira el hover con desplazamiento de Login, Registro y Recuperar contraseña y el rebote del interruptor de tema?
- Opciones: A) Retirar (Recomendado) · B) Mantener
- Recomendación: A; es coherente con «sobrio». Es un cambio visible.
- Contexto: mismo doc, §6 decisión 2.

### P-03 · Paso activo del Stepper
- Pregunta: ¿el paso activo del `Stepper` deja de latir y se distingue por tono y marca?
- Opciones: A) Sí (Recomendado) · B) Sigue latiendo
- Contexto: mismo doc, §6 decisión 3.

### P-04 · Entrada escalonada en el Inicio
- Pregunta: ¿el Inicio puede tener `enter` escalonado en las tarjetas (hasta 6) y el resto de las pantallas de trabajo no?
- Opciones: A) Sí, solo en el Inicio (Recomendado) · B) En ninguna pantalla
- Contexto: mismo doc, §6 decisión 4.

### P-05 · Spinner con reducción de movimiento
- Pregunta: con `prefers-reduced-motion`, ¿el spinner muestra texto «Cargando…» más pulso lento de opacidad, o solo texto?
- Opciones: A) Texto y pulso lento (Recomendado) · B) Solo texto
- Contexto: mismo doc, §6 decisión 5.

### P-06 · Escala tipográfica del re-styling
- Pregunta: ¿piso de 12 px y seis tamaños (caption, label, body, subtitle, title, display)? Subir lo que hoy es 10 a 11 px cambia la densidad en grillas.
- Opciones: A) Sí, con excepción para la grilla de notas si no entra (Recomendado) · B) No tocar la escala
- Contexto: `docs/cell/handoffs/2026-11-28/restyling-auditoria-reglas-movimiento.md` §6.1. Relacionada con la decisión resuelta DC-04 (altura de controles).

### P-07 · Radios del re-styling
- Pregunta: ¿se colapsan los radios a control, card, dialog y full (`xl` pasa a `card`, `2xl` a `control`)?
- Opciones: A) Sí (Recomendado) · B) Mantener los actuales
- Contexto: mismo doc, §6.4. Cambia el aspecto de unos 335 elementos.

### P-08 · Renombre `GlassCard` a `Card`
- Pregunta: ¿se hace el renombre masivo en un PR aparte, fuera de la épica?
- Opciones: A) PR aparte (Recomendado) · B) Dentro de la épica E36
- Contexto: mismo doc, §6.5 (V13).

### P-09 · Mapa de tonos de etiqueta y alias de tokens
- Pregunta: ¿se confirma el significado de cada tono (pendiente = aviso, en curso = acento, cerrado, vencido o ausente = neutro) y se consolidan los alias (`brand`/`primary`/`accent`, `danger`/`destructive`, `muted`/`secondary`/`neutral-bg`)?
- Opciones: A) Confirmar y consolidar (Recomendado) · B) Confirmar sin consolidar alias · C) Cambiar el significado de algún tono
- Contexto: `docs/cell/handoffs/2026-11-28/restyling-auditoria-etiquetas.md` §6.1 y §6.2 (E36-B).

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
