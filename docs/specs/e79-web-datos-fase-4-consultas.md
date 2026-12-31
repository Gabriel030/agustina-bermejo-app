# E79 fase 4 — Consultas y «Avisame» desde la web

Plan y convenciones: [plan](e79-web-datos-plan.md). Sin decisiones pendientes (D8 resuelta).

## Depende de
Fases 1 y 3. La preinscripción y el pago son E78 fases 3 y 4 y usan el mismo alcance `intake:write`.

## Flujos y criterios
El visitante completa la consulta o «Avisame» en la web; el servidor de la web la envía a la plataforma; el personal la ve en Interesados con oferta, mensaje y origen «web».

- Datos: nombre, teléfono o correo (al menos uno), oferta de interés opcional, mensaje opcional, consentimiento con versión del texto y hora.
- La consulta no crea cuenta ni usuario y no se pierde si el correo ya existe: queda como una consulta más de esa persona.
- La respuesta es la misma exista o no la persona.
- El mismo envío repetido con la misma clave de idempotencia crea un solo registro.
- Dado el campo trampa completado, se responde igual y no se guarda.
- Superado el límite por IP del visitante, por clave o por contacto: 429 con `Retry-After`.
- La IP del visitante que reenvía la web solo se acepta con una clave `intake:write` válida.
- Dado el backend caído, la web avisa que no pudo enviarla, ofrece WhatsApp con el número de su última copia y no guarda los datos. Nunca dice «recibida» si no quedó guardada.
- Ningún dato personal va en direcciones ni en logs.

## Patrones
Puerto `ProspectIntake` en `enrollment.api`, implementado por el CRM: `website` no escribe tablas ajenas. Idempotencia por clave.

## Datos y contratos
```
WebInquiry(id, kind INQUIRY|NOTIFY, idempotencyKey único, fullName, email?, phone?,
           offeringType?, offeringId?, message?, consentVersion, consentedAt, prospectReference?, createdAt)

POST /integrations/web/v1/inquiries          Idempotency-Key, X-Visitor-Ip  → 202
POST /integrations/web/v1/notify-requests    Idempotency-Key, X-Visitor-Ip  → 202
```

## Servicios, repositorios y excepciones
`WebInquiryReceiver`, `WebInquiryRepository`, `InvalidContactDetailsException`.

## Migración (sin número)
`web_inquiry`. La retención de estos datos se define con la política de privacidad del instituto.

## Observabilidad
Contador de recibidas, descartadas y limitadas por día; sin contenido.

## Tests
`inquiryAppearsAsWebProspect`, `existingEmailStillRecordsInquiry`, `repeatedIdempotencyKeyCreatesOneRecord`, `honeypotSubmissionIsDiscarded`, `visitorRateLimitReturnsRetryAfter`, `readOnlyKeyCannotWrite`.

## Componentes
Origen y mensaje de la consulta en la ficha de Interesados (boceto antes de codificar).

## Verificación
Enviar desde la dirección de prueba y ver el interesado en DEV; repetir con la plataforma apagada.
