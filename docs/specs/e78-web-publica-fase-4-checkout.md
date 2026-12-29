# E78 fase 4 — Checkout con proveedor intercambiable (Mercado Pago)

Plan y convenciones: [plan](e78-web-publica-plan.md), en especial §5. Sin preguntas pendientes. Decidido: interruptor «cobro online» sin generar deuda, importe de inscripción por oferta, y el pago asegura el lugar en cursos (no en carreras). Antes de programar: registrar las decisiones en `docs/billing/decision-registry.md` (§5 del plan).

## Depende de
Fase 3 (`CheckoutOrder`). Queda para la fase 6: pagar facturas desde la app con el mismo componente.

## Flujos
Correo confirmado → resumen (oferta, importe, política de devolución con aceptación) → «Pagar» → pantalla del proveedor → vuelta a la página de estado → la acreditación llega por aviso del proveedor, nunca por la URL de retorno.

| Resultado | Orden | Cuenta | Comprador |
|---|---|---|---|
| Aprobado | `PAID` → `FULFILLED` | se crea (curso) | correo con activación y comprobante interno |
| Pendiente (efectivo, revisión) | `AWAITING_PAYMENT` | no | correo «estamos esperando tu pago»; se avisa al acreditarse |
| Rechazado o abandonado | `AWAITING_PAYMENT` | no | puede reintentar sobre la misma orden |
| Vencido sin pago (48 h, D-538) | `EXPIRED` | no | enlace para empezar de nuevo |
| Aprobado después de vencer | se acredita y audita (D-538) | se crea | igual que aprobado |
| Aprobado sin lugar en el curso | `NEEDS_REVIEW` | se crea | Administración lo contacta (reprogramar, transferir o devolver) |
| Segundo pago de una orden ya paga | auditado | — | Administración devuelve |
| Devolución o contracargo | `REFUNDED` | se conserva | alerta a Administración; la baja es manual |

Si el dueño quiere cobrar por transferencia con comprobante desde el inicio, es un segundo adaptador (manual) con aprobación de Administración.

## Aprobar antes de cobrar (opcional por oferta)
Excepción a «el curso se paga al preinscribirse», **apagada por defecto**. Las carreras siempre aprueban antes de cobrar (P7), así que el interruptor solo cambia los cursos.

- Dado un curso con la opción apagada, cuando se confirma el correo, entonces se puede pagar en el momento.
- Dado un curso con la opción prendida, entonces la orden queda «En revisión», sin botón de pago.
- Dada la aprobación del personal, entonces el comprador recibe el enlace de pago; el usuario se crea y el lugar se asegura recién al acreditarse.
- Dado el rechazo con motivo, entonces se le avisa y no se le cobra nada.
- Dado que el curso se llenó mientras estaba en revisión, entonces no se le ofrece pagar y se le informa.
- Dado un cambio de la opción, entonces las órdenes ya creadas siguen con la regla que tenían al crearse.

La orden copia `approveBeforePayment` al crearse; estados: `CONFIRMED → AWAITING_APPROVAL → AWAITING_PAYMENT`. Tests: `courseWithApprovalCannotPayBeforeApproval`, `rejectedOrderIsNeverCharged`, `approvalDoesNotHoldSeat`.

## Criterios de aceptación
- Dado un curso, cuando el comprador paga con los datos mínimos, entonces no se le pide ningún otro dato ni archivo antes del pago; el resto se completa después, con cuenta.
- Dada una orden pendiente o rechazada, cuando abre su pantalla de estado, entonces puede pagar o reintentar desde ahí.
- Dado un curso, cuando se acredita el pago, entonces la persona queda con su lugar asegurado; en una carrera el pago llega después de aprobada la documentación y no asegura lugar.
- Dado `onlineCheckout` apagado, entonces no hay botón de pago y la preinscripción funciona como en la fase 3.
- Dado facturación `OFF` y `onlineCheckout` prendido, cuando se aprueba el pago, entonces no se crea factura, deuda ni movimiento de cuenta corriente, y la orden queda pagada.
- Dado el mismo aviso recibido tres veces, entonces hay un pago, una cuenta y una inscripción.
- Dado un aviso con firma inválida, entonces no cambia nada.
- Dado un monto aprobado distinto del de la orden, entonces se registra lo cobrado y se audita (criterio de D-537); si es menor, la orden va a `NEEDS_REVIEW`.
- Dado que el visitante abre la URL de éxito sin haber pagado, entonces ve «pendiente».
- Dado el importe, entonces lo calcula el servidor; el cliente no lo envía.
- Dado un aviso perdido, cuando corre la reconciliación, entonces la orden se resuelve.
- Los pagos de cuotas existentes con Mercado Pago siguen funcionando igual.

## Patrones
- **Puerto y adaptador / Strategy** para el proveedor: se **extiende** `PaymentGateway` (D-082), que hoy Mercado Pago no implementa, y se lo muda a `payments`. `PaymentGatewayRegistry` resuelve por código; agregar un proveedor es un adaptador nuevo (D-364).
- **Inversión de dependencia** `PaymentSettlementPort` por tipo de sujeto (`CHECKOUT_ORDER`, `INVOICE`), síncrona y en la misma transacción.
- **Anti-corruption layer**: estados propios (D-082), se guarda el estado crudo.
- Checkout alojado por el proveedor (redirección): el instituto no ve datos de tarjeta y la CSP no cambia.

## Entrega en tres PR
1. Mover puerto, adaptador de MP, verificación de firma y eventos a `payments`, con `billing` implementando el puerto de liquidación; **sin cambio de comportamiento**, misma URL `/payments/mp-webhook` y mismas referencias externas.
2. Órdenes pagables y reconciliación.
3. Pantallas e interruptor.

## Datos y contratos
```
PaymentAttempt(id, subjectType, subjectReference UUID, gatewayCode, externalCheckoutId,
  externalPaymentId único?, amount Money, status, rawStatus, createdAt, expiresAt)

PaymentGateway: createOnlineCheckout(OnlineCheckoutRequest{reference, title, amount, returnUrls, expiresAt})
                parseAndVerifyWebhookNotification(request) · findPayment(externalId | reference)
PaymentSettlementPort: supports(subjectType) · settle(reference, ApprovedPayment) · reverse(reference, reason)
```
`POST /public/checkout/orders/{publicReference}/payments` → `{redirectUrl}` (idempotente mientras el intento siga vigente; el enlace se entrega al correo confirmado). Importe: `OfferingPage.webEnrollmentFee: Money?`, propio de cada oferta; sin importe, la oferta no ofrece pago.

Credenciales: hoy `MP_ACCESS_TOKEN` y `MP_WEBHOOK_SECRET` por variable de entorno; se mantienen así por instalación. `onlineCheckout` se prende desde el panel de medios de pago y no depende de `BillingMode.FULL`.

## Migración (sin número)
`payment_attempt`; traslado o vista de los checkouts y eventos de MP existentes sin perder el reproceso de D-554; columnas de pago en `checkout_order`; interruptor.

## Observabilidad
Log por intento y aviso con referencia e id externo; alertas `ALERTA_PASARELA` existentes más orden pagada sin cumplir, `NEEDS_REVIEW` y reconciliación fallida.

## Tests
Contrato común para todo `PaymentGateway` (con un adaptador falso). `duplicateWebhookSettlesOnce`, `invalidSignatureChangesNothing`, `approvedPaymentWithBillingOffCreatesNoInvoice`, `returnUrlDoesNotConfirmPayment`, `approvedPaymentOnFullCourseNeedsReview`, `reconciliationSettlesMissedPayment`; escenarios con paso del tiempo para vencimiento; toda la batería actual de MP sin cambios. ModularityTest.

## Riesgos
Regresión en cobros de cuotas (mitigado por el PR 1 aislado); vender sin lugar (bloqueo al liquidar); sobrecosto de cuotas sin interés (D-362) según la configuración de la cuenta de MP; credenciales de producción en DEV (chequeo al arrancar; DEV solo sandbox).

## Verificación
Compra de prueba en sandbox: aprobada, pendiente, rechazada, aviso repetido y PC apagada durante el aviso.
