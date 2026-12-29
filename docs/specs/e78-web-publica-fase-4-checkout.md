# E78 fase 4 — Checkout con proveedor intercambiable (Mercado Pago)

Plan y convenciones: [plan](e78-web-publica-plan.md), en especial §5. Bloquean: P15, P16, P17, P18. Decidido: interruptor «cobro online» sin generar deuda, importe de inscripción por oferta, modalidad por oferta, lugar asegurado al acreditarse y enlaces de pago automáticos. Antes de programar: registrar en `docs/billing/decision-registry.md` las decisiones de §5 del plan.

## Depende de
Fase 3 (`CheckoutOrder`). Queda para la fase 6: pagar facturas desde la app con el mismo componente.

## Flujos
Orden habilitada para pagar (según la modalidad, abajo) → resumen (oferta, importe, política de devolución con aceptación) → «Pagar» → pantalla del proveedor → vuelta a la página de estado → la acreditación llega por aviso del proveedor, nunca por la URL de retorno.

| Resultado | Orden | Cuenta | Comprador |
|---|---|---|---|
| Aprobado | `PAID` → `FULFILLED` | se crea si faltaba | correo con comprobante interno (y activación si es cuenta nueva) |
| Pendiente (efectivo, revisión) | `AWAITING_PAYMENT` | sin cambios | correo «estamos esperando tu pago»; se avisa al acreditarse |
| Rechazado o abandonado | `AWAITING_PAYMENT` | sin cambios | puede reintentar sobre la misma orden |
| Intento del proveedor vencido (48 h, D-538) | `AWAITING_PAYMENT` | sin cambios | puede volver a intentar hasta que venza la orden |
| Aprobado después de vencer | se acredita y audita (D-538) | como aprobado | si hay lugar, igual que aprobado; si no, revisión |
| Aprobado sin lugar | `NEEDS_REVIEW` | se crea si faltaba | Administración lo contacta (reprogramar, transferir o devolver) |
| Segundo pago de una orden ya paga | auditado | — | Administración devuelve |
| Devolución o contracargo | `REFUNDED` | se conserva | alerta a Administración; la baja es manual |

La transferencia con comprobante, si se quiere desde el inicio, es otro adaptador con aprobación de Administración.

## Cuándo se ofrece pagar (según la modalidad de la orden)

| Modalidad | Se ofrece pagar | Al acreditarse |
|---|---|---|
| A `DIRECT_PAYMENT` | al confirmar el correo | crea usuario, inscribe y asegura lugar |
| B `APPROVAL_THEN_PAYMENT` | al aprobarse | crea usuario si faltaba, inscribe y asegura lugar |

- Dada una orden B sin aprobar, cuando se pide el pago, entonces el servidor lo rechaza.
- Dada una orden B rechazada, entonces nunca se le puede cobrar.
- Dada una carrera en A, cuando se acredita el pago, entonces queda inscripta con la documentación pendiente, que se completa después; si se rechaza, se resuelve según P16.
- Dado el último lugar pagado por dos personas, entonces una queda inscripta y la otra `NEEDS_REVIEW`.

Antes de implementar la carrera en A, verificar contra el circuito actual cómo se inscribe sin aprobación previa (hoy es obligatoria, D-227).

## Enlace de pago, recordatorios y vencimiento (sin intervención del personal)
El enlace lleva a la pantalla de estado de la orden, con un token propio; cada vez que se toca «Pagar» se crea o reutiliza el intento del proveedor (48 h, D-538). Plazos configurables por instituto; valor inicial propuesto: vence a los 7 días, recordatorios 3 y 1 días antes.

- Dada una aprobación (B) o un correo confirmado (A), entonces el sistema envía solo el correo con el enlace y la fecha de vencimiento.
- Dada una orden sin pagar, cuando llega cada plazo de recordatorio, entonces sale un solo correo por plazo; no sale si ya pagó, venció, se canceló o hay un pago en proceso.
- Dado el vencimiento, entonces la orden pasa a `EXPIRED`, el enlace deja de cobrar, se cancela el intento pendiente, en una carrera se cierra la solicitud y la persona puede volver a inscribirse; el cupo no estaba retenido (P18) y, si lo estuviera, se libera. Se avisa por correo.
- Dado un pago en proceso al vencer, entonces no se vence hasta que el proveedor lo resuelva o caduque su intento.
- Dado el botón «Reenviar» del personal, entonces sale el mismo correo; con «Generar enlace nuevo», el anterior deja de servir y el plazo se reinicia. Ambas quedan auditadas.
- Dado un comprador con el enlace perdido o vencido, cuando pide uno nuevo desde la pantalla de estado, entonces llega al correo registrado (nunca se muestra en pantalla), con límite de pedidos; si la orden venció, solo se renueva si la inscripción sigue abierta y hay lugar.
- Dada la acreditación, entonces se crea el usuario (si faltaba), se inscribe y se confirma por correo sin que nadie haga nada.
- Dado un correo que rebota o no se puede enviar, entonces la orden lo muestra en la bandeja y se alerta.

## Cobro en efectivo o ventanilla
Se registra desde la misma bandeja, como un intento del adaptador manual.

- Dada una orden habilitada para pagar, cuando quien tiene `checkout.register_manual_payment` registra importe, fecha y medio, entonces produce exactamente los mismos efectos que un pago online y queda auditado.
- Dada una orden ya pagada, vencida o sin aprobar, entonces no se puede registrar el cobro.
- Dado un cobro registrado por error, entonces se anula con motivo y la orden pasa a revisión; nunca se borra.
- Dado un Preceptor, entonces por defecto no registra cobros (D-110; ver P17).

Para cursos, hoy D-085 y D-254 limitan el cobro a medios digitales: la decisión nueva de §5 tiene que precisarlo.

Tests: `approvalModeOrderCannotPayBeforeApproval`, `approvalSendsPaymentLinkAutomatically`, `rejectedOrderIsNeverCharged`, `eachReminderIsSentOnce`, `expiredOrderStopsCharging`, `regeneratedLinkInvalidatesPrevious`, `selfServiceLinkGoesOnlyToRegisteredEmail`, `manualPaymentFulfillsLikeOnline`, `directPaymentOnProgramEnrollsWithPendingDocuments`, `lastSeatIsAssignedOnce`; los plazos, con reloj simulado.

## Criterios de aceptación
- Dada una orden A, cuando el comprador paga con los datos mínimos, entonces no se le pide ningún otro dato ni archivo antes del pago; el resto se completa después, con cuenta.
- Dada una orden pendiente o rechazada, cuando abre su pantalla de estado, entonces puede pagar o reintentar desde ahí.
- Dado un pago acreditado, entonces la persona queda con su lugar asegurado, en carreras y cursos.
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
plazos de pago y recordatorios, token de enlace y registro de recordatorios enviados; `payment_attempt`; traslado o vista de los checkouts y eventos de MP existentes sin perder el reproceso de D-554; columnas de pago en `checkout_order`; interruptor.

## Observabilidad
Log por intento y aviso con referencia e id externo; alertas `ALERTA_PASARELA` existentes más orden pagada sin cumplir, `NEEDS_REVIEW` y reconciliación fallida.

## Tests
Contrato común para todo `PaymentGateway` (con un adaptador falso). `duplicateWebhookSettlesOnce`, `invalidSignatureChangesNothing`, `approvedPaymentWithBillingOffCreatesNoInvoice`, `returnUrlDoesNotConfirmPayment`, `approvedPaymentOnFullCourseNeedsReview`, `reconciliationSettlesMissedPayment`; escenarios con paso del tiempo para vencimiento; toda la batería actual de MP sin cambios. ModularityTest.

## Riesgos
Regresión en cobros de cuotas (mitigado por el PR 1 aislado); vender sin lugar (bloqueo al liquidar); sobrecosto de cuotas sin interés (D-362) según la configuración de la cuenta de MP; credenciales de producción en DEV (chequeo al arrancar; DEV solo sandbox).

## Verificación
Compra de prueba en sandbox: aprobada, pendiente, rechazada, aviso repetido y PC apagada durante el aviso.
