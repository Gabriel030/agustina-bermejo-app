# E44 — Reglas comerciales de cobro: medio de pago, cantidad de materias y pronto pago

Estado: **spec para revisión del dueño** (no hay código nuevo). Toca **plata** (billing): el PR de implementación de cada rebanada queda abierto y verde para que lo revise Gabriel. Issue [#1956](https://github.com/Gabriel030/agustina-bermejo-app/issues/1956). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). El issue ya traía criterios y decisiones; esta spec los verifica, descarta lo que ya está hecho y declara los solapamientos con E57.

## 1. Estado real (verificado)

| Pieza | Estado | Evidencia |
|---|---|---|
| D. Simulador de cuota para el personal | **Hecho** | `85d735244` (#1998) y `5913ce81f` (#2016); front en `features/billing/fee-simulator/` (ruta `simulador-de-cuota` en `roleMenu.js:25`); contrato `/fee-simulations`; núcleo `billing/invoice/domain/issuing/InvoiceIssuingSimulator` y `DiscountSimulationEntry` |
| Tipos de descuento | Siguen siendo `SCHOLARSHIP`, `COHORT_PROMOTION`, `ANNUAL_UPFRONT`, `PAYMENT_METHOD`, `COHORT_ENTRY`; **no hay tipos de pronto pago ni de cantidad de materias** | `billing/discount/domain/DiscountDefinitionType.java` |
| «Forma de pago» en el catálogo | Sigue **no ofrecido** | `DiscountTypeAvailableInCatalogPolicy` (`NOT_OFFERED = {COHORT_ENTRY, PAYMENT_METHOD}`, decisiones D-287 y D-240); D-305 y D-387 lo difieren al backlog «junto con los cupones» (`docs/billing/decision-registry.md:397,407`) |
| Mora | Política única con tasa diaria; `lateFeeChargingEnabled` queda en `false` (V107, V110) y **ningún endpoint lo cambia** | migraciones y `LatePaymentTerms` |
| A, B, C | **Sin código** | no hay tipos, políticas ni escalas |
| Puertos de catálogo y otorgamiento de descuentos | Existen (E57) | `c61493140` (#2560): `DiscountCatalogPort` y `DiscountGrantPort` en `shared/module` |

Último Flyway en `origin/develop`: V673. La facturación **ya no está congelada** (DC-51, `docs/cell/decisions.md:88`).

## 2. Solapamientos

- **E57 (CRM comercial, descuentos a interesados):** E57-B ya otorga ofertas de descuento a interesados con aprobación y excepciones (`7351b80e0`, #2600 aprox.) a través de `DiscountGrantPort`. Los descuentos de E44 son **del catálogo** (automáticos por regla), los de E57 son **otorgados** a una persona. La regla vigente (D-295/D-323: gana el menor precio en pesos; empate: beca, cohorte, pago anual, forma de pago, prioridad, antigüedad) tiene que seguir decidiendo entre ambos. E44 **no cambia** esa regla, solo suma tipos al desempate (Q3 define dónde caen).
- **E58 (reversas y anulaciones de billing):** anular un cobro o una corrida debe deshacer también el descuento de pronto pago o de medio de pago; los tests de E58 P3/P4 son el modelo. Cada rebanada de E44 declara su reversa (CA-4 del issue es el caso de comprobante rechazado).
- **E57-F (cobranza) y E64 (cohortes):** la cantidad de materias (B) cuenta inscripciones vigentes de una carrera en el período; si E64 cambia plan o cohorte de un alumno a mitad de período, el conteo usa la inscripción del momento de emitir (CA-9 del issue). La cohorte de ingreso (`COHORT_ENTRY`) sigue diferida.
- **E3 F6 (proyección de ingresos):** `GET /billing/forecast` proyecta lo cobrable; los nuevos descuentos tienen que reflejarse ahí (si el pronto pago reduce el cobrado esperado, la proyección lo recibe del mismo cálculo, sin fórmula paralela). Hay que coordinar con quien mantenga el forecast.
- **E37 (aula):** el aula no cobra (DC-50); sin cambios.
- **E39-F (exportaciones de cobranza) y E41 (comunicación):** sin solapamiento funcional; E41 puede avisar vencimientos del pronto pago (fuera de alcance).
- **Pasarela (E18/E21 aprox.):** A necesita que el cobro por pasarela esté probado; verificar el estado al planificar (no se verificó acá).

## 3. Marco legal a validar (sin resolver acá)

La ley 25.065, art. 37, impide diferenciar el precio entre contado y tarjeta en un pago; hubo sanciones por recargar el pago con tarjeta. No se encontró nada específico sobre cuotas educativas. **Recomendación: solo descuentos por medio (efectivo o transferencia), sin recargo** (Q1). Una validación con abogado es previa a cualquier recargo; no la reemplaza esta spec.

## 4. Rebanadas

Se recomienda hacerlas **en serie**: A, B y C comparten el punto donde se elige el descuento ganador.

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (C) | Pronto pago: tipo `EARLY_PAYMENT` con «día del mes límite» (Q5), fecha de pago = fecha del comprobante (D-243), nunca en cuota vencida ni en pago anual | ≤90k | 1 (tipo y parámetros) | Alta/aprobación de la regla: **mockup** |
| S2 (A) | Descuento por medio de pago: se habilita el tipo `PAYMENT_METHOD` en el catálogo, se resuelve **al pagar**, importes por medio en la pantalla de pago; actualiza D-305 y D-387 en el mismo PR | ≤100k | 1 | Selección de medio con importes (alumno): **mockup** |
| S3 (B) | Descuento por cantidad de materias: escala configurable por tramo (Q3), conteo de inscripciones vigentes de la carrera, se guarda cuántas se contaron | ≤90k | 1–2 (tipo, escala) | Escala en el alta de la regla: **mockup** (misma pantalla que S1) |
| S4 | Simulador: explica los tipos nuevos y su motivo de descarte (extiende el ya existente) | ≤50k | 0 | Ajuste de pantalla existente |
| S5 (opcional, Q9) | Interruptor de recargo por mora con doble aprobación | ≤60k | 1 | **Mockup** |

Total estimado: 3–5 migraciones. Todas cambian contrato (`contracts/openapi.json`, mocks, `domainErrorMessages.js`).

## 5. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-7 (A → S2), CA-8 a CA-11 (B → S3), CA-12 a CA-16 (C → S1) y CA-17 a CA-19 (D, ya cumplidos por #1998; S4 los vuelve a verificar con los tipos nuevos) del issue #1956. Se agregan:

- **CA-20** Dado un pronto pago del 5 % con día límite 10 y una cuota de $100.000 (`Money`), cuando se paga el día 10, entonces el descuento es `Money` $5.000 y el importe final $95.000; el día 11 el importe es $100.000 y no hay descuento (CA-12 con importes concretos, sin redondeos propios: se usa el VO `Percentage` y `Money`).
- **CA-21** Dados una beca del 30 % y un pronto pago del 5 %, cuando se calcula, entonces gana la beca (menor precio) y el pronto pago figura como descartado con su motivo en el simulador (CA-17), **sin acumularse** (Q2 recomendada).
- **CA-22** Dada una oferta de descuento otorgada por E57 a un interesado y un descuento de catálogo por medio de pago, cuando el alumno paga por transferencia, entonces se aplica el que deje el menor precio y el otro queda registrado como no aplicado; no se suman.
- **CA-23** Dado un cobro anulado por E58 con descuento de medio de pago, cuando se anula, entonces la cuota vuelve al importe sin descuento y la anulación deja traza de ambos montos.
- **CA-24** Dado el catálogo, cuando la regla `PAYMENT_METHOD` está aprobada pero el módulo de pagos en efectivo o transferencia está apagado (`FeatureCode.PAYMENT_METHOD_*`), entonces el alumno no ve ese medio ni su descuento.
- **CA-25** Dada una regla aprobada con vigencia futura, cuando ya existe una cuota emitida, entonces la cuota emitida no cambia (CA-6 / «no recalcular cuotas ya emitidas»).
- **CA-26** Dado un cambio de la escala de materias, cuando se aprueba, entonces el historial muestra «Hoy / Nuevo / Diferencia» y rige solo desde la fecha elegida, sin afectar lo emitido.

## 6. Pantallas y mockups

Mockup obligatorio (Artifact, `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel): alta y aprobación de regla en dos pasos; selección de medio de pago del alumno con importes; y S5 si se hace. Pantallas hermanas a copiar: el catálogo de descuentos de billing (circuito Administrativo propone / Dirección aprueba), la pantalla de pago del alumno y el simulador de cuota existente. Importes siempre con el formateador `Money` del repo, nunca a mano; porcentajes con `Percentage`.

## 7. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) Sin recargo por medio de pago: solo descuento por transferencia o efectivo | Gabriel |
| Q2 | Acumulación según DC-140 a DC-147: entre ofertas y campañas se aplica solo la de mayor beneficio; los descuentos automáticos para todos (medio de pago y pago anual) se suman; la beca no se combina con el pago anual | Gabriel |
| Q3 | (a) Cuota reducida a quien cursa hasta N materias | Recomendada |
| Q4 | (a) Cuentan las inscripciones vigentes de esa carrera en el período | Recomendada |
| Q5 | (a) Pagar a tiempo es hasta un día fijo del mes | Recomendada |
| Q6 | (a) Descuento por medio solo si se paga el total con ese medio | Recomendada |
| Q7 | (a) El descuento por medio se calcula al pagar (consistente con D-305) | Recomendada |
| Q8 | (a) Se empieza por pronto pago | Recomendada |
| Q9 | El recargo por mora ya implementado (D-061, D-239, D-288) queda como está, sin cambios: no se agrega activación ni doble aprobación | Gabriel |
| Q10 | (a) Los descuentos por medio de pago no se anuncian en la comunicación de vencimiento por ahora | Recomendada |

## 8. Observabilidad y seguridad

Cada descuento aplicado se registra con tipo, monto y regla (como los vigentes); métricas de «descuento aplicado por tipo» con enum local de tags; la aprobación de reglas sigue el circuito vigente y queda en auditoría; ningún cálculo usa redondeos propios (`Money`/`Percentage`); decisiones nuevas al registro `docs/billing/decision-registry.md` en el mismo PR (cambia D-305 y D-387).
