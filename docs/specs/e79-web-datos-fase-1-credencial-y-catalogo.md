# E79 fase 1 — Clave de servicio y catálogo de solo lectura

Plan, contrato y convenciones: [plan](e79-web-datos-plan.md). Bloquean: D1 y D5.

## Depende de
Nada. Al terminar quedan sin resolver las secciones editables (fase 2), la web (fase 3) y las escrituras (fase 4).

## Flujos y criterios
Quien tiene el permiso emite una clave con nombre y alcance, la copia una sola vez, la carga en el servidor de la web y ve cuándo se usó por última vez. Para rotar emite la segunda y revoca la primera.

- Dada una clave `catalog:read` activa, cuando pide `GET /integrations/web/v1/catalog`, recibe solo ofertas publicadas y ningún dato de personas.
- Sin clave, con clave errónea, vencida o revocada: 401. Con clave sin el alcance: 403.
- Dada una clave de servicio, cuando pide cualquier endpoint fuera de `/integrations/**`, recibe 401.
- Dado un token de usuario, cuando pide `/integrations/**`, recibe 401.
- Dadas dos claves activas del mismo alcance, ambas funcionan; una tercera se rechaza.
- Dado el módulo apagado, el catálogo no responde.
- Dado facturación `OFF` y «mostrar precios» encendido, el documento trae precios; apagado, `price` es `null`. `GET /courses` se comporta igual que antes.
- Dado un documento sin cambios, `If-None-Match` devuelve 304.
- El secreto no aparece en logs, auditoría ni en ninguna respuesta posterior a la emisión.

## Patrones
Cadena de filtros propia (Chain of Responsibility de Spring Security) como la de `config/ActuatorSecurityConfig`. Proyección de lectura para el documento. El resto, código directo.

## Datos y contrato
```
ServiceApiKey(id, keyId único, secretHash, name, scope CATALOG_READ|INTAKE_WRITE,
              createdAt, createdById, expiresAt, revokedAt?, lastUsedAt?)
WebsiteSettings(siteName, platformUrl, showPrices, contactEmail?, contactPhone?, address?)

POST   /website/service-keys            → 201 {keyId, secret}   (el secreto, una sola vez)
GET    /website/service-keys            → sin secreto
DELETE /website/service-keys/{keyId}    → 204
GET|PUT /website/settings
GET    /integrations/web/v1/catalog     → contrato §6 del plan, sin `sections`
```
Permisos nuevos `website.manage_service_keys` y `website.edit`. `lastUsedAt` se actualiza como máximo una vez por minuto.

## Servicios
`ServiceApiKeyIssuer`, `ServiceApiKeyRevoker`, `ServiceApiKeyAuthenticator`, `PublicCatalogAssembler`. `academicstructure.api.PublicOfferingFinder` entrega las ofertas publicadas con precio de lista (`Money`), imagen y plan.

El filtro de la clave no se registra como filtro global del servidor: vive solo en la cadena de `/integrations/**`. Se usa `X-Api-Key` y no `Authorization` para no cruzarse con el filtro de sesión.

## Repositorios y excepciones
`ServiceApiKeyRepository`, `WebsiteSettingsRepository`. `ActiveServiceKeyLimitExceededException`, `ServiceApiKeyNotFoundException`.

## Migración (sin número)
`service_api_key`, `website_settings`, permisos y `FeatureCode.WEBSITE`.

## Observabilidad
Auditoría de emisión y revocación. Log por pedido con `keyId`, estado e IP real. Aviso 30 días antes del vencimiento.

## Tests
`serviceKeyReadsPublishedCatalog`, `revokedOrExpiredKeyIsRejected`, `keyWithoutScopeIsForbidden`, `serviceKeyCannotReachUserEndpoints`, `userTokenCannotReachIntegrationEndpoints`, `thirdActiveKeyIsRejected`, `disabledModuleHidesCatalog`, `catalogOmitsPricesWhenShowPricesIsOff`, `catalogIncludesPricesWhenBillingIsOff`, `unpublishedOfferingIsNotListed`, `secretIsNeverLogged`. Además: `ModularityTest`, `ArchitectureTest`, matriz de autorización y contrato.

## Componentes
Pantalla de claves (tabla, alta con copia única, revocar con confirmación) y datos del sitio, con los componentes de `docs/context/components.md`. Boceto aprobado antes de codificar.

## Verificación
En DEV: emitir, pedir con `curl`, comprobar 401/403/304, rotar y revocar.
