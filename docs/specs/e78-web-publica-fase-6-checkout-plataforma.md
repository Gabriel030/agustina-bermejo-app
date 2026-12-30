# E78 fase 6 — El mismo checkout dentro de la plataforma

Plan y convenciones: [plan](e78-web-publica-plan.md). Bloquea: P12.

## Depende de
Fase 4 (`payments`, `PaymentSettlementPort`, componente de checkout).

## Flujos y criterios
1. Un alumno con sesión abre `/catalogo`, elige un curso y compra sin volver a cargar sus datos.
2. Con facturación completa, el mismo componente paga facturas (la pestaña Mercado Pago de D-189).
3. Se prende `FULL` con órdenes web ya pagadas.

- Dado un alumno con sesión, cuando compra un curso, entonces la orden queda ligada a su persona y la inscripción se hace al acreditarse, sin correo de activación.
- Dado un alumno ya inscripto o con una orden vigente para esa oferta, entonces no puede comprar dos veces.
- Dado `FULL` y deuda vencida por encima del tope, entonces la compra de un curso se rechaza igual que hoy (D-553).
- Dado `FULL`, cuando paga facturas, entonces solo en orden desde la más vencida y por el total (D-089, D-138, D-153).
- Dado `FULL` y un curso de pago, entonces conviven Mercado Pago y transferencia con comprobante (D-189).
- Dada una orden web pagada antes de `FULL`, cuando corresponda facturar ese concepto, entonces queda imputada según P12 y no se cobra de nuevo.
- Dado `OFF` y `onlineCheckout` apagado, entonces el catálogo de la app se ve como hoy.

## Patrones
Reutiliza **Strategy** de proveedor y `PaymentSettlementPort` (fase 4): `billing` es el liquidador de `INVOICE`; `checkout`, el de `CHECKOUT_ORDER`. `FulfillmentPolicy` (fase 3) sin cambios. En el front, un solo componente `CheckoutSummary` con origen público o autenticado.

## Datos y contratos
- `POST /me/checkout/orders {offeringType, offeringId}` y `POST /me/checkout/orders/{ref}/payments`.
- `CreateMpPreferenceService` pasa a crear el intento por `payments`, con URLs de retorno parametrizadas.
- `checkout.api`: puerto que informa a `billing` los pagos web pendientes de imputar (`billing` lo consume al emitir); la imputación es síncrona y queda auditada.
- `PaymentMethodAvailability`: separar «disponible para facturas» (`FULL`) de «disponible para compras» (`onlineCheckout`).

## Migración (sin número)
`checkout_order.settled_invoice_id` y restricción de una orden vigente por persona y oferta.

## Observabilidad
Alerta de orden pagada sin imputar después de la corrida de emisión; reporte para Administración de órdenes pagadas y su destino.

## Tests
`studentOrderSkipsActivation`, `duplicatePurchaseIsRejected`, `debtBlockRejectsCoursePurchase`, `preexistingWebPaymentIsNotChargedTwice`, escenario temporal `OFF` → pago web → `FULL` → emisión; suite de billing completa.

## Componentes
`CheckoutSummary` (nuevo, compartido), `TabCursos`/`TabCarreras` existentes con botón de compra. Boceto previo; alinear con #1570 y #2696.

## Verificación
Sandbox en DEV con los tres modos de facturación.
