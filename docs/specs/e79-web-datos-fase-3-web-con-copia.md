# E79 fase 3 — La web consume el catálogo y guarda copia

Plan y convenciones: [plan](e79-web-datos-plan.md). Sin decisiones pendientes (D2 y D3 resueltas). El código de la web vive fuera de este repositorio; esta fase fija su contrato de comportamiento y cómo se despliega junto a la plataforma.

## Depende de
Fase 1. Con la fase 2 muestra además las secciones. Deja para la fase 4 los formularios.

## Flujos y criterios
- El navegador nunca recibe la clave ni llama a la plataforma para leer el catálogo (verificable inspeccionando la red y el código entregado).
- Dado un cambio publicado, la web lo muestra en 10 minutos como máximo.
- Dado el backend apagado, la web muestra el catálogo y las imágenes completas con su última copia.
- Dada una copia de más de 72 horas, oculta precios y disponibilidad e invita a consultar.
- Dado un reinicio de la web con el backend caído, la copia sigue disponible.
- Dado un `schemaVersion` desconocido o un documento inválido, conserva la copia anterior.
- Dada una oferta que deja de publicarse, su página responde 404 tras la siguiente actualización.
- Cada ficha tiene título, descripción, imagen para compartir y contenido sin ejecutar JavaScript.
- La dirección de prueba tiene contraseña y no se indexa.

## Despliegue
Contenedor propio en la PC del instituto, en la red interna de Docker, con límite de memoria y CPU, volumen persistente para la copia y sin acceso a la base ni a los archivos de la plataforma. El proxy publica el nombre de la web y responde 404 a `/api/integrations/*`. Si cae la PC o su conexión no hay sitio (aceptado).

## Patrones
Caché con respaldo ante error (stale-if-error) y reemplazo atómico de la copia.

## Contrato consumido
`GET /integrations/web/v1/catalog` cada 5 a 10 minutos con `If-None-Match`; ante 401 o 429 no reintenta en bucle. Las imágenes se descargan una vez por nombre y se sirven desde la web.

## Observabilidad
La web registra cada actualización (resultado, antigüedad de la copia) y avisa si pasa más de 1 hora sin éxito. Monitor externo de la web y de la plataforma por separado, que corra fuera de la PC para detectar también su caída.

## Tests
`servesLastCopyWhenBackendIsDown`, `keepsPreviousCopyOnInvalidDocument`, `hidesPricesWhenCopyIsStale`, `secretIsAbsentFromClientBundle`.

## Verificación
Publicar en la dirección de prueba, apagar el backend de DEV y navegar en 390 y 1280; rotar la clave sin corte.
