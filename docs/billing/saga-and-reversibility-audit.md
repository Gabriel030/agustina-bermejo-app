# Auditoría de sagas y reversibilidad de billing (E58, fase A)

> Verificado: 2026-12-19 sobre `origin/develop`. Solo documentación: ningún código de producción ni migración cambió.
> Insumos leídos: issue #2443, `decision-registry.md` (filtrado por reversibilidad, no entero), `policy-catalog.md` (solo índice de momentos), ADR 0003 y 0006, y el código de `billing/`, `shared/event/`, `enrollment/`, `dataimport/`.
> **Alcance honesto:** `billing/` tiene 2.250 archivos. Verifiqué en código lo que lleva `archivo:línea`. Lo que dice **NO VERIFICADO** es inferencia o lectura parcial, y hay que confirmarlo en la fase C antes de implementar. Tres investigadores de apoyo se cortaron por límite de uso de la API sin entregar nada, así que ningún dato de este informe viene de ellos.
> **Decisiones:** nada de esto contradice una decisión D-xxx. Las propuestas respetan D-091 (la factura no se edita), D-165 (no existe condonación), D-183 (registrar, imputar y levantar suspensión siguen síncronos) y D-206 (revocar un pago es solo del director). Donde una propuesta toca una de ellas se lista como decisión del dueño (sección 3).

## Resumen ejecutivo

1. **No hace falta una saga ni un orquestador formal.** Cada operación económica corre dentro de una única transacción de base de datos (`BillingOperationPipeline`), que guarda los eventos en `event_publication` en esa misma transacción. Lo que cruza módulos son efectos posteriores, idempotentes, entregados por outbox con reintento. Eso es "transacción única + outbox + idempotencia", y ya existe una reconciliación nocturna parcial.
2. **Las compensaciones ya son operaciones de negocio** (nota de crédito, cancelación, revocación de aprobación, contracargo y su reversión, reembolso), no pasos de una saga. Lo que falta no es orquestación sino **cobertura de la red de seguridad**: reproceso del dead-letter, reconciliación más amplia y reversa masiva de una corrida errónea.
3. **Las cinco brechas más graves** están en la sección 2.3 (G1 a G5).

---

## Parte 1. Sagas

### 1.1 Mecanismos que sostienen la consistencia

| Mecanismo | Evidencia | Qué garantiza |
|---|---|---|
| Pipeline de operaciones en una transacción | `billing/operation/BillingOperationPipeline.java:24` y `:29` (`@Transactional`), `:63` publica los eventos de dominio dentro | Validación, efecto y registro del evento commitean juntos o ninguno |
| Autorización diferida del director | `BillingOperationPipeline.java:46` abre la solicitud y devuelve `AwaitingAuthorization`; al aprobar, `AuthorizationRequestDecider.java:38` reanuda en transacción propia | La operación no queda a medias: o está pendiente de aprobación (sin efecto) o se ejecuta entera |
| Outbox de Spring Modulith | `application.properties:249-250` (`republish-outstanding-events-on-restart=true`, `completion-mode=delete`) | Entrega al menos una vez después del commit |
| Reenvío periódico | `shared/event/EventPublicationResubmissionJob.java`: cada 5 min reenvía publicaciones de más de 5 min, y desde la hora sin completar escribe `log.error` | Un listener caído se reintenta solo |
| Dead-letter | `shared/event/EventPublicationAttemptLedger.java` mueve a `event_publication_dead_letter` tras 100 intentos (`max-attempts:100`, V171) | El evento venenoso deja de reintentarse |
| Reconciliación nocturna (solo detecta) | `billing/run/operation/AccountConsistencyScanner.java:20-27`, `billing/run/domain/AccountConsistencyCheck.java` (6 chequeos), paso `AccountConsistencyBillingRunStep` | Alerta de cuentas inconsistentes; no repara |
| Idempotencia por `Idempotency-Key` | 11 handlers: cobro en caja (`StudentPaymentController.java:54`), comprobantes (`BankTransferReceiptSubmissionController.java:52`, `:77`), reembolsos (`RefundController.java:58`, `:73`), nota de crédito (`CreditNoteController.java:54`), pago anual (`AnnualUpfrontRequestController.java:44`, `AnnualUpfrontCashPaymentController.java:40`), ad-hoc (`EnrollmentAdHocInvoiceController.java:40`, `:52`), aprobar borradores (`MonthlyInvoiceRunController.java:101`) | Reintento del cliente no duplica |
| Unicidad en base | clave de cargo (`ChargeKey`, chequeo I-05), `V97__program_application_admission_invoice.sql:3`, `V98__program_enrollment_admission_application.sql:14` | Una factura por cargo, una inscripción por solicitud |
| Locks | `MercadoPagoWebhookRegistration.java:49` (advisory lock por pago MP), `SubjectLockSequence`, `InvoiceLockingService`, `findLockedBy...` en listeners | Dos hilos no registran dos veces el mismo pago |
| Estado como guarda | `payment/domain/PaymentStatusStateMachine.java:25-27`, `InvoiceDocumentStatusStateMachine`, `InvoicePaymentStatusStateMachine` | Un segundo intento sobre lo ya revertido se rechaza con 409 |

### 1.2 Inventario de operaciones de varios pasos

`BillingOperationType` (`billing/operation/BillingOperationType.java`) enumera 37 operaciones. Todas pasan por el pipeline salvo los jobs y webhooks, que se listan aparte.

| # | Operación | Pasos y transacción | Si falla el paso N / no llega el evento | Idempotencia | ¿Compensación? |
|---|---|---|---|---|---|
| 1 | **Cobro en caja** (`REGISTER_PAYMENT`) | Validar, crear pago, asiento de crédito, imputar a facturas, levantar suspensión: una transacción (D-183) | Rollback total. Los avisos (listener `notification`) se reintentan | `Idempotency-Key` en el controller | Revocación de aprobación (ver G3) |
| 2 | **Comprobante de transferencia**: subir, aprobar, rechazar | Subir (`SUBMIT_BANK_TRANSFER_RECEIPT`) y aprobar (`APPROVE_BANK_TRANSFER_RECEIPT_PAYMENT`) son transacciones separadas por diseño (hay revisión humana en el medio) | Si la aprobación falla, el comprobante sigue `PAYMENT_UNDER_REVIEW` y se puede reintentar | Key al subir; la aprobación se guarda con el estado del comprobante | Revocación de aprobación + reembolso |
| 3 | **Webhook de Mercado Pago** | `MercadoPagoWebhookRegistration.java:36-48`: verificar firma, lock por pago, ver si ya está acreditado, consultar a MP, buscar checkout, registrar pago e imputar: una transacción | Si MP o la base fallan, el aviso se guarda crudo y `MpWebhookReceivedEventReprocessingJob` (cron cada 10 min) lo reprocesa. Pago sin checkout: alerta `ALERTA_PASARELA` y registro `unmatched` | `isMercadoPagoPaymentRegistered` bajo lock; test `MercadoPagoWebhookConcurrencyIT` | Contracargo (lo registra la pasarela, D-206) |
| 4 | **Imputación de pagos** (automática y manual `current-account/allocations`) | Dentro de la transacción del cobro. D-376 guarda el origen de cada imputación (`payment_allocation_source`) | Rollback total | Estado de la factura y saldo de la cuenta bajo lock | Reversión de imputaciones al revocar o contracargar (D-094) |
| 5 | **Emisión mensual de cuotas** | `MonthlyInstallmentRowProcessor.java:60-129`: **una transacción `REQUIRES_NEW` por fila**; `BillingRunRecorder.java:41-71` registra la corrida en transacciones propias | Falla de una fila no frena al resto. Queda en el ítem de la corrida y `FailedInvoiceRetryJob` o `POST .../items/{itemId}/retries` la reintenta | `ChargeKey` único + política `MonthlyInstallmentNotAlreadyIssuedPolicy` | Por fila: cancelación con NC. **No hay reversa por lote** (G4) |
| 6 | **Recargos por mora (nota de débito)** | `LateFeeIssuer.java:51` y `LateFeeCorrectionIssuer.java:83` abren transacción propia; paso `LateFeeAccrualStep` de la corrida nocturna | Falla de una factura no frena a las demás; la corrida la reintenta la noche siguiente | Invariantes I-11a a I-11j (un día cubierto por una sola ND) | NC de anulación (D-291, D-290) y de corrección por baja (D-375); reposición al revertir un pago (D-414) |
| 7 | **Reembolso por lista de espera vencida** (#2402) | `WaitlistExpiryRefundListener.java:24` (`@ApplicationModuleListener`) llama a `WaitlistExpiryRefundRequester.java:52`; el pedido de NC usa `WaitlistExpiryCreditNoteRequester.java:45` (`REQUIRES_NEW`). Queda en modo REVIEW (solicitud de autorización) | Si el listener falla, el outbox reintenta. Verificado (E58 P5, `WaitlistExpiryRefundRedeliveryIT`): el mismo evento entregado dos veces y un reenvío con otro `eventId` dejan una sola orden de devolución y una sola solicitud; un corte después de pedir la devolución deshace la orden y la marca de `processed_effect` juntas, y la reentrega converge. La protección es en capas (`ProcessedEffectGuard`, clave de idempotencia, elegibilidad y plan de devolución) | Verificado en `WaitlistExpiryRefundRedeliveryIT` (sabotaje: sin guarda, sin clave y sin elegibilidad el test falla) | Rechazo de la solicitud del director (D-313: el saldo a favor se imputa) |
| 8 | **Reembolso** (`ISSUE_REFUND`, `COMPLETE_REFUND`, `FAIL_REFUND`) | Pedir reserva crédito (`PendingRefundReservedAccountCredit`), el director aprueba, el administrativo completa o falla la devolución externa | La devolución externa (transferencia bancaria) ocurre **fuera del sistema**; el sistema solo registra completado o fallido (`FAIL_REFUND` libera la reserva; **NO VERIFICADO** que sea `ReleasedRefundCreditAllocator.java:38` (`REQUIRES_NEW`), lo deduje por el nombre) | Key al pedir; estado `REQUESTED`/`APPROVED`/`COMPLETED`/`FAILED` | `FAIL_REFUND`. Un reembolso ya completado no se deshace |
| 9 | **Notas de crédito y cancelación de factura** | `CANCEL_INVOICE` / `ISSUE_CREDIT_NOTE` por el pipeline; si requieren director, quedan en la bandeja (`authorization-requests`) y no vencen (D-253) | Si la factura cambió entre el pedido y la aprobación, se rechaza sola al aprobar (D-253) | Key en NC; estado de la factura | La propia NC es la compensación. Una NC emitida no se anula (D-091) |
| 10 | **Baja con efecto en cuenta** (`CANCEL_INVOICES_AFTER_WITHDRAWAL`, `SuspendedEnrollmentClosureService.java:73`, `CourseEnrollmentWithdrawalAtCourseEndService.java:49`) | Cancelar facturas impagas posteriores, anular matrícula del año siguiente (D-300), corregir recargos (D-375, D-400): partes con transacción propia | Verificado (E58 P5, `LaterChargesCancellationOnWithdrawalRedeliveryIT`): la baja, la cancelación de períodos posteriores (notas de crédito, movimientos de cuenta) y el cierre de descuentos van en la misma transacción; un corte posterior deshace todo y el reintento converge. Doble disparo: la solicitud administrativa no se duplica y la cancelación del director no emite notas de más. Baja por mora al fin del curso: `CourseEnrollmentWithdrawalAtCourseEndRedeliveryIT` (cada inscripción en `REQUIRES_NEW`: un corte deshace baja y evento, la siguiente corrida converge; el evento de cierre repetido no duplica el historial). Variante de programa de `SuspendedEnrollmentClosureService`: verificada en `SuspendedProgramEnrollmentClosureRedeliveryIT` (cada inscripción en `REQUIRES_NEW`: un corte tras la baja deshace baja y evento, la corrida siguiente converge y una tercera no repite; el evento de cierre repetido no duplica el historial). La baja por mora no cancela facturas ni emite notas de crédito (`LaterChargesCancellationOnWithdrawal` solo actúa con causa `VOLUNTARY`): el test comprueba que no se crean notas ni movimientos de cuenta | Verificado en los tres ITs (sabotaje: sin filtro de solicitud pendiente, con `REQUIRES_NEW`, sin chequeo de estado y tragando la falla, los tests fallan); P5b: sin `REQUIRES_NEW` por inscripción de programa fallan los dos tests nuevos, y con `REQUIRES_NEW` en la NC de admisión o sin atrapar por solicitud falla el corte de la fila 12 | NC de cancelación aprobada por el director (D-204, D-237) |
| 11 | **Admisión: pago de la matrícula crea la inscripción** | `ProgramEnrollmentAdmissionPaymentListener.java:37` (`@ApplicationModuleListener`) lee con lock y llama a `enrollOnce` | Si falla, el outbox reintenta | **Sí**: `findLockedBy...`, índices únicos V97 y V98 | La inscripción se da de baja por el circuito académico |
| 12 | **Vencimiento de solicitud de admisión** (`AdmissionApplicationExpiryJob`, 00:20) | Anula factura con NC automática (D-529) y cancela la solicitud | Verificado (E58 P5b, `AdmissionApplicationExpirationIT`): cada solicitud va en su propia transacción (`AdmissionApplicationExpiration.expireWhenAdmissionClosedAndUnpaid`, el job atrapa por solicitud). Un corte tras la NC deshace NC, movimientos de cuenta y estado de esa solicitud, las demás siguen, y la corrida siguiente converge con una NC por factura. Doble disparo: `aSecondRunLeavesASingleCreditNoteAndASingleStateChange` y `twoConcurrentRunsExpireTheApplicationExactlyOnce` | D-418: solo `PENDING`/`OVERDUE` sin comprobante pendiente | Pago posterior queda a favor (D-418) |
| 13 | **Cambio de precio, plan, descuento** (`CHANGE_PRICE`, `REVOKE_STUDENT_DISCOUNT`, `CHANGE_ENROLLMENT_BILLING_TEMPLATE`) | Una transacción; el precio tiene versiones y `ActivateDuePriceVersionsJob` activa cada una con `REQUIRES_NEW` (`PriceVersionActivator.java:43`) | Una versión que falla no frena a las otras | Versionado: `CANCEL_PRICE_VERSION` antes de que entre en vigor | Lo ya emitido no cambia (D-238: sin retroactivo); se corrige con NC por error de facturación |
| 14 | **Importación inicial (billing OFF)** | `dataimport/`: lote con `ImportBatchCreator.java:50` que exige billing `OFF` (`BillingModeNotOffException`) | Falla a mitad: el lote queda registrado con su progreso (`ImportBatchProgressRecorder`) | Por lote | **Sí**: `RollbackImportBatchService`, `ImportRollbackPreviewer`, `ImportRollbackBlockedException` |
| 15 | **Importación en modo espejo** | **No existe.** ADR 0006: estado "propuesto", formato de importación sin definir, implementación bloqueada | n/a | n/a | Cuando se implemente debe nacer con rollback (G6) |
| 16 | **Outbox de eventos** | Ver 1.1 | Dead-letter sin reproceso (G1) | Al menos una vez; listeners deben ser idempotentes (ADR 0003) | Replay manual inexistente |

### 1.3 Conclusión fundada

**Alcanza con transacción única + outbox + idempotencia + reconciliación.** Una saga formal agregaría una máquina de estados distribuida donde hoy no hay procesos distribuidos:

- Hay **una sola base y una sola aplicación** por instituto (ADR 0003). Las operaciones económicas no llaman a otro sistema dentro de su transacción, con dos excepciones: el webhook consulta a Mercado Pago (G5) y el reembolso se ejecuta por fuera (fila 8).
- Lo que cruza módulos es **solo efectos posteriores idempotentes** (D-183), entregados por outbox. Ninguno es un paso intermedio de una operación económica.
- Los pasos "por fila" (filas 5, 6, 13) usan `REQUIRES_NEW` a propósito: cada fila es independiente y el reintento es idempotente por `ChargeKey`. No es un estado a medias, es un lote parcial con registro por ítem.
- La compensación ya existe como **operación de negocio auditada** (NC, cancelación, revocación, contracargo).

**Cuándo sí haría falta una saga:** si la importación en espejo o una pasarela nueva obligan a escribir en un sistema externo dentro de la operación, o si una operación futura necesita dos commits dependientes (el reembolso externo es el caso más cercano). Hoy se resuelve con estados `REQUESTED` → `COMPLETED`/`FAILED`.

**Lo que sí falta** es la red de seguridad: ver brechas G1, G2 y G4.

---

## Parte 2. Reversibilidad

### 2.1 Matriz

Leyenda: ✅ existe y está probada · 🟡 existe, falta verificar o probar · ❌ brecha.

| Operación | Quién | Qué crea | Cómo se revierte | NO se revierte | Riesgo si salió mal | Test |
|---|---|---|---|---|---|---|
| Cobro en caja | administrativo, director | pago `APPROVED`, asiento de crédito, imputaciones, recibo | 🟡 Revocación de aprobación (`POST /payments/{id}/approval-revocation`, solo director, motivo, D-094, D-206): pago a `REJECTED`, imputaciones revertidas, recibo anulado | El pago nunca se borra. Con reembolsos pendientes se bloquea (409 `PAYMENT_HAS_PENDING_REFUND`, D-427) | Alto: dinero mal registrado | `PaymentReversalIT`, `PaymentReversalConcurrencyIT`. **Ver G3**: la operación se llama `REVOKE_BANK_TRANSFER_APPROVAL` |
| Aprobar comprobante | administrativo, director | pago `APPROVED` | ✅ Revocación (igual que arriba) y rechazo si sigue en revisión | Idem | Alto | `PaymentReversalIT` |
| Pago por Mercado Pago | sistema (`MERCADO_PAGO_WEBHOOK`, D-558) | pago e imputación | ✅ Contracargo (`POST /payments/{id}/chargebacks`, siempre por el total, D-262) y su reversión (`/chargebacks/{id}/reversal`) | Un pago acreditado por error de la pasarela solo se corrige con contracargo | Alto | `MercadoPagoWebhookConcurrencyIT`, `MpWebhookReceivedEventReprocessingIT`, `PaymentReversalIT` |
| Imputación manual a cuenta corriente | administrativo | imputaciones | 🟡 Se corrige revocando el pago de origen (D-094). **NO VERIFICADO** que exista deshacer una imputación suelta sin revocar el pago | — | Medio | **NO VERIFICADO** |
| Reembolso | alumno pide, director aprueba, administrativo completa | partes de reembolso, reserva de crédito | ✅ `FAIL_REFUND` libera la reserva; rechazo del pedido | **Un reembolso `COMPLETED` no se deshace**: la plata salió del banco | Alto, irreversible | `AbstractRefundIT`, `RefundCreditReservationIT` |
| Nota de crédito | administrativo propone, director aprueba | NC, baja del saldo, libera la clave del cargo (D-202) | ❌ **Una NC no se anula (D-091)**. Un error de monto de más se corrige con otra nota de débito de ajuste o reemisión por el circuito normal (D-202). **NO VERIFICADO** el camino exacto de "NC emitida de más" | La NC emitida | Medio | **NO VERIFICADO** |
| Cancelación de factura | administrativo propone, director aprueba | NC por el total impago, estado `CANCELLED` (D-127) | Reemisión por el circuito normal tras liberar la clave (D-202) | La factura cancelada no se reabre (D-252) | Medio | `InvoiceCancellation*` (**NO VERIFICADO** nombres) |
| Condonación | — | **No existe** (D-165) | Toda reducción de deuda es NC aprobada por el director | — | — | Verificado: no encontré camino `WAIVED` salvo D-143 (explícito del director). **NO VERIFICADO** a fondo |
| Emisión mensual de cuotas | job, `manual-issuances` | facturas emitidas | 🟡 Por factura: cancelación con NC. Borradores: descarte por lote (`draft-invoices/discards`) | ❌ **Facturas ya emitidas: no hay anulación por lote** (`InvoiceCancellationController.java:41` es por `invoiceId`) | Alto: un error de código en la corrida emite miles de facturas | Simulación obligatoria previa (política `MANUAL_ISSUANCE_REQUIRES_SIMULATION`), tests de corrida. Sin test de reversa masiva |
| Recargo (nota de débito) | job | ND de mora | ✅ NC de anulación por pago (D-291), corrección por baja (D-375), reposición (D-414) | La ND emitida no se edita | Medio | Invariantes I-11a a I-11j (solo en tests, ver G2) |
| Matrícula, matrícula adelantada | job, administrativo | factura, inscripción | Anulación (D-533) por el director; la anticipada pagada no se anula | Matrícula pagada | Medio | **NO VERIFICADO** |
| Pago anual por adelantado | alumno, administrativo | solicitud, factura | `discard` de la solicitud; cobro en caja con la reversa de arriba | Solicitud confirmada | Medio | `AnnualUpfrontCashPaymentIT` |
| Descuentos, becas | director | descuento en facturas futuras | ✅ `REVOKE_STUDENT_DISCOUNT`, cierre de definición | Lo ya emitido no cambia (D-238, D-416) | Bajo | **NO VERIFICADO** |
| Cambio de precio | director | versión de precio | ✅ `CANCEL_PRICE_VERSION` antes de la vigencia | Después de la vigencia, solo versión nueva | Medio | **NO VERIFICADO** |
| Cambio de plan de pago / plantilla | alumno, director | plan | 🟡 Nuevo cambio por el flujo de autorización (D-556) | Facturas emitidas con el plan viejo | Medio | **NO VERIFICADO** |
| Excepción de bloqueo por deuda | director | excepción con vencimiento | ✅ `POST /debt-block-exceptions/{id}/revoke`, vence sola (`ExpireDueDebtBlockExceptionsJob`) | — | Bajo | **NO VERIFICADO** |
| Marca «paga por fuera» (D-563, #2407, ya en develop) | importación inicial (`MirrorPayerImportDefinition`) | fila `mirror_external_payer` (V584) con motivo, autor y fecha, más auditoría `MIRROR_EXTERNAL_PAYER_MARKED` | ✅ `MirrorExternalPayerRecorder.endMark` (`:87-96`) cierra la marca con `ended_at` y `end_reason` y audita `MIRROR_EXTERNAL_PAYER_UNMARKED`; la fila nunca se borra. **NO VERIFICADO** qué endpoint o pantalla la invoca y quién puede | La marca no genera deuda ni cobro, así que no hay plata que deshacer | Bajo | `DataImportMirrorPayersIT`, `MirrorPayerImportDefinitionTest`. **NO VERIFICADO** un test de `endMark` |
| Importación inicial | administrativo | cursadas, notas, saldos | ✅ Rollback de lote con previsualización | Rollback bloqueado en ciertos casos (`ImportRollbackBlockedException`, **NO VERIFICADO** cuáles) | Alto | `dataimport` (**NO VERIFICADO** nombres) |
| Importación en espejo | — | No existe (ADR 0006) | — | — | — | — |

### 2.2 Qué NO tiene arreglo (hay que decírselo al dueño)

1. **Un reembolso completado**: el dinero salió. Solo se mitiga con control previo (preview, aprobación del director).
2. **Una NC emitida**: por D-091 no se anula; el error se corrige emitiendo el cargo correcto.
3. **Una factura cancelada**: no se reabre (D-252); se emite una nueva.
4. **Una factura pagada** que se da de baja: no se devuelve (D-237, D-296) salvo por reembolso.

### 2.3 Brechas y corrección mínima

| ID | Brecha | Evidencia | Corrección mínima |
|---|---|---|---|
| ❌ **G1** | **El dead-letter no tiene reproceso ni alerta humana.** Un evento que agota 100 intentos se mueve a `event_publication_dead_letter` y nadie lo vuelve a enviar; el único aviso es un `log.error`. Además el ADR 0003 describe solo el reenvío al reiniciar y no menciona el job ni el dead-letter | `EventPublicationAttemptLedger.java` (solo escribe), `EventPublicationResubmissionJob.java`, V171, V527 (renombre manual por SQL) | Endpoint o comando de replay con motivo y auditoría + métrica y alerta sobre filas en dead-letter + actualizar ADR 0003 |
| ❌ **G2** | **La reconciliación de producción cubre 6 de unas 19 invariantes.** Las otras (I-03 imputación mayor al total, I-04 pagada sin cobertura, I-09 total vs saldo + imputaciones + NC, I-17 historiales, I-18 publicaciones pendientes, y las de recargos I-11) solo corren en tests | `AccountConsistencyCheck.java:6,16,23,29,40,48` frente a `BillingInvariantChecker` (en `src/test`) | Promover esas consultas a `AccountConsistencyCheck`. Solo detectar y alertar, nunca reparar solo |
| ❌ **G3** | **Cobro en caja cargado por error: la reversa se llama `REVOKE_BANK_TRANSFER_APPROVAL`.** La máquina de estados permite revocar desde `APPROVED` sin mirar el medio (`PaymentStatusStateMachine.java:27`) y la operación no filtra por método en lo que leí (`RevokeBankTransferApprovalOperation.java:64`), pero **NO VERIFICADO** que un pago en caja efectivamente se revoque ni que haya un test | `PaymentReversalEvaluator.java:52-62` | Un test de `PaymentReversalIT` con pago en caja. Si falla, ampliar la operación; si pasa, renombrar a algo neutro (identificador en inglés) |
| ❌ **G4** | **No hay reversa por lote de una corrida errónea.** Un error de código en la emisión mensual o de recargos se corrige factura por factura, cada una con su NC y, si corresponde, aprobación del director. No existe "anular la corrida X" para facturas ya emitidas | `InvoiceCancellationController.java:41`; solo los borradores tienen descarte por lote (`MonthlyInvoiceRunController.java:107`) | Anulación por lote de una corrida con una sola aprobación del director, con previsualización, reutilizando `CANCEL_INVOICE`. Requiere decisión del dueño (Q1) |
| ❌ **G5** | **Idempotencia sin clave en las reversas.** Aprobar o rechazar comprobante, revocar, contracargo, completar o fallar reembolso, aprobar solicitudes de autorización y cancelar facturas no llevan `Idempotency-Key`. Hoy los frena la máquina de estados (409 al segundo intento), lo que es seguro pero depende de cada guarda | Solo 11 handlers lo declaran (1.1) | Test por operación que pruebe que el segundo intento no duplica efecto. Agregar la clave solo donde el test falle |
| 🟡 **G6** | La importación en espejo de facturas y pagos no existe (ADR 0006). La marca «paga por fuera» sí está en develop y es reversible (`MirrorExternalPayerRecorder.java:87-96`), pero no verifiqué quién puede cerrarla ni que `endMark` tenga test | ADR 0006, `ImportBatchCreator.java:50`, V584 | Exigir rollback desde el diseño cuando se implemente la importación; verificar el permiso y agregar test de `endMark` |
| 🟡 **G7** | **El webhook consulta a Mercado Pago dentro de una transacción con advisory lock**, así que un MP lento retiene la conexión y el lock. Es riesgo de disponibilidad, no de consistencia: el job de reproceso cada 10 min lo cubre | `MercadoPagoWebhookRegistration.java:36-49` | Medir antes de tocar (regla de caché del proyecto: solo con medición). Si hace falta, consultar a MP antes de abrir la transacción |
| ✅ **G8** | Reembolso por lista de espera (fila 7) y baja con efecto en cuenta (fila 10): verificados con tests de doble entrega y de corte a mitad (E58 P5); sin defecto. Queda la fila 12 y la variante de programa de `SuspendedEnrollmentClosureService` | ver tabla 1.2 | `WaitlistExpiryRefundRedeliveryIT`, `LaterChargesCancellationOnWithdrawalRedeliveryIT`, `CourseEnrollmentWithdrawalAtCourseEndRedeliveryIT` |

### 2.4 Escenarios de error pendientes de probar (fase D)

1. Cobro en caja revocado (G3).
2. Evento de billing entregado dos veces a cada listener con efecto de estado (fila 7, 11, 12).
3. Corrida mensual cortada a mitad y reintentada: sin duplicados.
4. Dead-letter: evento agotado y replay (tras G1).
5. Doble disparo de cada reversa (G5).
6. Reconciliación detecta cada invariante nueva (G2).

---

## 3. Decisiones que necesita del dueño

### Q1. Reversa masiva de una corrida errónea
- **Contexto:** una corrida mensual o de recargos con un bug emite miles de facturas o notas de débito. Hoy cada una se cancela con su NC y su aprobación (D-253: la bandeja no vence).
- **Pregunta:** ¿se habilita anular una corrida entera con una sola aprobación del director?
- **Opciones:** (a) sí, por lote con previsualización y motivo único; (b) no, se sigue una por una; (c) solo para corridas del día.
- **Recomiendo (a)** porque D-165 ya exige NC aprobada por el director y el lote conserva eso (una aprobación, N NC, todas auditadas), y hoy no hay otra salida si el error es de código (`InvoiceCancellationController.java:41`, solo por factura).
- **Mientras tanto:** se cancela por factura y se documenta el procedimiento en el runbook.

### Q2. Qué hacer con el dead-letter
- **Contexto:** eventos agotados quedan sin reproceso (G1).
- **Pregunta:** ¿replay manual con auditoría o automático?
- **Opciones:** (a) manual con motivo y auditoría; (b) automático con tope; (c) solo alerta.
- **Recomiendo (a)** porque un evento que agotó 100 intentos suele tener causa que hay que mirar, y reintentarlo sin mirar repite el fallo.
- **Mientras tanto:** alerta y revisión por SQL, como en V527.

### Q3. Reconciliación: ¿repara o solo avisa?
- **Contexto:** hoy solo detecta (`AccountConsistencyScanner.java:20`).
- **Pregunta:** ¿se permite corregir sola una inconsistencia?
- **Opciones:** (a) solo avisa; (b) repara las de saldo derivado; (c) repara todas.
- **Recomiendo (a)** porque corregir en silencio contradice D-076 ("nunca se recorta en silencio") y D-091.
- **Mientras tanto:** solo avisa.

### Q4. Revocar un cobro en caja cargado por error
- **Contexto:** D-206 limita revocar una aprobación al director, pensada para transferencias; el caso de caja no está dicho (G3).
- **Pregunta:** ¿el cobro en caja se revoca con el mismo circuito (solo director, con motivo)?
- **Opciones:** (a) mismo circuito; (b) el administrativo puede revocar el mismo día; (c) no se revoca, se reembolsa.
- **Recomiendo (a)** porque coincide con D-094 y D-206 y no abre un camino nuevo con plata.
- **Mientras tanto:** se asume (a) y se verifica con un test.

### Q5. Quién puede cerrar la marca «paga por fuera»
- **Contexto:** la marca ya está en `develop` (#2407, D-563) y `endMark` existe con auditoría (`MirrorExternalPayerRecorder.java:87-96`). No verifiqué qué rol puede invocarlo.
- **Pregunta:** ¿quién puede cerrar una marca puesta por error?
- **Opciones:** (a) solo el director, con motivo; (b) administrativo y director; (c) solo por rollback del lote de importación.
- **Recomiendo (a)** por consistencia con D-165 y D-206: es el rol que ya decide las correcciones con efecto en la cuenta.
- **Mientras tanto:** queda como está; se verifica el permiso actual en P6.

---

## 4. Plan de implementación (fase C)

Cada paquete ≤ 100k tokens y toca archivos distintos. Los paquetes P1 a P3 no dependen de decisiones.

| Orden | Paquete | Archivos principales | Riesgo | Depende de |
|---|---|---|---|---|
| 1 | **P1** Replay y alerta del dead-letter, y ADR 0003 al día (G1) | `shared/event/*`, `docs/adr/0003-*` | Bajo | Q2 |
| 2 | **P2** Promover invariantes a la reconciliación (G2) | `billing/run/domain/AccountConsistencyCheck.java`, `billing/run/operation/*` | Medio: consultas pesadas en la corrida nocturna, medir | Q3 |
| 3 | **P3** Test de reversa del cobro en caja y de doble disparo de cada reversa (G3, G5) | `src/test/.../billing/payment/operation/*` (y `payment/operation` solo si falla) | Bajo | Q4 |
| 4 | **P4** Anulación por lote de una corrida (G4) | `billing/note/*`, `billing/run/controller/*`, contrato OpenAPI | **Alto** (plata, contrato) | Q1 |
| 5 | **P5** Tests de doble entrega de eventos y corte a mitad (G8) | `src/test/.../enrollment/*`, `billing/note/*` | Medio | P1 |
| 6 | **P6** Verificar el permiso de cierre de la marca «paga por fuera» y probar `endMark` (G6) | `billing/api/MirrorExternalPayerRecorder.java`, tests de `dataimport` | Bajo | Q5 |
| 7 | **P7** Diseño con rollback de la importación en espejo | docs y `dataimport/*` | Alto | ADR 0006 desbloqueado |

Fase D (tests de escenarios de error): se reparte dentro de P3 y P5; no hace falta un paquete aparte.

## 5. Qué no pude verificar

- Fila 12 de 1.2 (vencimiento de solicitud de admisión) y la variante de programa de `SuspendedEnrollmentClosureService`: corte a mitad (las filas 7 y 10 quedaron verificadas en E58 P5).
- Qué rol puede cerrar la marca «paga por fuera» y si `endMark` tiene test.
- Nombres exactos de los tests de cancelación, descuentos, precios, planes y excepciones de bloqueo (marcados NO VERIFICADO en la matriz).
- Cuáles son los casos que bloquean el rollback de una importación.
- Si existe deshacer una imputación suelta sin revocar el pago.
- No corrí ningún test: este PR es solo documentación y el CI ignora `docs/**` (`.github/workflows/ci.yml:6`), así que el PR no tendrá checks.
