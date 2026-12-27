# ADR 0005 — Venta por instituto: infraestructura separada y módulos activables

> Verificado: 2026-10-31, commit `cd1ede80`. Estado del panel central (E56) y del MFA verificado el 2026-12-18 contra `origin/develop`.

- **Estado:** aceptado (decisiones de Gabriel del 3-oct-2026; el módulo `platform` y el rol `PLATFORM_ADMIN` como diseño aceptado el 31-oct-2026). El módulo `platform` y el panel central (E56, #1986) están **implementados** en `develop` y apagados por defecto (`app.platform.panel.enabled`, `app.platform.panel-client.enabled`). Seguimiento en #2370.
  - **Registro de institutos:** el administrador de plataforma registra un instituto (nombre único y dirección web) en `POST /platform/institutes`. Se genera una credencial por instituto: en la base queda solo su hash (`platform_institute_credential.token_hash`), la credencial en claro se devuelve una sola vez y la pantalla no deja cerrar el cuadro hasta copiarla. La tabla admite una sola credencial activa por instituto (`revoked_at` nulo) y el latido solo acepta credenciales no revocadas.
  - **Latido:** `POST /platform-sync/heartbeat` (sin sesión de usuario, con tope de pedidos por IP) registra versión de la app, última conexión y módulos informados por el instituto. La instalación lo envía con el cliente de consulta periódica (`PanelHeartbeatClient`, `app.platform.panel-client.*`), cada 300 segundos por defecto. El estado del instituto es «Nunca conectó», «Conectado» u «Sin conexión» (a los 15 minutos sin latido, `app.platform.panel.offline-after-minutes`).
  - **Pedido de cambio de módulo:** `PUT /platform/institutes/{id}/features/{code}` con motivo obligatorio (hasta 500 caracteres) crea un pedido `PENDING` (a lo sumo uno por instituto y módulo). La instalación lo toma en el siguiente latido, lo aplica o lo rechaza, e informa el resultado; el pedido queda `APPLIED`, `REJECTED` o `SUPERSEDED`. El historial se lee en `GET /platform/institutes/{id}/feature-changes`.
  - **Pantalla «Institutos»** del panel (rutas `/platform_admin/institutos` y `/platform_admin/institutos/:instituteId`): listado, alta con credencial, detalle con pestañas de módulos e historial y pedido de cambio con motivo.
  - **MFA TOTP del administrador de plataforma:** implementado en `identity` (migración `platform_admin_mfa`: `person_mfa`, `person_mfa_recovery_code`, `mfa_challenge`). Es TOTP de 6 dígitos con paso de 30 segundos; el secreto se guarda cifrado (`app.mfa.encryption-key`, `MFA_ENCRYPTION_KEY`) y no se acepta dos veces el mismo paso. Con `app.mfa.platform-admin.required` activo (por defecto `false`, `true` en el perfil `prod`; sin clave de cifrado la app no arranca), el login del rol `PLATFORM_ADMIN` devuelve un desafío de 5 minutos en lugar de la sesión, y el segundo factor se enrola en ese mismo ingreso (el servidor entrega el secreto y la URI `otpauth`). Al confirmar el enrolamiento se emiten 10 códigos de recuperación de un solo uso, guardados con hash con clave; se pueden regenerar con un código TOTP válido. Un código de recuperación vale como segundo factor y la respuesta informa cuántos quedan. Límites: 5 intentos fallidos por desafío (después se consume), 10 fallidos por persona (los de TOTP y de recuperación cuentan juntos) bloquean 15 minutos, y los endpoints `/auth/mfa/*` y `/me/mfa/*` tienen tope de pedidos por IP. Quien tiene un rol que lo exige no puede desactivarlo.
  - **Regeneración de la credencial:** `POST /platform/institutes/{instituteId}/credential/regeneration` revoca la credencial activa y emite otra, con motivo obligatorio (PR #2414). La pantalla la expone en la pestaña «Credencial» del detalle del instituto (PR #2447).
  - **Todavía no implementado:** el módulo de chat (el catálogo de módulos de `platform`, `FeatureCode`, incluye CRM pero no chat).
- **Fuentes:** Épica 19 del vault, `Decisiones del apagado de billing (31-oct)` y `Auditoría del apagado de billing y plan de la consola (31-oct)`.

## Decisión

1. **Infraestructura separada por instituto, sin excepciones:** cada instituto tiene su app, su base y su dominio. No hay multi-tenant compartido.
2. **Un solo código para todos:** sin forks por instituto; cada despliegue registra qué versión corre para hacer rollout escalonado.
3. **Módulos como add-ons.** Núcleo (siempre activo): identity, academicstructure, enrollment, attendance, evaluation, graduation, announcement, notification. Add-ons: facturación (`billing`), factura electrónica (`fiscal-invoicing`, requiere billing activo) y analytics. Todo módulo opcional se construye asumiendo que puede estar apagado.
4. **Módulo `platform` y rol `PLATFORM_ADMIN`:** solo `PLATFORM_ADMIN` activa o desactiva módulos (el director no, aunque sí configura dentro de un módulo habilitado). El rol no se asigna desde la app del instituto, no accede a datos de alumnos (D-484) y cada cambio queda auditado con motivo (D-483, D-487). Esas decisiones están en el registro del vault y todavía no figuran en `docs/billing/decision-registry.md`.
5. **Mecanismo:** tabla de habilitaciones por instituto (`platform_feature`, con `feature_change_log`), snapshot en memoria con TTL de 30 s, guardia `@RequiresModule` (la anotación y el enum `BillingMode` viven en `shared.module` para no crear ciclos de módulos; la lectura del modo está en `platform`) que responde 404 como si el endpoint no existiera, `GET /me/modules` para que el front esconda menús y rutas, y puertos con "modo apagado" (sin facturación, sin deuda). Los datos no se borran al apagar un módulo.
6. **Al prender billing después:** se factura solo hacia adelante desde la fecha de activación, sin backfill.
7. **Webhook de Mercado Pago con billing apagado:** responde 200 y persiste el evento; es la única excepción explícita a la garantía de cero escrituras.
8. `ProgramCohort` pasa al lado académico para que el apagado no impida inscribirse a carreras.

## Consecuencias

- Reglas de ArchUnit R-G1/R-G2 congeladas para frenar el crecimiento de código de billing sin guardia.
- La excepción del webhook debe conciliarse con D-485 del registro de decisiones del vault (pendiente).

## Falta confirmar

- ~~Consola central o pantalla dentro de cada instituto~~ Resuelto el 11-dic-2026: el panel es central, uno para todos los institutos, y cada instituto sigue con su instalación y su base (épica E56, Issue #1986). El instituto consulta al panel (sin puertos abiertos en el instituto) y el panel ve solo estado, versión y módulos.
- ~~Política de MFA de `PLATFORM_ADMIN`~~ Resuelto el 18-dic-2026: el administrador de plataforma exige segundo factor (TOTP con códigos de recuperación de un solo uso) antes de producción. Sigue siendo una cuenta única. Implementado (ver Estado).
- Resueltas el 18-dic-2026 (#1986): el panel vive en esta misma app en «modo plataforma»; la instalación consulta cada 5 minutos y figura «Sin conexión» a los 15; el panel no cambia el modo de BILLING (`FEATURE_CHANGE_NOT_SUPPORTED_FROM_PANEL`); el director se da de alta en la instalación del instituto, sin pasar sus datos por el panel.
- Protocolo del latido: `POST /platform-sync/heartbeat` con la credencial del instituto en el encabezado `X-Institute-Credential` (no `Authorization: Bearer`), con tope por IP. Implementado en `InstituteSyncController` y `PanelHeartbeatClient`.
- Número de migración y estado real de las olas 1A/1B al momento de leer este ADR.
