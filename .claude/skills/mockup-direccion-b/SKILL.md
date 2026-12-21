---
name: mockup-direccion-b
description: Use when the user asks to design, mockup or draft a screen for agustina-bermejo-app before implementing it ("armame el mockup de X", "diseñá la pantalla de Y", "cómo quedaría esto"). Produces an interactive mockup in Dirección B (flat) as a Claude Artifact, light/dark and responsive, reviewed by the ux-advisor agent before it is shown — not React code.
---

# Mockup de pantalla — Dirección B

Hay un único diseño: la **Dirección B (plana)**. Sin desenfoques, degradés ni vidrio.
La fuente de verdad es `origin/develop` (`git fetch` antes; un checkout viejo confunde):

- Tokens: `frontend/src/theme/tokens.css` (claro y oscuro). Se copian literales.
- Reglas: `docs/context/design-system.md` y `docs/context/frontend.md`, sección «Sistema visual (dirección B)».
- Componentes: `docs/context/components.md` y `frontend/src/components/`.

## Pasos

1. **Contexto real.** Leer los documentos de arriba y 2 o 3 pantallas hermanas (mismo rol y tipo). Reusar componentes; no inventar un patrón que ya existe.
2. **Criterios.** Releer `.claude/skills/revision-pantalla/` (checklist, criterios P, estándares).
3. **`ux-advisor`** antes de mostrar nada y de nuevo con el mockup terminado. Incorporar sus hallazgos o decir por qué se descartan.
4. **Artifact HTML** de un solo archivo: tokens en `:root` con modo oscuro por `data-theme`, switch claro/oscuro, responsive a 1280 y 390, componentes fieles a los reales, datos ficticios realistas y todos los estados relevantes (vacío, carga, error).
5. **Aprobación.** Mostrar el link y preguntar. Sin aprobación explícita del dueño no se escribe código.

## No hacer

- Colores, sombras o radios fuera de los tokens.
- Modales para flujos de pantalla completa; edición dentro de una tabla.
- Presentar un mockup sin revisión de `ux-advisor`.
