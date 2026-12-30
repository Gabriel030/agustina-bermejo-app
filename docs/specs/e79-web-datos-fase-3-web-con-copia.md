# E79 fase 3 — La web consume el catálogo y guarda copia

Plan y convenciones: [plan](e79-web-datos-plan.md). Bloquean: D2 y D3. El código de la web vive fuera de este repositorio; esta fase fija su contrato de comportamiento.

## Depende de
Fase 1. Con la fase 2 muestra además las secciones. Deja para la fase 4 los formularios.

## Flujos y criterios
- El navegador nunca recibe la clave ni llama a la plataforma para leer el catálogo (verificable inspeccionando la red y el código entregado).
- Dado un cambio publicado, la web lo muestra en 10 minutos como máximo.
- Dada la plataforma apagada, la web muestra el catálogo y las imágenes completas con su última copia.
- Dada una copia de más de 72 horas (D3), oculta precios y disponibilidad e invita a consultar.
- Dado un reinicio de la web con la plataforma caída, la copia sigue disponible.
- Dado un `schemaVersion` desconocido o un documento inválido, conserva la copia anterior.
- Dada una oferta que deja de publicarse, su página responde 404 tras la siguiente actualización.
- Cada ficha tiene título, descripción, imagen para compartir y contenido sin ejecutar JavaScript.
- La dirección de prueba tiene contraseña y no se indexa.

## Patrones
Caché con respaldo ante error (stale-if-error) y reemplazo atómico de la copia.

## Contrato consumido
`GET /integrations/web/v1/catalog` cada 5 a 10 minutos con `If-None-Match`; ante 401 o 429 no reintenta en bucle. Las imágenes se descargan una vez por nombre y se sirven desde la web.

## Observabilidad
La web registra cada actualización (resultado, antigüedad de la copia) y avisa si pasa más de 1 hora sin éxito. Monitor externo de la web y de la plataforma por separado.

## Tests
`servesLastCopyWhenPlatformIsDown`, `keepsPreviousCopyOnInvalidDocument`, `hidesPricesWhenCopyIsStale`, `secretIsAbsentFromClientBundle`.

## Verificación
Publicar en la dirección de prueba, apagar el backend de DEV y navegar en 390 y 1280; rotar la clave sin corte.
