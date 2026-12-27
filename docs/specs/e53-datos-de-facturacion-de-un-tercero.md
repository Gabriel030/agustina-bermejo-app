# E53 — Datos de facturación de un tercero (CUIT y condición frente al IVA)

> Spec funcional y técnica, sin código. Épica E53 ([#1967](https://github.com/Gabriel030/agustina-bermejo-app/issues/1967)). Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`, último Flyway V689). El issue ya traía alcance, criterios CA-1 a CA-13 y seis decisiones; esta spec los verifica contra el código, define el modelo y las rebanadas y deja las decisiones al final. Toca **datos personales de terceros y facturación**: nada se mergea sin que Gabriel responda las decisiones.

## 1. Qué se pide y qué no

Que el alumno indique a nombre de quién va la facturación (él, un familiar o una empresa), con documento o CUIT y condición frente al IVA correctos, **antes** de que exista la factura electrónica. El registro de decisiones de facturación ya fijó: el responsable de pago es por defecto el alumno con DNI y se puede cargar otro en el perfil (D-102); el tipo de comprobante depende del instituto y del receptor (D-100); el comprobante fiscal se emite al cobrar (D-101); los avisos de deuda van solo al alumno (D-341, `docs/billing/decision-registry.md`).

Fuera de alcance: emisión ante ARCA y consulta de padrón (épica de facturación electrónica); varios pagadores repartiéndose una cuota; acceso o avisos al tercero; datos de tarjeta o CBU.

## 2. Relevamiento (verificado)

| Qué | Hoy | Evidencia |
|---|---|---|
| CUIT, CUIL o condición de IVA de una persona | **No existen** en backend, migraciones ni frontend; solo el enmascarado de valores en auditoría y en Sentry | `git grep -w -i -E "cuit\|cuil\|taxCondition"` solo da `shared/audit/AuditValueMasker.java:26` y `shared/errortracking/SentryEventScrubber.java` |
| Persona | `identity/entity/Person`: nombre, apellido, `dni`, `documentType`, dirección, correo | `Person.java` |
| Perfil del alumno | Solapas Mis datos, Seguridad, Notificaciones y Mis aceptaciones; los cambios de datos se muestran en una confirmación «Hoy / Nuevo» | `frontend/src/features/identity/pages/MiPerfil.jsx` |
| Pago y comprobante | `billing/payment/domain/Payment`, `billing/invoice/domain/Invoice`, `billing/entity/BankTransferReceipt`; ninguno guarda a nombre de quién se factura | entidades de esos paquetes |
| Interruptor de facturación | `FeatureCode.BILLING` y los de medios de pago | `platform/model/FeatureCode.java` |
| Facturación electrónica | No existe generación de recibo ni factura en PDF | — |

## 3. Modelo (PROPUESTA)

- Módulo nuevo `billing/recipient` (la materia es «a quién se factura»; billing es dueño, el perfil del alumno solo lo muestra).
- `billing_recipient_profile`: id, `person_id` (único), modo (`SELF` o `THIRD_PARTY`), razón social o nombre, tipo de documento (`CUIT`, `CUIL`, `DNI`), número, condición frente al IVA (lista cerrada, sección 5), domicilio fiscal, correo opcional, versión, auditoría. Sin fila = `SELF` con nombre y DNI de `Person` (CA-1, CA-10): no se migran datos de nadie.
- `billing_recipient_profile_change`: perfil, quién, cuándo, valores anteriores y nuevos, motivo opcional. Es historia propia, legible para el personal autorizado; **no** reemplaza la auditoría general (que enmascara `cuit`).
- Copia por cobro: `payment_billing_recipient` (pago, modo, nombre, tipo y número de documento, condición de IVA, domicilio). Se escribe al registrar el pago y no se actualiza nunca (CA-11). Que el comprobante lea de esa copia queda para la épica de facturación electrónica.
- `Cuit` como Value Object puro (sin Spring): 11 dígitos, dígito verificador por módulo 11 con pesos 5-4-3-2-7-6-5-4-3-2, prefijos válidos; es lo que rechaza CA-3. `VatCondition` como enum cerrado.
- Reglas de coherencia en el dominio (no en el controller): responsable inscripto o monotributista exige `CUIT` (CA-4); `DNI` solo con consumidor final.
- Dinero: no interviene. Permisos nuevos `BILLING_RECIPIENT_READ_OWN`, `BILLING_RECIPIENT_MANAGE_ANY`, alineados con E70 cuando se responda la decisión 3.

## 4. Rebanadas

| Rebanada | Entrega | Tamaño | Migración | Pantalla |
|---|---|---|---|---|
| S1 | `Cuit`, `VatCondition`, tablas de perfil e historial, `GET` y `PUT /me/billing-recipient`, `GET` y `PUT /students/{id}/billing-recipient`, historial, permisos, auditoría | ≤100k | 1 | — |
| S2 | Sección «Datos de facturación» en Mi perfil con confirmación Hoy / Nuevo y aviso de autorización (CA-7) | ≤80k | 0 | **mockup** |
| S3 | Bloque equivalente en la ficha del alumno para el personal, con historial | ≤70k | 0 | **mockup** |
| S4 | Copia por pago y renglón «Facturado a» en el detalle de pago, para alumno y administración | ≤80k | 1 | Ajuste de pantalla existente |

Orden: S1, luego S2 y S3 en paralelo, S4 al final. Todas cambian contrato (`contracts/openapi.json`, mocks, `domainErrorMessages.js`).

## 5. Criterios de aceptación

Rigen CA-1 a CA-13 del issue #1967. Se agregan:

- **CA-14** Dado el CUIT `20-12345678-6` y el mismo con un dígito cambiado, cuando se guardan, entonces el primero se acepta y el segundo se rechaza con «El CUIT no es válido» (test del VO con casos reales y límites: 10 y 12 dígitos, con y sin guiones).
- **CA-15** Dado un alumno con un tercero cargado, cuando el personal consulta la lista de pagos, entonces el servidor devuelve la copia del cobro y no el perfil actual (test: cambiar el perfil después de un pago no cambia el pago).
- **CA-16** Dado un cambio hecho por el alumno, cuando se guarda, entonces el historial registra al alumno como autor y el personal ve «Hoy / Nuevo / Quién / Cuándo».
- **CA-17** Dado un valor de IVA fuera de la lista cerrada, cuando se envía, entonces se rechaza (el enum no acepta texto libre).

Lista cerrada propuesta de condiciones (subconjunto del régimen de ARCA, RG 5616): responsable inscripto, monotributista, exento, consumidor final, no alcanzado. Las demás (exterior, ley 19.640, monotributo social) se suman cuando exista la facturación electrónica y las pida.

## 6. Pantallas

Mockup obligatorio (Artifact con `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel): sección en Mi perfil (S2), bloque en la ficha del alumno (S3) y renglón en el detalle de pago (S4). Pantallas hermanas: las solapas de `MiPerfil.jsx`, el cambio de correo con confirmación y el detalle de pago del alumno.

## 7. Observabilidad y seguridad

- Un alumno solo lee y edita lo suyo; otro alumno recibe 403 o 404, y Docente y Preceptor no reciben el dato desde el servidor (CA-6, CA-9).
- El número de documento va enmascarado en logs y en la auditoría general; el historial propio es el único lugar legible y su lectura exige el permiso de gestión.
- Datos personales de terceros: texto de privacidad a revisar con el abogado (ya hay textos modelo, DC-68); retención a fijar en `docs/context/data-retention.md` al implementar (decisión 7).
- Métrica «perfiles con tercero» sin identificadores, con enum local de tags.

## 8. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| 1 | (a) Un solo pagador, editable | Recomendada |
| 2 | (a) Los datos de facturación del alumno valen directo y quedan auditados | Gabriel |
| 3 | (a) Los ven y editan Administrativo y Dirección | Gabriel |
| 4 | (a) Por persona | Recomendada |
| 5 | (b) Con facturación apagada (`FeatureCode.BILLING`) se oculta | Recomendada |
| 6 | (b) Si es menor, los datos los carga solo la administración | Gabriel |
| 7 | (a) Retención de la copia por pago y del historial como los comprobantes (confirmar con el abogado) | Recomendada |
| 8 | (a) Las cinco condiciones de IVA propuestas en la primera versión | Recomendada |

