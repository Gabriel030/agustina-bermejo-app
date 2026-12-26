# Runbook: corregir una operación de billing emitida por error

Cómo se arregla cada error frecuente, con el rol que puede hacerlo. La fuente de las reglas es `docs/billing/decision-registry.md`; el inventario completo está en `docs/billing/saga-and-reversibility-audit.md`.

## Nota de crédito parcial emitida de más (D-091, DC-149)

Una nota de crédito emitida no se anula ni se ajusta con una nota de débito manual. Si el monto fue mayor al correcto:

1. El Director cancela la factura entera por el circuito de cancelación de cuota, que emite la nota de crédito por el saldo restante.
2. Se emite de nuevo la factura correcta por el circuito normal.
3. Si la factura ya estaba pagada, el pago se resuelve antes con su reversa o con un reembolso (D-237, D-296).

Prevención: la pantalla de nota de crédito parcial muestra la diferencia de importes y pide confirmar el monto antes de emitirla.

## Imputación suelta de crédito a la factura equivocada (DC-148)

Solo el Director puede deshacer UNA imputación suelta, con `POST /students/{studentId}/current-account/allocations/{allocationId}/undo` y el cuerpo `{"reason": "..."}` (permiso `billing.undo_account_credit_allocation`). El motivo es obligatorio y queda con el actor y la fecha en la fila de reversa de `payment_allocation`. La factura se reabre (vuelve a pendiente o vencida según su vencimiento original), el crédito vuelve a la cuenta como saldo sin imputar y NO se reimputa solo: después se imputa a la factura correcta con el botón de imputar de siempre. No se puede deshacer una imputación ya deshecha ni una reversa. Todavía no hay pantalla: hasta que haya mockup aprobado se usa el endpoint. Si el error viene del pago de origen, la salida sigue siendo revocarlo o contracargarlo.
