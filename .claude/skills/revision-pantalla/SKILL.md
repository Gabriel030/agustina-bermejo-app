---
name: revision-pantalla
description: Use whenever creating, modifying, mocking up or reviewing ANY screen, component or layout of agustina-bermejo-app (frontend, lienzos, mockups, comparaciones lienzo vs app, tareas ui-alignment, agentes que tocan frontend). Forces the same checklist every time - look at sibling screens first, reuse existing components, and compare against the agreed criteria P1..P20 before showing or coding. Trigger on "pantalla", "mockup", "lienzo", "alineación", "comparar", "revisar pantalla", "nuevo componente", "ui-alignment".
---

> En este repo, además: flujo en `diseno-ux-ui.md`, estándares en `estandares.md` y consistencia en `criterio-consistencia.md` (misma carpeta). Las rutas `evidencia/` e `indice-lienzos.json` son del repo de diseño.

# Revisión de pantalla contra criterio (pedido de Gabriel, 16-dic-2026)

Toda pantalla nueva o modificada pasa por estos 4 pasos ANTES de mostrarse o codificarse. Sin excepciones, también para agentes.

## 1. Mirar otras pantallas primero
- Buscar 2 o 3 pantallas hermanas (mismo rol, misma estructura: lista, detalle, formulario, Inicio) en `frontend/src/` y en `evidencia/` y copiar su estructura. No inventar un patrón nuevo si ya hay uno.
- Si la pantalla tiene lienzo: leer el lienzo del rol (`indice-lienzos.json`) y las decisiones previas en los issues `ui-alignment` (tracker #2130).

## 2. Componentes antes que markup
- Leer `docs/context/components.md` y `frontend/src/components/` (DataTable, EmptyState, segmentado, PageHeader…). Usar el existente; si falta uno, `npx shadcn add`, nunca escribirlo a mano (ver memoria «Usar CLI de shadcn»).
- Prohibido: tablas armadas a mano, estados vacíos con emoji, paginación propia, formateo de montos propio (usar el formateador Money compartido).

## 3. Contra el criterio (fuente única)
Archivo: `.claude/skills/revision-pantalla/criterios-revision-por-pantalla.md` (copia del repo `Gabriel030/agustina-bermejo-design`, que manda si difieren) (P1..P20). Releerlo cada vez, no de memoria. Orden: 1) estructura y bloques, 2) tabla y navegación (P1-P5), 3) botones y filtros (P13, P14), 4) textos (P11), 5) cabecera y barra (P8, P10, P19), 6) móvil y PWA (P6), 7) datos.
- Cada pantalla se evalúa en claro y oscuro, 1280 y 390, y también PWA (mobile standalone).
- Clasificar cada diferencia: desvío real / lienzo incompleto / dato de seed / decisión de producto. Las decisiones de producto se preguntan al dueño con AskUserQuestion (opciones y recomendación).

## 4. Registrar
- Toda decisión nueva va PRIMERO al archivo de criterios y después al issue (no solo al issue).
- Si la pantalla se desvía del criterio, abrir o actualizar su issue `ui-alignment` con imágenes lienzo vs app. TODA tarea de alineación adjunta las imágenes comparativas «lienzo | app» (1280 y 390, claro y oscuro; en la rama `ui-evidence`) como registro, y un bloque «Contra qué comparar y cómo testear»: lienzo del rol y estado (#hash), criterios Pxx, comando `visual-diff.mjs` de esa pantalla, y aceptación (comparación posterior en las 4 vistas + PWA).
- Mockups: siempre como Artifact (skill `mockup-direccion-b`) y pasan por `ux-advisor`.

## 5. Cerrar la pantalla en el repo de diseño
Con la pantalla aprobada, en `Gabriel030/agustina-bermejo-design` (skill `actualizar-diseno-tras-cambio-de-pantalla`):
- Casos de uso y flujos de cada rol afectado (`generador-lienzos/roles/<rol>.usecases.mjs` y `<rol>.flows.mjs`): qué puede hacer cada rol y con qué botones.
- Prototipo, especificación y relevamiento.
- Enlazar ese PR en la descripción del PR de la app: `Diseño: Gabriel030/agustina-bermejo-design#N`.

## Checklist de salida (responder sí/no antes de cerrar)
Pantallas hermanas vistas · componentes existentes usados · P1-P20 revisados · claro/oscuro/1280/390/PWA · decisiones en el archivo de criterios · issue actualizado · casos de uso por rol actualizados en el repo de diseño.
