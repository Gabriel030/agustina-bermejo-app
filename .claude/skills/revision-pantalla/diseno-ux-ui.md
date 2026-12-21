# Diseño UX/UI y frontend

Aplica a toda tarea de diseño, mockup, pantalla o cambio visual/de interacción.

## Flujo obligatorio
1. **Leer el contexto del repo** antes de proponer nada: en agustina-bermejo-app, `docs/context/frontend.md` (protocolo previo, catálogo de componentes, tokens, modo oscuro, motion). No inventar componentes ni estilos que ya existan.
2. **Todo mockup o diseño pasa por el agente `ux-advisor`** (`~/.claude/agents/ux-advisor.md`): se lo invoca antes de mostrarle nada al usuario y de nuevo tras cada iteración importante. Analiza componentes existentes, coherencia, usabilidad, experiencia, redundancias y sobrecarga de la pantalla. No se muestra un diseño sin haber incorporado su revisión (o sin decir explícitamente por qué se descartó un hallazgo).
3. **Plan y aprobación antes de codificar**: el diseño se presenta **siempre como Artifact** (skill `vidrio-liquido-mockup`, nunca un `.html` suelto) para verlo dentro de Claude, y se valida con el usuario y solo con su aprobación explícita se escribe código real.
4. Implementar reusando componentes; colores solo por tokens; verificar en el navegador, en modo claro y oscuro, y a ancho móvil.

## Principios
- Intuitivo y funcional: una sola forma de hacer cada cosa, sin controles duplicados en el mismo nivel de navegación.
- Evitar redundancias y no sobrecargar pantallas: cada elemento tiene que justificar su lugar; revelar detalle bajo demanda.
- Coherencia entre pantallas del mismo rol y con el sistema de diseño vigente.
