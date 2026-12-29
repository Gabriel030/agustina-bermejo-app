# E78 fase 3 — Preinscripción y acceso a la plataforma (sin cobro)

Plan y convenciones: [plan](e78-web-publica-plan.md). Bloquea: P8. Decidido (P6, P7): el curso crea el usuario al acreditarse el pago; la carrera, al confirmar el correo, y paga al aprobarse la documentación.

## Depende de
Fase 1B. Entrega el recorrido comprador → cuenta → acceso; el pago se inserta en la fase 4. Antes de empezar: comprobar el envío real de correo.

## Orden del flujo
1. **Ficha**: precio, fechas de la inscripción y, en cursos, cupo y si quedan lugares.
2. **Datos mínimos**: nombre, apellido, correo, teléfono, documento (D-228) y fecha de nacimiento (define si hace falta tutor), más la aceptación de las condiciones.
3. Confirmar el correo.
4. **Pago** (fase 4).
5. **Resto de datos y documentación**, ya con cuenta.

Las carreras no siguen el paso 4 en ese lugar: pagan después de aprobada la documentación (P7).

- Dado un curso, entonces la ficha muestra el cupo y si quedan lugares (`PublicOfferingView` suma `capacity` y disponibilidad desde `enrollment.api`); se republica ante cada inscripción o baja y el servidor lo vuelve a controlar al pagar.
- Dada una carrera, entonces la ficha no promete lugar.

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
- Dado un curso pagado y acreditado, entonces puede decir que el lugar está reservado; en cualquier otro caso no.
- Dado el enlace en manos de otra persona, entonces no muestra datos personales.
- Dada una referencia inexistente, entonces responde «no encontrada» sin más información.

## Cuándo se crea el usuario (decidido: opción C)

| Opción | A favor | En contra |
|---|---|---|
| A. Registrarse primero y comprar después | Reutiliza `/auth/register` tal cual | Pide usuario y contraseña antes de avanzar; se pierden interesados |
| B. Crear la cuenta recién al aprobarse el pago, sin verificar antes el correo | Menos cuentas basura | Un correo mal escrito deja a alguien que pagó sin acceso; no sirve para subir documentación |
| C. **Orden sin cuenta, correo verificado y cuenta en el momento justo** (**elegida**) | Sin fricción, sin cuentas basura, acceso siempre a un correo comprobado | Hay que modelar la orden |

Con C:
- **Curso**: datos → confirmar correo → (pago, fase 4) → al acreditarse se crea la cuenta → correo de activación para elegir contraseña. Sin cobro, la cuenta se crea al confirmar el correo.
- **Carrera**: datos → confirmar correo → se crea la cuenta → activar → subir documentación y enviar la solicitud con el circuito existente → aprobación → pago de la matrícula (D-227).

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
- Dado un visitante, cuando completa la preinscripción a un curso y confirma el correo (sin cobro), entonces recibe el enlace de activación, fija contraseña y ve su curso.
- Dado un correo ya registrado, entonces la pantalla no difiere de la de un correo nuevo y no se crea otra persona.
- Dado el mismo documento con otro correo, entonces no se crea persona y la orden figura para revisión.
- Dado un menor sin datos de tutor, entonces no puede enviar.
- Dado un enlace de activación vencido, entonces puede pedir otro.
- Dado el mismo formulario enviado dos veces con la misma clave de idempotencia, entonces hay una sola orden.
- Dada una preinscripción a carrera, entonces al activar ve la solicitud por completar, con documentos; nada se factura.
- Administración ve las órdenes, su estado y puede reenviar el correo.

## Patrones
- **State** en `CheckoutOrder` (transiciones permitidas en la entidad).
- **Strategy** `FulfillmentPolicy` por tipo de oferta (curso: inscribe; carrera: abre solicitud).
- **Outbox** existente (ADR 0003) para correos; **idempotencia** por clave de cliente.

## Datos y contratos
Módulo `checkout`.

```
CheckoutOrder(id, publicReference UUID, offeringType, offeringId, cohortId?, status,
  buyerName, buyerLastName, email, phone, documentType, documentNumber, birthDate,
  guardianName?, guardianEmail?, guardianRelationship?, consents, amount Money?,
  personId?, enrollmentId?, applicationId?, idempotencyKey único, createdAt, expiresAt)
termsVersionId
OfferingEnrollmentWindow(offeringType, offeringId, published, opensOn?, closesOn?, approveBeforePayment = false)
EnrollmentTermsVersion(id, offeringType, offeringId, body, createdAt, createdBy)
status: AWAITING_EMAIL → CONFIRMED → (AWAITING_APPROVAL) → FULFILLED | NEEDS_REVIEW | EXPIRED | CANCELLED
        (la fase 4 agrega AWAITING_PAYMENT, PAID y REFUNDED)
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
`existingEmailGetsSameResponseAndNoDuplicatePerson`, `sameDocumentWithOtherEmailNeedsReview`, `minorWithoutGuardianIsRejected`, `repeatedSubmitCreatesOneOrder`, `accountIsCreatedOnlyAfterEmailConfirmation`, `expiredOrderCannotBeFulfilled`, `publicStatusExposesNoPersonalData`, `closedWindowRejectsOrder`, `windowIsEnforcedEvenWithStaleSnapshot`, `openingAlertCreatesOneProspect`, `orderKeepsAcceptedTermsVersion`, `windowWithoutTermsCannotBePublished`, `approveBeforePaymentIsOffByDefault`. E2E: visitante hasta ver su curso.

## Verificación
En DEV con correo real: casos nuevo, existente, menor y carrera.
