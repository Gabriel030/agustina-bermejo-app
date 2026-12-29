# E78 — Sitio público del instituto, preinscripción y checkout: plan de implementación

Estado: **borrador para decisión del dueño** (29-dic-2026). Verificado contra `origin/develop` `030fc08ec`. Solo está aprobado el boceto de imagen por carrera y curso (fase 1, rebanada 1A; #3117). Nada de esta spec está implementado.

## Método

Cada fase es un documento autocontenido y entrega algo observable. Un agente que implementa una fase lee su documento más las «Convenciones compartidas» de este plan. Las preguntas abiertas (§9) tienen que estar respondidas antes de arrancar la fase que bloquean.

## 1. Qué resuelve

Pedido del dueño (29-dic): reemplazar el sitio actual por uno propio, moderno, con menús equivalentes y acceso a la plataforma; preinscribirse y pagar desde una carrera o curso, con un checkout que admita otros medios además de Mercado Pago y que sirva también desde adentro de la plataforma; definir cuándo se crea el usuario del comprador; y que el instituto edite todo el sitio.

Decisiones ya tomadas por el dueño: se publica en el mismo servidor; los precios se muestran y salen de la plataforma; el instituto edita textos, imágenes, páginas y menú; se arranca con facturación apagada; imagen por carrera y curso en la tarjeta del catálogo y en el detalle (foto recortada, sin texto), según el [boceto aprobado](https://claude.ai/artifact/WxyWmcKddH7uXrVuNpEbM9).

## 2. Fases

| Fase | Entrega observable | Documento | Depende de | Preguntas que la bloquean |
|---|---|---|---|---|
| 1 | **1A** (entregable sola): imagen de carrera y curso cargada por el instituto y visible en el catálogo de la app. **1B**: sitio público de solo lectura con precios y botón a la plataforma | [fase 1](e78-web-publica-fase-1-catalogo-publico.md) | — | 1A: ninguna. 1B: P4, P9 |
| 2 | El instituto edita páginas, menú, imágenes y textos, y publica | [fase 2](e78-web-publica-fase-2-editor.md) | 1B | P5 |
| 3 | Preinscripción sin cuenta previa, con alta de cuenta y acceso (sin cobro) | [fase 3](e78-web-publica-fase-3-preinscripcion.md) | 1B | P6, P7, P8 |
| 4 | Checkout web con Mercado Pago detrás de una interfaz | [fase 4](e78-web-publica-fase-4-checkout.md) | 3 | P1, P2, P3 |
| 5 | Migración desde WordPress, redirecciones y corte del dominio | [fase 5](e78-web-publica-fase-5-migracion.md) | 2, 4 | P9, P10, P11 |
| 6 | El mismo checkout dentro de la plataforma (alumnos) y enganche con facturación completa | [fase 6](e78-web-publica-fase-6-checkout-plataforma.md) | 4 | P12 |

El corte del dominio (fase 5) va después del checkout porque hoy el WordPress **tiene un cobro online configurado** (§3): cortar antes quitaría una capacidad. Si P10 responde que la tienda no se usa, la fase 5 puede adelantarse detrás de la 3.

## 3. Sitio actual (relevado el 29-dic por la API pública)

- WordPress con 46 páginas publicadas, 0 entradas de blog y 178 archivos de medios.
- Menú: Historia (con «Figura Agustina Bermejo», «Pi», «Autoridades»); Carreras (Enfermería, Radiología, Instrumentación Quirúrgica, Aduana y Negocios Internacionales, Psicopedagogía); Cursos; Eventos y Novedades; Servicio a la Comunidad; Servicio a Alumnos; Contacto; carrito; WhatsApp.
- Formularios (Contact Form 7):
  - `/inscripciones/`: preinscripción a cursos con nombre, apellido, dirección, localidad, teléfono, email, curso, cómo nos conociste, aceptaciones (recargos, baja, documentación) y adjuntos (DNI frente y dorso, título frente y dorso, partida de nacimiento).
  - `/informes/` y páginas de carrera: consulta (nombre, teléfono, email, opción de lista, mensaje).
- `/servicio/`: PDF de mesas de examen por carrera y un enlace a un formulario de Google.
- Tienda WooCommerce con dos productos comprables: «Inscripción a Carreras» (ARS 200.000) e «Inscripción Cursos» (ARS 50.000). El carrito ofrece un único medio: **Mercado Pago** (`woo-mercado-pago-basic`). El plugin de PayPal está instalado pero no aparece como medio. **No se pudo verificar si hay ventas** (requiere el panel): ver P10.
- `/reembolso_devoluciones/`: el pago es la inscripción, «garantiza tu cupo reservado» y no se devuelve salvo suspensión por parte del instituto (con reprogramación o traspaso de saldo como alternativas).
- Google Analytics y plugin de WhatsApp.

## 4. Contexto verificado del código

Rutas relativas a `backend/src/main/java/com/red_escuela/backend/` salvo indicación.

| Tema | Lo que hay |
|---|---|
| Catálogo | `/catalogo` es una ruta de la app con sesión (`frontend/src/features/enrollment/routes.jsx:28`). No hay catálogo anónimo. |
| Visibilidad | `Program` y `Course` tienen `visibleInCatalog`; no tienen imagen, slug ni descripción pública (#1570, #2696, #3117). Precio de lista: `academicstructure/service/OfferingListPriceReader`. |
| Endpoints públicos | Lista en `config/SecurityConfig.java:105-125`. Incluye `POST /prospects` (nombre, apellido, email, teléfono, institución) con rate limit (`config/RequestRateLimitFilter.java:105`). No hay CAPTCHA. |
| Charlas informativas | Existen (`InformativeSessionController`), pero la inscripción (`POST /informative-sessions/{id}/register`) exige sesión. |
| Alta de cuenta | `POST /auth/register` crea `Person` + `Student` con usuario y contraseña, pide fecha de nacimiento, aceptaciones legales y, si es menor, tutor (`identity/specialist/LegalRegistrationCompleter.java`), y manda verificación de correo (`identity/service/StudentRegistrationTransaction`). El login es por **usuario** (`identity/service/CredentialLoginTransaction.java:58`). |
| Activación sin contraseña | `identity/api/ActivationTokenIssuer.java:39` emite un token para una persona sin contraseña, activa, con email y rol de alumno; `POST /auth/activate` fija la contraseña. No encontré consumidores del emisor en producción. |
| Solicitud a carrera | Requiere sesión y DNI, admite documentos, la aprueba el personal y la matrícula se factura **al aprobar** (D-227, D-228). |
| Solicitud a curso | `POST /me/course-enrollments` (`enrollment/controller/MeEnrollmentController.java:72`): requiere sesión y DNI; si hay factura pagable exige **comprobante de transferencia** (`enrollment/service/CourseEnrollmentApplicationService`). No ofrece Mercado Pago. |
| Proveedor de pago | Existe la interfaz `billing/payment/gateway/PaymentGateway` (D-082) con `PaymentGatewayRegistry`, pero solo la implementa `ManualPaymentGateway`; Mercado Pago va por una vía aparte (`billing/operation/MercadoPagoPreferenceGateway`). |
| Checkout MP | `billing/usecase/paymentgateway/CreateMpPreferenceService` parte de una **factura** del alumno autenticado; URLs de retorno fijas a `/alumno/pagos/estado`. |
| Webhook | `POST /payments/mp-webhook` con firma (`billing/infrastructure/MpWebhookSignatureVerifier`), eventos crudos y reproceso (D-554), idempotencia por id de pago, auditoría de monto distinto (D-537) y checkout vencido a 48 h (D-538). |
| Disponibilidad de medios | `platform/api/PaymentMethodAvailability`: un medio es efectivo solo con `BillingMode.FULL`. |
| Límites de módulos | `docs/context/modules.md`: capas `shared < identity < academicstructure < enrollment < … < billing`; hacia billing solo por evento o `*Port`; lo que mueve plata es síncrono. |
| Servidor | `docs/deploy/mapa-infraestructura.md`: PC del instituto detrás de CGNAT, publicada por un puente en DonWeb (Caddy) sobre Tailscale. `plataforma.` ya es la app. El backup incluye los archivos subidos (`deploy/backup/scripts/backup.sh`). |
| Cabeceras | `frontend/Caddyfile`: CSP `default-src 'self'` (bloquea Analytics, mapas y videos embebidos); la SPA se sirve como `index.html` estático. |

## 5. Conflicto central: cobrar con la facturación apagada

Tal como está el código, con `BillingMode.OFF` **no se puede cobrar ni mostrar precios al público**:

1. D-546: con `OFF` o `MIRROR` no se genera deuda y inscribirse no exige ni emite matrícula ni cargo de admisión (`billing/api/BillingCourseAdmissionInvoiceAdapter.java:27` devuelve «sin factura»).
2. D-226: la pasarela online está desactivada hasta definir la integración.
3. `PaymentMethodAvailability` marca todo medio como no disponible fuera de `FULL`.
4. El webhook en `OFF` solo guarda el evento, no acredita (`billing/controller/MpWebhookController`, D-554).
5. La preferencia de MP necesita una factura.
6. `shared/module/CatalogPriceVisibilityAdvice` borra los precios de las respuestas `GET` anotadas con `@HidesPricesWhenBillingOff` a quien no tenga `catalog.view_prices_when_billing_off`; un visitante anónimo no lo tiene.

**Diseño propuesto (a confirmar en P1):** separar «cobro online de la web» del «motor de facturación».
- Interruptor propio por instituto `onlineCheckout` (apagado por defecto), independiente del modo de facturación.
- La compra es una **orden**, no una factura: no crea deuda, ni cuota, ni bloquea nada. Con facturación `OFF`/`MIRROR` la orden pagada queda como registro que Administración concilia.
- Con `FULL`, la fase 6 traslada el pago a la factura que corresponda, sin cobrar dos veces.
- Los precios públicos salen de una proyección propia del sitio (no de los endpoints anotados), con su interruptor «mostrar precios en la web».
- Exige una **decisión nueva en `docs/billing/decision-registry.md`** que precise D-546 y D-226, escrita antes de programar la fase 4. Sin ella, el checkout contradice el registro.

«Facturación apagada» admite otra lectura: construir el checkout, probarlo en sandbox y dejarlo apagado. Con el interruptor, ambas lecturas usan el mismo código.

## 6. Arquitectura

```
Visitante ──► sitio (HTML estático publicado)  ──enlace──►  SPA en plataforma./inscripcion/...
                     ▲                                             │
        website (contenido, publicación)                checkout (órdenes, preinscripción)
                                                                   │
                                   payments (proveedor, intentos, webhook)  ◄── billing (fase 6)
                                        │ PaymentSettlementPort (lo implementan checkout y billing)
```

Módulos nuevos:

| Módulo | Capa | Responsabilidad |
|---|---|---|
| `payments` | entre `shared` e `identity` | Interfaz de proveedor, adaptadores, intentos de pago, webhook y eventos crudos. No conoce facturas ni órdenes. |
| `checkout` | composición (usa `api` de `identity`, `academicstructure`, `enrollment`, `payments`) | Orden de preinscripción, datos del comprador, alta de cuenta, resultado. |
| `website` | composición (usa `api` de `academicstructure`, `identity`) | Páginas, menú, medios, publicación y proyección pública del catálogo. |

La imagen de carrera y curso vive en `academicstructure` (no en `website`): la usan la app y el sitio. El sitio, el checkout web y la publicación se encienden como módulo add-on por instituto (ADR 0005), con `FeatureCode` propio; la imagen no depende de ese módulo. El repo es público y el código es único para varios institutos: nombre, textos, logo y contacto son **contenido en base**, nunca constantes.

## 7. Convenciones compartidas

- Identificadores en inglés, sin comentarios; textos de usuario en castellano; nombres de tests en inglés.
- `Money` con moneda explícita (ADR 0004, D-098); nunca `BigDecimal` suelto en contratos nuevos.
- Cadena controller → caso de uso → especialista → herramienta; `@Transactional` en el especialista.
- Migraciones Flyway: esta spec no reserva números; revalidar con `scripts/next-migration.sh`.
- Permisos por el sistema de roles dinámicos (E70), sin literales de rol.
- Pantallas en Dirección B, mockup con `ux-advisor` y OK del dueño antes de codificar; claro, oscuro, 390 y 1280.
- Textos al comprador: no usar «reservar», «cupo» ni «lugar» hasta resolver P3 (hay tensión con D-531).
- Datos personales: nunca en URLs, logs ni en el HTML publicado.

## 8. Riesgos transversales

### Publicar en la PC del instituto

Un corte de luz o de internet, o un disco roto, dejaría el instituto **sin sitio** (hoy el WordPress está en un hosting). Además, un ataque o un pico sobre la web comparte máquina con la base real y con DEV.

| Mitigación | Fase | Qué cubre |
|---|---|---|
| El sitio se publica como **HTML estático** | 1B | Casi nada de carga sobre backend y base; soporta picos. |
| **Copia del sitio estático en el puente DonWeb**, que lo sirve aunque la PC esté caída (P9) | 5 | El sitio sigue en línea; solo fallan preinscripción y pago, con aviso y contacto alternativo. |
| Monitor externo de `/`, `/api/actuator/health` y certificado, con aviso al dueño | 5 | Enterarse en minutos. |
| UPS para PC y router; arranque automático tras un corte | 5 | Cortes cortos. |
| Copia de seguridad **fuera del servidor** (hoy no la hay, según el mapa) | 5 | Pérdida del disco. |
| Reconciliación que consulta al proveedor los intentos pendientes | 4 | Pagos cuyo aviso llegó con la PC caída. |
| WordPress intacto 30 días y vuelta atrás por DNS | 5 | Falla del sitio nuevo. |

El dueño pidió «mismo servidor»: la copia en el puente mantiene a la PC como origen único, pero conviene que lo confirme (P9).

### Otros

- Superficie anónima nueva (formularios, pagos): rate limit por IP real (verificar `CADDY_TRUSTED_PROXIES` detrás del puente), campo trampa y verificación de correo.
- Correo: es el único canal para dar acceso. El proveedor por defecto es `mock` (`application.properties`, `app.mail.transactional.provider`); antes de la fase 3 hay que comprobar envío real, SPF y DKIM, y el tope horario (`MAIL_HOURLY_LIMIT`).
- Mover Mercado Pago de `billing` a `payments` toca plata: va sin cambio de comportamiento, con los tests actuales en verde y revisión.

## 9. Preguntas abiertas

| # | Pregunta | Opciones | Recomendación |
|---|---|---|---|
| P1 | Con facturación apagada, ¿la web cobra de verdad? | a) Sí, con un interruptor propio «cobro online», sin generar deuda (§5). b) Se construye y queda apagado. c) Recién con facturación completa. | **a**, naciendo apagado y prendiéndolo después de probar. |
| P2 | ¿Qué se cobra al preinscribirse? (Hoy: ARS 50.000 cursos, ARS 200.000 carreras; en la plataforma los cursos no tienen matrícula, D-039.) | a) Un «importe de inscripción web» configurable por oferta. b) Cursos: el precio del curso (primera cuota o pago único); carreras: la matrícula de ingreso. c) Importe único por tipo, como hoy. | **a**: refleja lo que hacen hoy sin deformar precios; en `FULL` se acredita contra la primera cuota o la matrícula (P12). |
| P3 | ¿El pago garantiza lugar en la comisión? | a) Sí: retiene el lugar al acreditarse. b) No: solo preinscribe. | **a** para cursos (es lo que promete la política actual), sin retener mientras el pago está pendiente; requiere precisar D-531. |
| P4 | ¿Dirección del sitio? | a) Sitio en el dominio raíz y la app en `plataforma.` (como hoy). b) Todo en `plataforma.`. | **a**. |
| P5 | ¿Cuán libre es el editor? | a) Bloques predefinidos. b) Constructor libre de arrastrar y soltar. c) Solo texto e imagen por página. d) Seguir editando en WordPress y que la plataforma aporte catálogo y checkout. | **a**. b cuesta varias veces más y permite romper el diseño; d es la más barata pero no es lo pedido. |
| P6 | ¿Cuándo se crea el usuario? | Ver alternativas en la fase 3. | Cursos: al **acreditarse el pago** (o al confirmar el correo si no hay cobro). Carreras: al confirmar el correo, porque hay que subir documentación. |
| P7 | ¿Carreras: se paga al preinscribirse o al aprobar? | a) Al aprobar (D-227). b) Al preinscribirse, con devolución si se rechaza. | **a**: ya está decidido y evita devoluciones. |
| P8 | ¿Menores pueden preinscribirse y pagar? | a) Sí, con datos del adulto responsable y su confirmación antes de inscribir. b) Solo un adulto, a nombre del menor. c) No online. | **a**, con los textos revisados por quien asesore legalmente. |
| P9 | ¿Se acepta la copia estática en el puente DonWeb? | a) Sí. b) Solo la PC. c) Sitio en un hosting externo. | **a**. |
| P10 | ¿Se venden inscripciones hoy por la tienda? ¿Hay pedidos a conservar? | a) Sí: exportar pedidos antes del corte y reemplazar en fase 4. b) No: se descarta y el corte puede adelantarse. | Que Administración lo confirme mirando el panel; asumir **a** hasta entonces. |
| P11 | ¿Qué pasa con analítica, WhatsApp, mapas y videos? | a) Sin terceros salvo enlaces (WhatsApp como enlace). b) Volver a sumar Google Analytics con aviso de cookies. | **a** al principio; b exige abrir la CSP y consentimiento. |
| P12 | Con `FULL`, ¿a qué se imputa lo ya pagado en la web? | a) Factura de admisión (curso o matrícula), como D-329. b) Saldo a favor en la cuenta corriente (D-144). | **a**, con **b** para el excedente. |
| P13 | Política de reembolso publicada: ¿se mantiene igual en el sitio nuevo? | a) Sí. b) Revisarla. | **b**: revisar el texto junto con P3 y con los derechos del consumidor. |

## 10. Fuera de alcance de la épica

Blog con comentarios, sitio multiidioma, cupones en la web, cobro de cuotas sin sesión, tarjeta embebida en el propio formulario, MODO y dLocal (la interfaz los admite), facturación fiscal (Épica 20), inscripción anónima a charlas informativas (depende de #1570) y migración de usuarios de WooCommerce.
