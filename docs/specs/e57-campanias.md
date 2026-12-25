# E57 — Campañas del CRM

> Spec corta, funcional y técnica. Épica E57 (#2088). Decisiones de Gabriel DC-114 y DC-115 (21-dic-2026) y DC-140 a DC-147 (23-dic-2026, presupuesto y descuentos). Relevada contra `origin/develop`.
> Mockup: pendiente de aprobación (Artifact «Campañas», Dirección B, revisado por `ux-advisor`). No se codea ninguna pantalla sin esa aprobación.

## 1. Qué se pide y qué no

Una **campaña** apunta a una definición general del catálogo de facturación, **promoción de cohorte** (`COHORT_PROMOTION`) o **ingreso de cohorte** (`COHORT_ENTRY`), con una vigencia y una carrera o cohorte. El CRM la difunde a los interesados (ficha del interesado, oferta académica, comunicación) y mide cuántos interesados de la campaña se inscribieron.

**El CRM no define, calcula ni otorga descuentos.** Facturación es el único catálogo (`discount_definition`) y aplica el descuento con su propia regla de emisión. Toda campaña consume la partida **Promociones** del presupuesto único de descuentos del CRM (sección 3.1). La campaña referencia la definición por id y nunca copia su porcentaje, monto ni condiciones.

**Fuera de alcance:** crear o editar definiciones (se hace en facturación); ofertas caso por caso (E57-B, quedan solo con beca e individual); pago anual (módulo `billing/annualupfront`, pantalla propia en facturación); segmentación avanzada o envío masivo propio (se reutiliza el asistente de masivos existente).

## 2. Relevamiento

| Qué | Dónde hoy | Consecuencia |
|---|---|---|
| Catálogo de descuentos | `billing/discount`, `DiscountDefinitionType` (`SCHOLARSHIP`, `COHORT_PROMOTION`, `ANNUAL_UPFRONT`, `PAYMENT_METHOD`, `COHORT_ENTRY`); puerto `shared/module/DiscountCatalogPort` | La campaña lista y valida contra el puerto; no importa clases de billing |
| Alcance de la promoción de cohorte | `discount_definition.program_cohort_id`, `enrollment_window_from/to`, `quota` (V154) | La vigencia y el alcance de la campaña no pueden contradecir los de la definición: se valida al activar |
| Interesados | `enrollment`: `ProspectStage`, `ProspectSource`, seguimiento | La atribución es un dato nuevo del interesado |
| Ofertas | `crm/offer`, `discount_offer.discount_definition_id` | Se acotan a beca e individual; no se mezclan con campañas |
| Concepto de campaña | No existe en el código | Todo es nuevo: módulo `crm/campaign` |

## 3. Modelo

- `campaign`: id, nombre, `discount_definition_id`, `kind` (`COHORT_PROMOTION` o `COHORT_ENTRY`, copiado del catálogo al crear y verificado al activar), `program_id`, `program_cohort_id` (opcional), `valid_from`, `valid_to`, estado (`DRAFT`, `ACTIVE`, `ENDED`), auditoría.
- `campaign_channel`: campaña y canal de difusión (`PROSPECT_CARD`, `ACADEMIC_OFFER`, `COMMUNICATION`).
- Atribución: `prospect_campaign_attribution` (prospect_id, campaign_id, `attributed_at`, canal). Un interesado puede estar en más de una campaña; una inscripción cuenta una sola vez por campaña.
- Conversión: un interesado de la campaña **se inscribió** cuando se aprueba una inscripción suya en la carrera o cohorte de la campaña dentro de la vigencia (evento `ProgramApplicationApprovedEvent`, ya existente). No se infiere de la factura.
- Permisos nuevos: `CRM_CAMPAIGN_READ` y `CRM_CAMPAIGN_MANAGE` (Director y Administrativo lectura; Director gestión). Cada alta, edición, activación y fin se audita.

### 3.1 Presupuesto único de descuentos (DC-140 a DC-147)

Hay **un solo presupuesto de descuentos en el CRM**, con tres **partidas**, cada una con su subtope: `SCHOLARSHIPS` (becas), `CAMPAIGNS` (promociones de campañas) y `INDIVIDUAL_OFFERS` (ofertas individuales). Todo descuento que no sea automático para todos consume su partida. El catálogo sigue siendo único y vive en Facturación.

**Qué cambia en el presupuesto que ya existe** (`crm/budget`, V570; hoy 5 categorías `ENROLLMENT_FEE`, `SCHOLARSHIP_INSTALLMENTS`, `FULL_PAYMENT`, `COURSE`, `RETENTION` por trimestre):

| Tema | Hoy | Pasa a ser |
|---|---|---|
| Partidas | Categoría por tipo de cobro, un tope por categoría y trimestre | Tres partidas con subtope; un descuento consume la partida que corresponde a su origen (beca, campaña, oferta individual), no a su tipo de cobro |
| Período | Trimestre (`period_year`, `period_quarter`) | Año académico: un tope por partida y año |
| Reserva | Al aprobarse la oferta se reserva su costo; se consume al inscribirse | Al aprobarse la inscripción se reserva lo que cuesta el descuento en las cuotas del año académico en curso; se libera si la inscripción se cae; cada año se vuelve a reservar |
| Aprobación de ofertas | Aprueba quien tiene `crm.approve_discount_offer`; el Director aprueba las excepciones | Umbral por permiso: hasta el porcentaje que configura el Director aprueba quien tiene el permiso de ofertas; por encima escala al Director; se registra quién aprobó |
| Tope | Bloquea al llegar al 100 %; excepción aprobada por el Director | Alerta al 80 %; al 100 % bloquea salvo excepción aprobada por el Director, registrada como la actual |
| Indicadores | Tope, reservado, consumido, saldo | Se suma la **tasa de descuento** (total descontado sobre la cuota bruta), total y por partida, incluidos los automáticos, junto al consumido |

**Migración de datos:** cada fila de `discount_budget` pasa a la partida según su categoría (`SCHOLARSHIP_INSTALLMENTS` y las categorías de beca a `SCHOLARSHIPS`; las que hoy cubren ofertas individuales a `INDIVIDUAL_OFFERS`; `CAMPAIGNS` arranca vacía). Los trimestres de un mismo año se suman en el tope anual de la partida y los movimientos (`discount_budget_entry`) conservan su historia apuntando a la partida nueva. El mapeo exacto de las categorías sin partida clara (`ENROLLMENT_FEE`, `FULL_PAYMENT`, `COURSE`, `RETENTION`) se confirma con los datos de producción antes de la migración; el número de migración sale de `scripts/next-migration.sh`.

**Qué cambia en Facturación (regla de acumulación):** entre ofertas y campañas se aplica **solo la de mayor beneficio**; los descuentos automáticos para todos (pago anual, medio de pago) **sí se suman**. Hoy el motor de emisión ya elige el descuento más favorable entre los que compiten (D-129, D-295, D-323, simulación D-547), así que ofertas y campañas encajan en esa regla sin cambiarla. **Posible choque:** `ScholarshipNotAvailableWithAnnualUpfrontPolicy` impide hoy otorgar una beca con pago anual, y la regla nueva pide que el pago anual se sume. No se cambia nada en Facturación sin que Gabriel lo confirme (ver sección 6).

**Atribución:** por canal de difusión y por coincidencia de carrera o cohorte y vigencia. El descuento de una campaña sale de la partida `CAMPAIGNS` cuando se aprueba la inscripción del interesado atribuido.

## 4. Rebanadas

| # | Rebanada | Depende de | Contrato |
|---|---|---|---|
| B1 | Backend: partidas del presupuesto, tope anual por partida y migración de los datos actuales | V570, `crm/budget` | Aditivo con migración |
| B2 | Backend: umbral de aprobación de ofertas por permiso y porcentaje configurable por el Director | B1 | Aditivo |
| B3 | Backend: reserva anual al aprobarse la inscripción y liberación si se cae | B1, evento de inscripción aprobada | Aditivo |
| B4 | Backend: alerta al 80 %, bloqueo al 100 % y excepción registrada | B1 | Aditivo |
| B5 | Backend: indicador «tasa de descuento» total y por partida | B1, lectura de facturación | Aditivo |
| B6 | Facturación: el descuento propio (beca, oferta, campaña) se calcula sobre el precio con marketing y gana uno solo por renglón (`BestDiscountPerInvoiceLinePolicy`, sin cambio); Dirección configura la vigencia (desde y hasta, o cantidad de cuotas) y el tope por factura de cada descuento; la beca sigue bloqueada con pago anual; sin tope global | Decisión de Gabriel del 25-dic-2026; mockup aprobado para la pantalla | Sin cambio de contrato salvo que falte editar una definición |
| S1 | Backend: campaña (CRUD, estados, validación contra el catálogo), permisos, auditoría, migración | DiscountCatalogPort, B1 | Aditivo |
| S2 | Backend: atribución de interesados, conversión y consumo de la partida `CAMPAIGNS` | S1, B3, evento de inscripción aprobada | Aditivo |
| S3 | Frontend: lista, alta y detalle de campañas | S1, S2, mockup aprobado | Mocks MSW y mensajes de error de dominio |
| S4 | Difusión: banner de campaña en la ficha del interesado y en la oferta académica | S3 | Aditivo |
| S5 | Difusión por comunicación (asistente de masivos con la campaña como segmento) | S3, E29 | Sin cambio |

La migración sale de `scripts/next-migration.sh` y se revalida con `--check`.

## 5. Criterios de aceptación

**B1 a B6 (presupuesto)**
- Dado un presupuesto anual con tope de 1.000.000 en `CAMPAIGNS`, cuando se aprueba una inscripción con campaña cuyo descuento cuesta 100.000 en las cuotas del año en curso, entonces la partida muestra 100.000 reservados y 900.000 de saldo.
- Dado esa inscripción reservada, cuando la inscripción se cae, entonces la reserva se libera y el saldo vuelve a 1.000.000.
- Dado un año académico nuevo, cuando se aprueba una inscripción, entonces reserva contra el tope del año nuevo y no arrastra el saldo del anterior.
- Dado un umbral de oferta del 20 % configurado por el Director, cuando quien tiene el permiso de ofertas aprueba una oferta del 15 %, entonces queda aprobada y se registra quién la aprobó; con una del 25 % queda pendiente del Director.
- Dado una partida con 80 % consumido, cuando se reserva un descuento nuevo, entonces la operación se concreta y la partida muestra alerta.
- Dado una partida al 100 %, cuando se intenta reservar otro descuento, entonces se rechaza con `DISCOUNT_BUDGET_CEILING_REACHED`; con una excepción aprobada por el Director queda reservado y la excepción registrada con motivo y autor.
- Dado una oferta de 10 % y una campaña de 15 % sobre la misma cuota de 100,00, entonces se aplica solo la campaña (85,00) y la oferta no consume partida.
- Dado un pago anual con descuento automático de 5 % y una campaña de 15 %, entonces se suman los dos (según la decisión pendiente de la sección 6).
- Dado 100,00 de cuota bruta y 18,00 descontados en total (de los cuales 5,00 automáticos), entonces la tasa de descuento es 18,0 % total y se muestra por partida junto al consumido, con las reglas de porcentaje existentes.
- Dado el presupuesto migrado, entonces la suma de topes y de movimientos por partida coincide con la de las categorías de origen.

**S1**
- Dado el catálogo con una definición `COHORT_PROMOTION` vigente, cuando el Director crea una campaña apuntando a ella, entonces queda en `DRAFT` con `kind=COHORT_PROMOTION` y sin copiar el porcentaje.
- Dado una definición `SCHOLARSHIP` o `ANNUAL_UPFRONT`, cuando se crea una campaña, entonces se rechaza con `CAMPAIGN_DEFINITION_TYPE_NOT_ALLOWED`.
- Dado una definición inexistente o archivada, cuando se crea o activa, entonces se rechaza con `CAMPAIGN_DEFINITION_UNAVAILABLE`.
- Dado una campaña cuya vigencia excede la ventana de inscripción de la definición, cuando se activa, entonces se rechaza con `CAMPAIGN_OUTSIDE_DEFINITION_WINDOW`.
- Dado una campaña `DRAFT` válida, cuando el Director la activa, entonces pasa a `ACTIVE` y queda auditado; activarla de nuevo no cambia nada (idempotente).
- Dado el vencimiento de `valid_to`, cuando corre el job diario, entonces la campaña pasa a `ENDED`.
- Dado un usuario sin `CRM_CAMPAIGN_MANAGE`, cuando intenta crear o activar, entonces recibe 403.

**S2**
- Dado una inscripción aprobada con campaña activa, entonces el costo se reserva en la partida `CAMPAIGNS`, no en la de ofertas ni en la de becas.
- Dado un interesado de una campaña `ACTIVE`, cuando se aprueba su inscripción en la carrera de la campaña dentro de la vigencia, entonces la métrica de la campaña suma un inscripto.
- Dado el mismo interesado con dos aprobaciones, entonces cuenta una vez.
- Dado una inscripción fuera de la vigencia o de otra carrera, entonces no cuenta.
- Dado una campaña con 40 alcanzados y 6 inscriptos, entonces la conversión es 15,0 % calculada con el formateador y las reglas de porcentaje existentes, sin redondeos propios.
- Dado una campaña sin alcanzados, entonces la conversión es vacía, no 0 %.

**S3 a S5** (a completar con el mockup aprobado)
- Dado una campaña `ACTIVE`, cuando el Director abre la ficha de un interesado de esa carrera, entonces ve el aviso de la campaña con el nombre de la definición y su vigencia.
- Dado una campaña `ENDED` o `DRAFT`, entonces no se muestra en ninguna ficha ni en la oferta académica.
- Dado una campaña con descuento aplicable, el importe que ve el interesado sale del motor de simulación de facturación (D-547), no de una cuenta del CRM.

## 6. Decisiones

Cerradas por Gabriel el 23-dic-2026 tras una investigación de mercado (Ellucian, Oracle, Stripe, Chargebee, Salesforce CPQ y NACUBO); registradas como DC-140 a DC-147 en `docs/cell/decisions.md`:

1. Catálogo único en Facturación, sin cambios.
2. Un solo presupuesto de descuentos en el CRM, con tres partidas y un subtope cada una: becas, promociones de campañas y ofertas individuales.
3. Ofertas: umbral de aprobación por permiso, con el porcentaje que configura el Director; por encima escala al Director; se registra quién aprobó.
4. Tope de partida: alerta al 80 %; al 100 % bloquea, salvo excepción aprobada por el Director y registrada.
5. Reserva al aprobarse la inscripción por el costo del descuento en las cuotas del año académico en curso; se libera si se cae; el presupuesto es anual.
6. Acumulación: entre ofertas y campañas, solo la de mayor beneficio; los automáticos para todos (pago anual, medio de pago) se suman.
7. Indicador «tasa de descuento» total y por partida, incluidos los automáticos.
8. Atribución de campañas por canal y por carrera o cohorte y vigencia. El descuento individual ya está resuelto (#2707).

**Resuelto por Gabriel el 25-dic-2026 (reemplaza la regla 6 de acumulación):** nunca hay descuento sobre descuento; en cada renglón de la factura gana un solo descuento, como hoy. El descuento propio se calcula sobre el precio con marketing (`chargeAmount`). La beca sigue bloqueada con pago anual (`ScholarshipNotAvailableWithAnnualUpfrontPolicy`). Lo configurable por Dirección es la vigencia de cada descuento (`available_from`, `available_until` o `installments_total`) y su tope por factura (`cap_per_invoice`); no hay tope global ni matriz de combinación.

## 7. Verificación prevista

Tests de integración por criterio, contrato con `scripts/contract-diff.sh`, matriz de permisos, `ModularityTest` y `ArchitectureTest`, y E2E del recorrido: campaña activa → interesado → inscripción aprobada → métrica de conversión → cuota con descuento emitida por facturación.
