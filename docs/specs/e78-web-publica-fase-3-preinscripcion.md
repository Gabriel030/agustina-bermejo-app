# E78 fase 3 — Preinscripción y acceso a la plataforma (sin cobro)

Plan y convenciones: [plan](e78-web-publica-plan.md). Bloquean: P8, P15, P17, P18. Decidido: cada carrera y curso tiene una modalidad de inscripción configurada por el instituto (abajo).

## Depende de
Fase 1B. Entrega el recorrido comprador → cuenta → acceso; el pago se inserta en la fase 4. Antes de empezar: comprobar el envío real de correo.

## Modalidad de inscripción (por cada carrera y curso)

| | **A — `DIRECT_PAYMENT`** | **B — `APPROVAL_THEN_PAYMENT`** |
|---|---|---|
| Flujo | ficha → datos mínimos → confirmar correo → pago → resto de datos y documentación | ficha → datos mínimos → confirmar correo → datos y documentación → aprobación → pago |
| Usuario | al acreditarse el pago | al confirmar el correo si la oferta pide documentación; si no, al acreditarse |
| Lugar e inscripción | al acreditarse el pago | al acreditarse el pago; la aprobación no retiene lugar (P18) |
| Por defecto recomendado | cursos | carreras |

Los **datos mínimos** son nombre, apellido, correo, teléfono, documento (D-228) y fecha de nacimiento (define si hace falta tutor), más la aceptación de las condiciones. La **ficha** muestra precio, fechas, modalidad («Pagás y quedás inscripto» o «Primero revisamos tu solicitud») y cupo si la oferta tiene límite.

Sin cobro (`onlineCheckout` apagado, o esta fase sin la 4): en A se inscribe y se crea el usuario al confirmar el correo; en B, al aprobarse.

- Dada una carrera o un curso, entonces el instituto puede elegir A o B en cualquiera de los dos.
- Dada una oferta nueva, entonces trae el valor por defecto recomendado y puede cambiarse.
- Dado A, entonces antes del pago no se pide ningún archivo ni dato fuera de los mínimos, y no existe usuario hasta que el pago se acredita.
- Dado B en una oferta que pide documentación, cuando confirma el correo, entonces recibe la activación y completa datos y documentación; la orden queda «En revisión», sin botón de pago.
- Dado B en una oferta sin documentación, entonces la orden queda «En revisión» al confirmar el correo y no se crea usuario antes de pagar.
- Dado B rechazado con motivo, entonces se le avisa y no se le cobra; si ya tenía cuenta, se conserva sin inscripción.
- Dada una oferta con límite, entonces la ficha muestra el cupo y si quedan lugares; el límite del curso es `Course.capacity` y el de la carrera el de P15. Se republica ante cada inscripción o baja y el servidor lo vuelve a controlar antes de ofrecer el pago y al acreditar.
- Dada una oferta que se llenó mientras una orden B estaba en revisión o aprobada sin pagar, entonces no se le ofrece pagar, se le informa y puede entrar en lista de espera (curso).

### Cambio de modalidad con inscripciones en curso
La orden copia la modalidad al crearse y **termina con esa regla**; el cambio rige solo para las nuevas.

- Dada una orden A pendiente de pago, cuando la oferta pasa a B, entonces puede pagarla mientras no venza y no requiere aprobación.
- Dada una orden B en revisión o aprobada, cuando la oferta pasa a A, entonces sigue el circuito de aprobación y paga cuando corresponde.
- Dada una orden vencida o cancelada, cuando la persona vuelve a inscribirse, entonces rige la modalidad vigente.
- Dado un cambio de modalidad, entonces la pantalla avisa cuántas órdenes abiertas conservan la anterior y queda auditado quién y cuándo.
- Si el instituto no quiere que una orden abierta siga, la cancela a mano con motivo; el cambio de modalidad no cancela ni cobra nada por sí solo.

## Bandeja de solicitudes (modalidad B)
**El personal solo aprueba o rechaza.** No arma, copia ni manda enlaces de pago: eso lo hace el sistema.

Base existente: «Solicitudes de ingreso» (`frontend/src/features/enrollment/routes.jsx:39`, roles Preceptor y Administrativo, permiso `enrollment.read_program_applications`; `GET /program-enrollment-applications/pending`, `.../{id}/approve` y `.../reject`). Sirve para carreras, con sus documentos; **hoy no lista cursos** ni órdenes sin cuenta. Se extiende para mostrar las órdenes B de ambos tipos, con estado y vencimiento, en lugar de crear otra bandeja. El CRM («Interesados») queda solo para consultas y «Avisame»: una inscripción en curso no aparece ahí.

- Dada una solicitud en B, de carrera o curso, cuando queda lista para revisar, entonces aparece en la bandeja y suma al contador de pendientes.
- Dada una aprobación, entonces no hace falta ninguna otra acción del personal para que el comprador reciba el correo y pueda pagar (fase 4) o quede inscripto (sin cobro).
- Dado un rechazo, entonces exige motivo y el correo sale solo.
- Dada una solicitud, entonces nunca se crea un interesado en el CRM por inscribirse.
- Dado un usuario sin el permiso, entonces no puede aprobar ni rechazar (quién lo tiene: P17).

## Ventana de inscripción, «Avisame» y condiciones
El instituto publica o despublica la preinscripción de cada oferta, le pone fecha de apertura y cierre y edita el texto y las condiciones. La ficha sigue visible con la preinscripción cerrada.

- Dada una oferta publicada con la preinscripción apagada, entonces la ficha se ve y no admite preinscribirse.
- Dada una fecha de apertura futura, cuando un visitante abre la ficha, entonces ve «Abre el DD/MM» y el botón «Avisame» en lugar de «Preinscribirme».
- Dado que no hay fecha de apertura cargada o ya cerró, entonces ve «Inscripción cerrada» y «Avisame», sin inventar una fecha.
- Dada la hora de apertura o de cierre, entonces el servidor la aplica aunque el HTML publicado todavía muestre el estado anterior (la fecha de cierre incluye todo ese día, en la zona horaria de la aplicación).
- Dado un visitante que usa «Avisame» con nombre y correo y acepta la privacidad, entonces queda en Interesados con la oferta de interés, y repetirlo no duplica el pedido.
- Dado que la inscripción abre, entonces Administración ve quiénes pidieron aviso. El envío automático del aviso queda fuera de esta fase.
- Dado un texto de condiciones editado, entonces rige para las preinscripciones nuevas y cada orden conserva la versión que aceptó.
- Dada una preinscripción publicada sin condiciones cargadas, entonces no se puede publicar.

## Estado para el comprador
Pantalla `/inscripcion/orden/:ref`, a la que se llega desde el enlace del correo.

- Dada una orden, cuando el comprador abre su enlace, entonces ve la oferta, el estado en palabras («Falta confirmar tu correo», «En revisión», «Falta el pago», «Inscripción confirmada», «Vencida», «Cancelada»), el paso siguiente y las condiciones que aceptó.
- Dado un pago acreditado, entonces puede decir que el lugar está asegurado; antes de eso, no.
- Dado el enlace en manos de otra persona, entonces no muestra datos personales.
- Dada una referencia inexistente, entonces responde «no encontrada» sin más información.

## Cuándo se crea el usuario (decidido: opción C)

| Opción | A favor | En contra |
|---|---|---|
| A. Registrarse primero y comprar después | Reutiliza `/auth/register` tal cual | Pide usuario y contraseña antes de avanzar; se pierden interesados |
| B. Crear la cuenta recién al aprobarse el pago, sin verificar antes el correo | Menos cuentas basura | Un correo mal escrito deja a alguien que pagó sin acceso; no sirve para subir documentación |
| C. **Orden sin cuenta, correo verificado y cuenta en el momento justo** (**elegida**) | Sin fricción, sin cuentas basura, acceso siempre a un correo comprobado | Hay que modelar la orden |

Con C, el momento del alta depende de la modalidad y de si la oferta pide documentación (tabla de arriba).

La contraseña nunca viaja por correo: se usa `ActivationTokenIssuer` y `/auth/activate`. Como el login es por usuario, en las cuentas creadas por este circuito **el usuario es el correo**.

## Flujos especiales

| Caso | Comportamiento |
|---|---|
| El correo ya existe | La respuesta en pantalla es idéntica (no revela cuentas). El correo dice «ya tenés cuenta: ingresá para continuar»; la orden se vincula solo después de iniciar sesión o de abrir el enlace de ese correo. |
| Mismo documento con otro correo | No se crea cuenta duplicada: la orden queda `NEEDS_REVIEW` para Administración. |
| La persona ya es personal o docente | Igual que correo existente; se le suma el perfil de alumno al vincular. |
| Menor de edad | Se piden tutor, correo y vínculo (reglas de `LegalRegistrationCompleter`); el pagador es el adulto; la inscripción queda pendiente hasta su confirmación (`GuardianConfirmation*`). |
| No confirma el correo | La orden vence a los 7 días (configurable) y sus datos se borran a los 90. |
| Curso sin lugar | Se avisa antes; se ofrece la lista de espera existente una vez creada la cuenta. |
| Cohorte sin admisión abierta | La ficha no ofrece preinscripción; muestra «Avisame», aunque la ventana de la web esté abierta. |

La documentación que hoy pide el formulario de cursos (DNI, título, partida) no se adjunta en la preinscripción anónima: se sube ya con cuenta.

## Criterios de aceptación
- Dado un visitante, cuando completa la preinscripción en una oferta A y confirma el correo (sin cobro), entonces recibe el enlace de activación, fija contraseña y ve su inscripción.
- Dado un correo ya registrado, entonces la pantalla no difiere de la de un correo nuevo y no se crea otra persona.
- Dado el mismo documento con otro correo, entonces no se crea persona y la orden figura para revisión.
- Dado un menor sin datos de tutor, entonces no puede enviar.
- Dado un enlace de activación vencido, entonces puede pedir otro.
- Dado el mismo formulario enviado dos veces con la misma clave de idempotencia, entonces hay una sola orden.
- Dada una orden en B con documentación, entonces al activar ve la solicitud por completar; nada se factura antes de aprobar.
- Administración ve las órdenes, su estado y puede reenviar el correo.

## Patrones
- **State** en `CheckoutOrder` (transiciones permitidas en la entidad).
- **Strategy** `EnrollmentModePolicy` (`DIRECT_PAYMENT`, `APPROVAL_THEN_PAYMENT`): decide cuándo se crea el usuario, cuándo se ofrece pagar y qué dispara la inscripción. `FulfillmentPolicy` por tipo de oferta resuelve cómo se inscribe (curso o carrera); son ejes independientes.
- **Outbox** existente (ADR 0003) para correos; **idempotencia** por clave de cliente.

## Datos y contratos
Módulo `checkout`.

```
CheckoutOrder(id, publicReference UUID, offeringType, offeringId, cohortId?, mode, status,
  buyerName, buyerLastName, email, phone, documentType, documentNumber, birthDate,
  guardianName?, guardianEmail?, guardianRelationship?, consents, amount Money?,
  personId?, enrollmentId?, applicationId?, idempotencyKey único, createdAt, expiresAt)
termsVersionId
OfferingEnrollmentWindow(offeringType, offeringId, published, opensOn?, closesOn?, mode, seatLimit?, requiresDocuments)
EnrollmentTermsVersion(id, offeringType, offeringId, body, createdAt, createdBy)
status A: AWAITING_EMAIL → CONFIRMED → FULFILLED
status B: AWAITING_EMAIL → CONFIRMED → (AWAITING_DOCUMENTS) → AWAITING_APPROVAL → APPROVED → FULFILLED | REJECTED
ambas:    NEEDS_REVIEW | EXPIRED | CANCELLED
        (la fase 4 agrega AWAITING_PAYMENT, PAID y REFUNDED; en B van después de APPROVED)
```

Públicos (rate limit por IP y por correo, campo trampa):
- `POST /public/checkout/orders` → `202` sin datos de la cuenta.
- `POST /public/checkout/orders/confirm-email` (token en el cuerpo).
- `GET /public/checkout/orders/{publicReference}` → solo estado y nombre de la oferta.

- `POST /public/checkout/opening-alerts {offeringType, offeringId, name, email, privacyAccepted}` → `202`; registra un `Prospect` con la oferta de interés (las columnas de oferta se suman acá o en la fase 2, la que llegue primero).

`GET|PUT /checkout/offerings/{type}/{offeringId}/enrollment-window` y `.../terms` (permiso `checkout.manage`); la publicación del sitio toma de `checkout.api` el estado y las fechas.

Personal: `GET /checkout/orders`, `POST /checkout/orders/{id}/resolve` (permiso `checkout.manage`).

En `identity.api`: especialista que encuentra o crea persona y alumno sin contraseña, registra consentimientos y emite activación. En `enrollment.api`: especialistas para inscribir a curso y abrir solicitud de carrera.

Pantallas: rutas públicas de la SPA `plataforma./inscripcion/:type/:slug` y `/inscripcion/orden/:ref`; el sitio solo enlaza.

## Migración (sin número)
`offering_enrollment_window`, `enrollment_terms_version`, `checkout_order` con índices por `public_reference`, `email`, `status`; permiso `checkout.manage`.

## Observabilidad
Transiciones con referencia pública (sin datos personales en el log); métricas de órdenes por estado y correos de activación fallidos; alerta de `NEEDS_REVIEW` sin atender.

## Tests
`existingEmailGetsSameResponseAndNoDuplicatePerson`, `sameDocumentWithOtherEmailNeedsReview`, `minorWithoutGuardianIsRejected`, `repeatedSubmitCreatesOneOrder`, `accountIsCreatedOnlyAfterEmailConfirmation`, `expiredOrderCannotBeFulfilled`, `publicStatusExposesNoPersonalData`, `closedWindowRejectsOrder`, `windowIsEnforcedEvenWithStaleSnapshot`, `openingAlertCreatesOneProspect`, `orderKeepsAcceptedTermsVersion`, `windowWithoutTermsCannotBePublished`, `courseDefaultsToDirectPaymentAndProgramToApproval`, `directPaymentCreatesNoAccountBeforePayment`, `openOrderKeepsItsModeAfterOfferingChanges`, `staffApprovalSendsNotificationWithoutFurtherAction`, `enrollmentDoesNotCreateProspect`. E2E: visitante hasta ver su curso.

## Verificación
En DEV con correo real: casos nuevo, existente, menor y carrera.
