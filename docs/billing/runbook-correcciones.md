# Runbook: corregir una operación de billing emitida por error

Cómo se arregla cada error frecuente, con el rol que puede hacerlo. La fuente de las reglas es `docs/billing/decision-registry.md`; el inventario completo está en `docs/billing/saga-and-reversibility-audit.md`.

## Nota de crédito parcial emitida de más (D-091, DC-149)

Una nota de crédito emitida no se anula ni se ajusta con una nota de débito manual. Si el monto fue mayor al correcto:

1. El Director cancela la factura entera por el circuito de cancelación de cuota, que emite la nota de crédito por el saldo restante.
2. Se emite de nuevo la factura correcta por el circuito normal.
3. Si la factura ya estaba pagada, el pago se resuelve antes con su reversa o con un reembolso (D-237, D-296).

Prevención: la pantalla de nota de crédito parcial muestra la diferencia de importes y pide confirmar el monto antes de emitirla.

## Imputación suelta de crédito a la factura equivocada (DC-148)

Pendiente de implementar: la decisión es una operación nueva, solo Director, con motivo y auditoría, que reutiliza la reversión de imputaciones de `PaymentCreditReversal`. Hasta que esté, la única salida es revocar o contracargar el pago de origen.
