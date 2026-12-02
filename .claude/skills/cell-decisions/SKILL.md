---
name: cell-decisions
description: Cómo pedirle decisiones y autorizaciones a Gabriel sin repetirlas ni enterrarlas (coordinador y líderes). Cuestionario cerrado con AskUserQuestion, búsqueda previa en docs/cell/decisions.md y registro de la respuesta. Usar antes de preguntarle cualquier cosa a Gabriel, cuando un agente reporte NECESITO DECISIÓN, o al recibir su respuesta ("decisiones", "preguntale a Gabriel", "autorizá", "cell-decisions").
---

# cell-decisions

Fuente de verdad: `docs/cell/decisions.md` (Pendientes y Resueltas). La memoria de la sesión no cuenta: tras una compactación se pierde, el registro no.

## Regla única
Toda decisión o autorización que requiera a Gabriel se le presenta como **cuestionario cerrado con la herramienta `AskUserQuestion`**, nunca enterrada en un párrafo de texto ni como pregunta suelta al final de un informe.

## Procedimiento
1. **Buscar antes de preguntar.** `grep -niE "<palabra clave>|#<issue>" docs/cell/decisions.md` y, si el tema es de billing, `docs/billing/decision-registry.md`. Si está en «Resueltas», se actúa con eso y no se pregunta. Si está en «Pendientes», se la incluye en el próximo cuestionario en vez de redactar otra.
2. **Si no existe, agregarla a «Pendientes»** con el formato del archivo (`### P-<nn> · título`, pregunta cerrada, opciones, recomendación, contexto con PR o Issue). Así sobrevive aunque Gabriel no responda en esta sesión.
3. **Armar el cuestionario.**
   - Máximo 4 preguntas por tanda; si hay más, agruparlas por tema y mandar la siguiente tanda cuando responda.
   - Cada pregunta es cerrada (se contesta eligiendo), con 2 a 4 opciones.
   - La opción recomendada va **primera** y termina en «(Recomendado)».
   - Cada opción dice su consecuencia en una frase (qué se hace, qué se pospone, qué cuesta).
   - Sin jerga ni referencias que Gabriel deba ir a buscar: la pregunta se entiende sola; el link al PR o Artifact va en la descripción de la opción.
4. **Registrar la respuesta** en el mismo turno: mover la entrada de «Pendientes» a «Resueltas» con id `DC-<nn>` siguiente, fecha (Buenos Aires), decisión exacta, quién (Gabriel) y fuente (conversación del día, PR o Issue). Va en el PR que implementa la decisión o, si no hay PR cercano, en un PR `docs/` chico contra `develop` (con la aprobación habitual de commit y push).
5. **Actuar.** Comunicar la decisión a quien la esperaba por el canal de la regla 18 de `docs/context/cell.md` (comentario en el Issue) y seguir sin pedir confirmación adicional.

## Qué NO se pregunta (autorización permanente de Gabriel)
- Avanzar un ticket o una cadena de PRs hasta el merge cuando el CI está verde y la regla de revisión se cumplió (`docs/context/cell.md`, reglas 22 y 23).
- Cerrar los Issues que un PR mergeado resuelve, comentar avance en la épica y etiquetar `epic:*` (skill `cell-on-pr-event`).
- Abrir un `release/*` cuando se cumple la cadencia (skill `cell-release`); el despliegue sigue siendo de Gabriel.
- Corregir CI rojo por causa raíz, traer `develop` con push normal, renumerar migraciones.
- Corregir el manual cuando un cambio lo altera: se hace y Gabriel lo lee en el PR (DC-15).
- Todo lo que ya figure en «Resueltas».
- Decisiones técnicas chicas: las toma y las informa el coordinador (`cell.md`, protocolo de respuesta).

## Qué SÍ se pregunta siempre
Producto, plata y prioridades entre épicas; `contract-break-approved` (solo tras correr `scripts/contract-diff.sh`); cualquier cosa que toque billing (hoy congelado, DC-01); un cambio visible de diseño no aprobado; disparar `update_baselines`; despliegues. Un clasificador de permisos que deniega algo no es una decisión del agente: no se rodea, se le avisa a Gabriel.
