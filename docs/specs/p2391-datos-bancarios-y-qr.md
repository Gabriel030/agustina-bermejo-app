# Pedido 2391 — Datos bancarios y QR para pagos

> Spec corta, funcional y técnica, sin código. Issue [#2391](https://github.com/Gabriel030/agustina-bermejo-app/issues/2391), tarjeta 2 del tablero; DC-74 (18-dic-2026) lo difirió junto con facturación (fuera del MVP). Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`). **Toca plata** (a qué cuenta transfiere el alumno): ningún PR de implementación se mergea sin que Gabriel responda las decisiones del final.

## 1. Qué se pide

Que el instituto cargue y mantenga los datos de la cuenta a la que los alumnos transfieren (titular, CBU, alias) y la imagen del QR, y que el alumno los vea al pagar.

## 2. Relevamiento: la mitad ya existe

| Qué | Hoy | Evidencia |
|---|---|---|
| Datos guardados | `PaymentGatewayConfig`: `bankAlias` (50), `bankCbu` (22), `accountHolder` (100), `qrImagePath`, `mpEnabled`, quién y cuándo | `billing/entity/PaymentGatewayConfig.java`; V60 |
| Endpoints | `GET /payment-config`, `PUT /payment-config`, `POST /payment-config/qr`, `GET /payment-config/qr-image` | `billing/controller/PaymentGatewayConfigController.java`; `contracts/openapi.json` |
| Permiso | Escribir exige `billing.manage_payment_gateway`; leer es para cualquier usuario autenticado | `PaymentGatewayConfigController.java:54-73`; V410 y V431 |
| Validación | Solo largo máximo (`@Size`); sin formato de CBU ni de alias | `billing/dto/UpdatePaymentGatewayConfigRequest.java` |
| QR | Solo PNG o JPEG con verificación de firma del archivo; reemplazar borra el anterior al confirmar | `shared/storage/FileStorageService.storeQr`; `UploadQrImageTransaction` |
| Historial | Cada cambio de alias, CBU, titular, QR y pasarela se guarda (`PaymentGatewayConfigChange`, V156), pero **no hay endpoint que lo lea** | `billing/payment/domain/PaymentGatewayConfigChange.java` |
| Vista del alumno | Paso «Datos bancarios» con titular, CBU, alias (botón copiar) y QR | `frontend/src/features/billing/pages/AlumnoPagarTransferencia.jsx`; `AlumnoPagarSeleccion.jsx:66`; `features/enrollment/components/BankAccountDetails.jsx` |
| Pantalla para **cargar** los datos | **No existe**: ningún archivo del frontend usa el permiso ni el `PUT` ni la subida del QR | `git grep -n "manage_payment_gateway\|payment-config/qr" -- frontend/src` solo da tests y el baseline del contrato |
| Comprobante | Con D-267 el comprobante lleva CBU o alias y titular del **alumno** (para devoluciones); eso es otra cuenta | `docs/billing/decision-registry.md`, D-267 |

Conclusión: el modelo, la API, el permiso y la vista del alumno están. Faltan una pantalla para Dirección, validar formato, leer el historial y un par de reglas de seguridad.

## 3. Diseño (PROPUESTA)

- **Validación de formato** en un Value Object de dominio (`BankCbu`, `BankAlias`), no en el DTO: CBU de 22 dígitos con los dos dígitos verificadores del BCRA; alias de 6 a 20 caracteres (letras, números, punto y guion). El alias se normaliza a mayúsculas al guardar. Los tests usan CBU de prueba con dígitos verificadores correctos, generados por el propio test, no de cuentas reales.
- **Lectura del historial**: `GET /payment-config/changes` con paginación, tras el permiso de gestión. Los campos del historial ya están: solo se expone, sin migración.
- **Aviso al cambiar**: cuando cambia el CBU o el alias, se registra el cambio y se avisa por el canal interno a Dirección y Administrativo; un cambio de cuenta es la señal clásica de un fraude interno.
- **Doble confirmación**: la pantalla pide confirmar con «Hoy / Nuevo» antes de guardar un CBU o alias nuevo (patrón de Mi perfil).
- **QR**: se valida tamaño (propuesta: hasta 2 MB) y que sea imagen cuadrada de al menos 200 px; el tope global de subidas no se verificó acá. El alumno ve el QR con el mismo texto de la cuenta, para poder cotejar.
- **Lectura por el alumno**: sigue abierta a cualquier autenticado (la necesita para pagar). Sin cambio de contrato en ese endpoint.
- Qué NO incluye: QR dinámico por cuota o interoperable (otro tema, requiere un proveedor de pago); conciliación automática de transferencias.

## 4. Rebanadas

| Rebanada | Entrega | Tamaño | Migración | Pantalla |
|---|---|---|---|---|
| S1 | `BankCbu` y `BankAlias` (validación y normalización), `GET /payment-config/changes`, validación de tamaño del QR; contrato, mocks y `domainErrorMessages.js` | ≤80k | 0 | — |
| S2 | Pantalla «Datos para recibir pagos» para Dirección: formulario con confirmación Hoy / Nuevo, subida del QR con vista previa y lista del historial | ≤90k | 0 | **mockup** |
| S3 | Aviso interno al cambiar CBU o alias (según decisión 2) | ≤40k | 0 | — |

S2 depende de S1. Los cambios de contrato son aditivos (un endpoint nuevo y errores nuevos de validación sobre un `PUT` que hoy acepta cualquier texto: el endurecimiento rechaza lo que antes se guardaba, y se declara en el PR).

## 5. Criterios de aceptación

- **CA-1** Dado un CBU de 22 dígitos con los verificadores correctos, cuando Dirección lo guarda, entonces se guarda; con un dígito cambiado, con 21 o 23 dígitos o con letras, se rechaza con un mensaje en castellano.
- **CA-2** Dado un alias `mi.alias.pago`, cuando se guarda, entonces queda en mayúsculas; con 5 o 21 caracteres o con un espacio, se rechaza.
- **CA-3** Dado un usuario sin `billing.manage_payment_gateway`, cuando intenta guardar o subir el QR, entonces recibe 403 y no cambia nada.
- **CA-4** Dado un cambio de CBU, cuando se guarda, entonces el historial muestra quién, cuándo, el valor anterior y el nuevo, y la pantalla de Dirección lo lista.
- **CA-5** Dado un archivo que no es PNG ni JPEG (o con la firma cambiada), cuando se sube como QR, entonces se rechaza y el QR anterior sigue vigente.
- **CA-6** Dada la subida de un QR nuevo, cuando la transacción falla, entonces el archivo nuevo se borra y el anterior sigue (`UploadQrImageTransaction` ya borra el archivo nuevo con `deleteIfRolledBack`; S1 agrega el test con una falla forzada).
- **CA-7** Dado un alumno en el paso de transferencia, cuando se cambian los datos, entonces ve los nuevos al recargar y el botón «copiar» copia el CBU vigente.
- **CA-8** Dado el historial, cuando se pide sin permiso de gestión, entonces recibe 403.
- **CA-9** Dados los logs y la auditoría general, cuando se cambia el CBU, entonces el valor va enmascarado (ya lo hace `AuditValueMasker`; test de que el nuevo endpoint no lo desenmascara).

## 6. Pantallas

Mockup obligatorio (Artifact con `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel) para S2. Pantallas hermanas: el paso «Datos bancarios» del alumno (para ver cómo se muestra lo que se carga), «Configurar cobro» de facturación y las pantallas de configuración con confirmación Hoy / Nuevo.

## 7. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| 1 | (a) La cuenta bancaria la carga y cambia solo Dirección | Gabriel |
| 2 | (a) Al cambiar el CBU o el alias se avisa a Dirección y Administrativo | Gabriel |
| 3 | (a) Se valida el CBU con dígitos verificadores | Recomendada |
| 4 | (a) Una sola cuenta por instituto | Recomendada |
| 5 | (b) Se implementa ahora (S1, S2 y el aviso de S3): reemplaza el diferimiento de DC-74 | Gabriel |

