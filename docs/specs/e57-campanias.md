# E57 — Campañas del CRM

> Spec corta, funcional y técnica. Épica E57 (#2088). Decisiones de Gabriel DC-114 y DC-115 (21-dic-2026). Relevada contra `origin/develop`.
> Mockup: pendiente de aprobación (Artifact «Campañas», Dirección B, revisado por `ux-advisor`). No se codea ninguna pantalla sin esa aprobación.

## 1. Qué se pide y qué no

Una **campaña** apunta a una definición general del catálogo de facturación, **promoción de cohorte** (`COHORT_PROMOTION`) o **ingreso de cohorte** (`COHORT_ENTRY`), con una vigencia y una carrera o cohorte. El CRM la difunde a los interesados (ficha del interesado, oferta académica, comunicación) y mide cuántos interesados de la campaña se inscribieron.

**El CRM no define, calcula ni otorga descuentos.** Facturación es el único catálogo (`discount_definition`) y aplica el descuento con su propia regla de emisión. La campaña referencia la definición por id y nunca copia su porcentaje, monto ni condiciones.

**Fuera de alcance:** crear o editar definiciones (se hace en facturación); ofertas caso por caso (E57-B, quedan solo con beca e individual); pago anual (módulo `billing/annualupfront`, pantalla propia en facturación); presupuesto de descuentos (las campañas no lo consumen: el costo lo absorbe la regla de facturación); segmentación avanzada o envío masivo propio (se reutiliza el asistente de masivos existente).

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

## 4. Rebanadas

| # | Rebanada | Depende de | Contrato |
|---|---|---|---|
| S1 | Backend: campaña (CRUD, estados, validación contra el catálogo), permisos, auditoría, migración | DiscountCatalogPort | Aditivo |
| S2 | Backend: atribución de interesados y métricas de conversión | S1, evento de inscripción aprobada | Aditivo |
| S3 | Frontend: lista, alta y detalle de campañas | S1, S2, mockup aprobado | Mocks MSW y mensajes de error de dominio |
| S4 | Difusión: banner de campaña en la ficha del interesado y en la oferta académica | S3 | Aditivo |
| S5 | Difusión por comunicación (asistente de masivos con la campaña como segmento) | S3, E29 | Sin cambio |

La migración sale de `scripts/next-migration.sh` y se revalida con `--check`.

## 5. Criterios de aceptación

**S1**
- Dado el catálogo con una definición `COHORT_PROMOTION` vigente, cuando el Director crea una campaña apuntando a ella, entonces queda en `DRAFT` con `kind=COHORT_PROMOTION` y sin copiar el porcentaje.
- Dado una definición `SCHOLARSHIP` o `ANNUAL_UPFRONT`, cuando se crea una campaña, entonces se rechaza con `CAMPAIGN_DEFINITION_TYPE_NOT_ALLOWED`.
- Dado una definición inexistente o archivada, cuando se crea o activa, entonces se rechaza con `CAMPAIGN_DEFINITION_UNAVAILABLE`.
- Dado una campaña cuya vigencia excede la ventana de inscripción de la definición, cuando se activa, entonces se rechaza con `CAMPAIGN_OUTSIDE_DEFINITION_WINDOW`.
- Dado una campaña `DRAFT` válida, cuando el Director la activa, entonces pasa a `ACTIVE` y queda auditado; activarla de nuevo no cambia nada (idempotente).
- Dado el vencimiento de `valid_to`, cuando corre el job diario, entonces la campaña pasa a `ENDED`.
- Dado un usuario sin `CRM_CAMPAIGN_MANAGE`, cuando intenta crear o activar, entonces recibe 403.

**S2**
- Dado un interesado de una campaña `ACTIVE`, cuando se aprueba su inscripción en la carrera de la campaña dentro de la vigencia, entonces la métrica de la campaña suma un inscripto.
- Dado el mismo interesado con dos aprobaciones, entonces cuenta una vez.
- Dado una inscripción fuera de la vigencia o de otra carrera, entonces no cuenta.
- Dado una campaña con 40 alcanzados y 6 inscriptos, entonces la conversión es 15,0 % calculada con el formateador y las reglas de porcentaje existentes, sin redondeos propios.
- Dado una campaña sin alcanzados, entonces la conversión es vacía, no 0 %.

**S3 a S5** (a completar con el mockup aprobado)
- Dado una campaña `ACTIVE`, cuando el Director abre la ficha de un interesado de esa carrera, entonces ve el aviso de la campaña con el nombre de la definición y su vigencia.
- Dado una campaña `ENDED` o `DRAFT`, entonces no se muestra en ninguna ficha ni en la oferta académica.
- Dado una campaña con descuento aplicable, el importe que ve el interesado sale del motor de simulación de facturación (D-547), no de una cuenta del CRM.

## 6. Decisiones abiertas para Gabriel

1. **Descuento individual.** No existe en el catálogo: hace falta una definición nueva `INDIVIDUAL` en facturación o una beca con monto ad hoc. Recomendación: definición nueva `INDIVIDUAL`, sin alcance por cohorte.
2. **Atribución.** Recomendación: explícita al difundir (canal) y por coincidencia de carrera o cohorte y vigencia, no por texto libre.
3. **Presupuesto.** Recomendación: las campañas no consumen presupuesto de descuentos; si se quiere un tope, se usa el `quota` de la definición, que ya existe.

## 7. Verificación prevista

Tests de integración por criterio, contrato con `scripts/contract-diff.sh`, matriz de permisos, `ModularityTest` y `ArchitectureTest`, y E2E del recorrido: campaña activa → interesado → inscripción aprobada → métrica de conversión → cuota con descuento emitida por facturación.
