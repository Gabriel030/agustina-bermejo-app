# E79 fase 1 — Clave de servicio y catálogo de solo lectura

Plan, contrato y convenciones: [plan](e79-web-datos-plan.md). Sin decisiones pendientes (D4 y D5 resueltas).

## Depende de
Nada. Al terminar quedan sin resolver las secciones editables (fase 2), la web (fase 3) y las escrituras (fase 4).

## Flujos y criterios
El administrador de la plataforma (`PLATFORM_ADMIN`) emite una clave con nombre y alcance, la copia una sola vez, la carga en el servidor de la web y ve cuándo se usó por última vez. Para rotar emite la segunda y revoca la primera. Nadie del instituto ve ni toca claves.

- Dada una clave `catalog:read` activa, cuando pide `GET /integrations/web/v1/catalog`, recibe solo ofertas publicadas y ningún dato de personas.
- Sin clave, con clave errónea, vencida o revocada: 401. Con clave sin el alcance: 403.
- Dada una clave de servicio, cuando pide cualquier endpoint fuera de `/integrations/**`, recibe 401.
- Dado un token de usuario, cuando pide `/integrations/**`, recibe 401.
- Dadas dos claves activas del mismo alcance, ambas funcionan; una tercera se rechaza.
- Dado el módulo apagado, el catálogo no responde.
- Dado un usuario del instituto, Director incluido, la gestión de claves responde 403.
- Dado un pedido a `/api/integrations/*` por el proxy público, responde 404.
- Dado un curso con lugares por debajo del umbral, el documento trae `FEW_PLACES` y el número; si no, solo el estado.
- Dado facturación `OFF` y «mostrar precios» encendido, el documento trae precios; apagado, `price` es `null`. `GET /courses` se comporta igual que antes.
- Dado un documento sin cambios, `If-None-Match` devuelve 304.
- El secreto no aparece en logs, auditoría ni en ninguna respuesta posterior a la emisión.

## Patrones
Cadena de filtros propia (Chain of Responsibility de Spring Security) como la de `config/ActuatorSecurityConfig`. Proyección de lectura para el documento. El resto, código directo.

## Datos y contrato
```
ServiceApiKey(id, keyId único, secretHash, name, scope CATALOG_READ|INTAKE_WRITE,
              createdAt, createdById, expiresAt, revokedAt?, lastUsedAt?)
WebsiteSettings(siteName, platformUrl, showPrices, fewPlacesThreshold, contactEmail?, contactPhone?, whatsappUrl?, address?)

POST   /platform/website/service-keys   → 201 {keyId, secret}   (el secreto, una sola vez)
GET    /platform/website/service-keys   → sin secreto
DELETE /platform/website/service-keys/{keyId} → 204
GET|PUT /website/settings
GET    /integrations/web/v1/catalog     → contrato §6 del plan, sin `sections`
```
Las claves van bajo `/platform/**` (solo `PLATFORM_ADMIN`); el permiso nuevo `website.edit` cubre los datos del sitio. `lastUsedAt` se actualiza como máximo una vez por minuto.

## Servicios
`ServiceApiKeyIssuer`, `ServiceApiKeyRevoker`, `ServiceApiKeyAuthenticator`, `PublicCatalogAssembler`. `academicstructure.api.PublicOfferingFinder` entrega las ofertas publicadas con precio de lista (`Money`), imagen y plan.

El filtro de la clave no se registra como filtro global del servidor: vive solo en la cadena de `/integrations/**`. Se usa `X-Api-Key` y no `Authorization` para no cruzarse con el filtro de sesión.

## Repositorios y excepciones
`ServiceApiKeyRepository`, `WebsiteSettingsRepository`. `ActiveServiceKeyLimitExceededException`, `ServiceApiKeyNotFoundException`.

## Migración (sin número)
`service_api_key`, `website_settings`, permiso y `FeatureCode.WEBSITE`.

## Observabilidad
Auditoría de emisión y revocación. Log por pedido con `keyId`, estado e IP real. Aviso 30 días antes del vencimiento.

## Tests
`instituteUserCannotManageServiceKeys`, `fewPlacesExposesRemainingCount`, `serviceKeyReadsPublishedCatalog`, `revokedOrExpiredKeyIsRejected`, `keyWithoutScopeIsForbidden`, `serviceKeyCannotReachUserEndpoints`, `userTokenCannotReachIntegrationEndpoints`, `thirdActiveKeyIsRejected`, `disabledModuleHidesCatalog`, `catalogOmitsPricesWhenShowPricesIsOff`, `catalogIncludesPricesWhenBillingIsOff`, `unpublishedOfferingIsNotListed`, `secretIsNeverLogged`. Además: `ModularityTest`, `ArchitectureTest`, matriz de autorización y contrato.

## Componentes
Pantalla de claves para el administrador de la plataforma (tabla, alta con copia única, revocar con confirmación; comprobar antes dónde vive su panel) y datos del sitio para el instituto, con los componentes de `docs/context/components.md`. Boceto aprobado antes de codificar.

## Verificación
En DEV: emitir, pedir con `curl`, comprobar 401/403/304, rotar y revocar.
