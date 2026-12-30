# E79 — Datos de la plataforma para la web propia: plan de implementación

Estado: **borrador** (30-dic-2026). Decididas D1 a D9 (§10); falta D10. Épica: #3149. Relacionada: E78 (#3119), #3117, #1570, #2696. Verificado contra `origin/develop` `b843f55a7`. Nada de esta spec está implementado.

Referencia de lo que la web muestra: [maqueta del sitio](https://claude.ai/artifact/AUeGKaCW4G7HvSZcA6xJie) (en iteración; si cambia, revisar §5).

## Método

Cada fase es un documento autocontenido. Quien implementa lee su fase y las «Convenciones compartidas» (§9). Las preguntas de §10 tienen que estar respondidas antes de la fase que bloquean.

## 1. Qué resuelve y para quién

El instituto tiene una web propia, separada de la app, con el catálogo de carreras y cursos. La plataforma sigue siendo la fuente de la verdad. Hay que definir qué datos le entrega, por qué medio y cómo se asegura que **solo esa web** los consulte.

- Visitante: ve oferta, fechas, precios y plan de estudio; consulta, pide aviso y (en E78) se preinscribe.
- Personal del instituto: carga el contenido una sola vez, en la plataforma.
- Dueño: enciende la integración, emite y revoca la credencial.

## 2. Recomendación

**Híbrido «la web lee y guarda copia».** La web es una aplicación con despliegue propio que corre en la PC del instituto, en su propio contenedor (decidido, D2). Su servidor (nunca el navegador) baja el catálogo por la red interna con una clave de servicio de solo lectura, guarda la última copia buena y la sirve aunque el backend no responda. Las consultas pasan también por el servidor de la web, con otro alcance de la clave. Los endpoints `/integrations/**` **no se publican a internet**.

| Criterio | A. Estático generado por la plataforma (E78) | B. API con credencial, sin copia | C. Híbrido (recomendado) |
|---|---|---|---|
| Superficie anónima de lectura | Solo archivos | Ninguna en la API | Ninguna en la API |
| Cae la PC o su conexión | Cae el sitio (riesgo aceptado en E78 P9) | Web sin catálogo | Sigue con la última copia |
| Frescura | Hasta 1 hora | Inmediata | Minutos; vieja durante una caída |
| Carga sobre la PC del instituto | Todo el tráfico de la web | Cada visita | Un pedido cada pocos minutos |
| Web con código y diseño propios (pedido E79) | No: la genera la plataforma | Sí | Sí |
| Costo | Casi nulo | Un proceso más | Un proceso más y el almacenamiento de la copia |

El dueño decidió (30-dic) que la web tiene código y despliegue propios, así que A queda descartada, y que corre en la PC del instituto: si la PC o su conexión caen, no hay sitio (mismo riesgo que E78 P9). La copia cubre la caída o el despliegue del backend, no la de la máquina. Por eso la fila «Cae la PC» de la columna C solo vale para un alojamiento externo, que no se eligió.

## 3. Credencial: comparación y modelo

Una credencial enviada al navegador no es secreta, y CORS no es control de acceso. Por eso la consulta sale del servidor de la web.

| Mecanismo | Costo en este stack | Observaciones | Veredicto |
|---|---|---|---|
| Clave de API de servicio | Bajo: hay precedentes de secreto con hash y revocación (`platform/entity/PlatformInstituteCredential`, `academicrecord/entity/CalendarFeedToken`) y limitador por clave (`shared/ratelimit/KeyedRateLimiter`) | Secreto de larga vida; el daño queda acotado por el alcance y se corta revocando | **Recomendada** |
| OAuth2 client credentials | Alto: emisor y claves de firma nuevos | El secreto del cliente sigue siendo de larga vida; con un solo consumidor no aporta | Descartada |
| Firma HMAC por pedido | Medio-alto | Protege contra repetición; TLS ya cubre lo demás en lecturas. Fallos difíciles de diagnosticar | No ahora |
| mTLS | Alto: autoridad certificante y terminación en el puente | Un certificado vencido apaga la web | Descartada |
| Restricción por red | Bajo si la web es un servidor propio con red privada | No sirve con alojamientos de IP variable | Refuerzo opcional (D2) |

Modelo recomendado:

- **Formato** `abw_<keyId>_<secreto aleatorio de 32 bytes>`, enviado en el encabezado `X-Api-Key`. En base se guarda `keyId` y el hash SHA-256; se compara en tiempo constante.
- **Alcances** `catalog:read` y `intake:write`, en claves separadas. No hay persona, usuario ni rol.
- **Cadena de seguridad propia** para `/integrations/**`, sin sesión, sin CORS y con `denyAll` por defecto. La cadena principal está pensada para personas; una clave de servicio no entra en ella.
- **Emisión**: se muestra una sola vez. **Rotación**: hasta dos claves activas por alcance (emitir, cargar en la web, confirmar el último uso, revocar la vieja), con vencimiento anual. **Revocación**: efecto inmediato, sin caché. Apagar el módulo corta todo.
- **Auditoría**: emisión y revocación en `audit_log`; cada pedido en el log con `keyId`, ruta, estado e IP, nunca la clave.
- **Límite de pedidos** propio por `keyId` y por fallos por IP.
- **Secreto en la web**: variable de entorno del servidor. Nunca en variables públicas de compilación ni en el repositorio, que es público.

## 4. Dónde corre la web

Decidido (D2): **en la PC del instituto**, como contenedor propio junto a la plataforma.

- El visitante llega por el puente de DonWeb, como a la app; no hay que abrir nada en el router.
- La web habla con el backend por la red interna de Docker. El proxy público responde 404 a `/api/integrations/*`, así que la clave no sirve desde internet. La clave sigue siendo obligatoria.
- El navegador nunca recibe la clave ni llama al backend para leer el catálogo.
- Comparte máquina con la base real: el contenedor lleva límite de memoria y CPU, sin acceso a la base ni a los volúmenes de la plataforma.
- Descartados: alojamiento gestionado y VPS, que habrían sobrevivido a la caída de la PC.

## 5. Inventario de datos

«Existe» significa que hay campo y código; no se consultó ninguna base, así que puede faltar cargar el dato. Hoy no hay ningún endpoint anónimo ni de servicio con el catálogo: `GET /programs` y `/courses` exigen sesión. Lo público útil es la imagen (`/public/offering-images/*`).

| Dato de la maqueta | Estado | Dónde / qué falta |
|---|---|---|
| Nombre, carrera o curso | Existe | `Program`, `Course` |
| Publicado | Existe | `visibleInCatalog`, `catalogPublishedAt` |
| Imagen | Existe, falta cargar | `imagePath` → `imageUrl`; una por oferta, sin texto alternativo |
| Área (Salud, Gestión, Tecnología) | Existe con otra lista | `catalogArea` no tiene «Gestión»; se agrega en la fase 2 (D7) |
| Modalidad | Existe | `teachingMode` |
| Duración y horas totales | Existe | `totalYears`/`totalMonths`, `durationMonths`, `totalHoursRequired`, `durationHours` |
| Título que otorga, requisitos | Existe, falta cargar | `awardedTitle`, `admissionRequirements` |
| Resolución | Existe, no sale en el catálogo | `AcademicResolution` |
| «De qué se trata» | Parcial | `graduationProfile`, `audienceAndOutcomes`; falta un texto propio de la web |
| Precio de cuota | Existe | Lista de precios vigente (`OfferingListPriceReader`) |
| Matrícula o inscripción | Solo carreras | Cursos sin importe de inscripción en la respuesta |
| Precio promocional con vencimiento, aclaración de cuotas | No existe | |
| Fechas de inicio y fin | Parcial | `Course.term`, `ProgramCohort`; no hay fecha «solo mes» |
| Horarios y turnos | Parcial | `Course.schedule` y comisiones; carreras sin turno propio |
| Cupo y «últimos lugares» | Parcial | `Course.capacity`/`full`; carreras sin cupo |
| Clases en vivo por semana, horas semanales del curso | No existe | |
| Plan de estudios y correlativas | Existe, falta cargar | `ProgramSubject`, `ProgramSubjectPrerequisite` |
| Temario de cursos | Parcial | por materia (`Syllabus`), sin lista simple por curso |
| Certificado (texto, tipo, muestra) | No existe | |
| Salida laboral, preguntas frecuentes, comentarios, empresas | No existe | |
| «Así se cursa», frase corta, lugares de práctica | No existe | |
| Orden y visibilidad de secciones | No existe | La maqueta lo guarda en memoria |
| Orden y destacados del catálogo, dirección legible | No existe | Solo id numérico |
| Dirección, teléfonos, correo | Existe, no expuesto | `Institution`; `GET /institutions` solo devuelve id y nombre |
| WhatsApp, horarios de atención, redes, historia, autoridades, galería, novedades | No existe | WhatsApp en la fase 1; el resto en la fase 5 (D6) |

**Escrituras.** La maqueta tiene consulta y preinscripción y no envía nada; no tiene «Avisame» (aprobado en E78). `POST /prospects` no sirve para esto: no guarda oferta de interés, mensaje ni consentimiento.

**Precios con facturación apagada.** `CatalogPriceVisibilityAdvice` quita los precios de toda respuesta `CatalogPriced` cuando la facturación está en `OFF` y quien pide no tiene `catalog.view_prices_when_billing_off`. La respuesta de la web usa **tipos propios** con un interruptor «mostrar precios en la web», en línea con lo decidido en E78 (P1); no reutiliza las respuestas de la app ni cambia su comportamiento.

## 6. Contrato propuesto

Base: `/integrations/web/v1`. Solo lo publicable; ningún dato de personas.

| Método y ruta | Alcance | Para qué | Fase |
|---|---|---|---|
| `GET /catalog` | `catalog:read` | Documento completo: sitio, ofertas, plan, secciones. Con `ETag`; `If-None-Match` → 304 | 1 y 2 |
| `GET /content` | `catalog:read` | Páginas publicadas, menú, novedades y redirecciones, con `ETag` | 5 |
| `GET /previews/{token}` | `catalog:read` | Borrador de una página para vista previa | 5 |
| `POST /inquiries` | `intake:write` | Consulta | 4 |
| `POST /notify-requests` | `intake:write` | «Avisame» | 4 |
| `POST /checkout/orders` | `intake:write` | Preinscripción (reemplaza el `POST` anónimo de E78 fase 3) | E78 3 |

Las imágenes siguen en `/public/offering-images/*`; la web las copia a su propio almacenamiento.

```json
{
  "schemaVersion": 1,
  "generatedAt": "2027-02-01T12:00:00Z",
  "site": {"name": "…", "platformUrl": "…", "contact": {"email": "…", "phone": "…", "whatsappUrl": "…", "address": "…"}},
  "offerings": [{
    "type": "COURSE", "id": 12, "slug": "…", "name": "…", "area": "HEALTH",
    "teachingMode": "IN_PERSON", "summary": "…", "imageUrl": "/public/offering-images/….jpg",
    "awardedTitle": "…", "requirements": "…",
    "duration": {"months": 8, "totalHours": 96},
    "price": {"installment": {"amount": "…", "currency": "ARS"}, "enrollmentFee": null},
    "availability": {"status": "FEW_PLACES", "remainingPlaces": 3},
    "startDates": [{"date": "2027-04-03", "month": null, "schedule": "…", "endDate": "2027-11-27"}],
    "studyPlan": [{"year": 1, "term": 1, "subject": "…", "hours": 64, "requires": ["…"]}],
    "sections": [{"key": "FAQ", "position": 8, "visible": true, "items": [{"title": "…", "body": "…"}]}]
  }]
}
```

`price` es `null` si «mostrar precios» está apagado. `availability.status` es `OPEN`, `FEW_PLACES`, `FULL` o `CLOSED`; `availability.remainingPlaces` viaja solo en `FEW_PLACES`, según un umbral que configura el instituto (D4). Agregar campos es compatible; quitar o cambiar uno exige `v2`.

**Caché.** La web pide cada 5 a 10 minutos con `If-None-Match`, guarda la última respuesta buena de forma persistente y la sirve si el pedido falla. Pasadas 72 horas sin copia nueva oculta precios y disponibilidad (D3). Un aviso firmado y sin datos de la plataforma a la web («cambió algo») queda como mejora posterior.

## 7. Fases

| Fase | Entrega observable | Documento | Depende de | Bloquean |
|---|---|---|---|---|
| 1 | La web baja el catálogo real con su clave; se emite, rota y revoca | [fase 1](e79-web-datos-fase-1-credencial-y-catalogo.md) | — | — |
| 2 | El personal carga en la plataforma la ficha web y la web la recibe | [fase 2](e79-web-datos-fase-2-contenido-de-ficha.md) | 1 | — |
| 3 | La web publicada en dirección de prueba sigue en pie con el backend apagado | [fase 3](e79-web-datos-fase-3-web-con-copia.md) | 1 | — |
| 4 | Consultas y «Avisame» de la web llegan a Interesados | [fase 4](e79-web-datos-fase-4-consultas.md) | 1, 3 | — |
| 5 | El instituto edita páginas, menú y novedades, y la web los muestra | [fase 5](e79-web-datos-fase-5-paginas-y-menu.md) | 2, 3 | D10 |

Preinscripción y pago siguen siendo las fases 3 y 4 de E78.

## 8. Qué cambia en E78

| E78 | Cambio |
|---|---|
| 1A imagen | Ya está en el código. Sin cambios |
| 1B sitio estático | **Se reemplaza** por E79 fases 1 a 3. Se descartan el publicador, el generador de HTML, el volumen de Caddy y el `sitemap` en la plataforma. Se conservan la ficha pública por oferta, los datos del sitio, los permisos y el módulo |
| 2 editor | **Se traslada** a E79: fichas (fase 2) y páginas, menú y novedades (fase 5). La plataforma no genera HTML |
| 3 preinscripción | Se mantiene el modelo; el formulario vive en la web y la orden entra con `intake:write` |
| 4 checkout, 6 checkout en la app | Sin cambios de fondo |
| 5 migración y corte | El dominio apunta al puente, que reenvía al contenedor de la web; redirecciones y SEO pasan a la web |
| P9 (sin respaldo del sitio) | Se mantiene: la web corre en la PC. La copia de seguridad de los **datos** fuera del servidor sigue haciendo falta |

El plan y la fase 1 de E78 llevan una nota que remite a este documento.

La confirmación de correo, el estado de la inscripción, la documentación y el pago son páginas de la plataforma que el comprador abre directo: «solo la web» vale para leer el catálogo y para crear consultas y órdenes.

## 9. Convenciones compartidas

- Identificadores y tests en inglés, sin comentarios; textos de usuario en castellano.
- Módulo nuevo `website` en la capa de composición (`docs/context/modules.md`), como en E78. Usa solo las `api` de `academicstructure`, `identity` y `enrollment`.
- `Money` con moneda explícita; nunca `BigDecimal` suelto.
- Controller → caso de uso → especialista → herramienta; `@Transactional` en el especialista.
- Migraciones sin número reservado: `scripts/next-migration.sh` al implementar.
- Permisos por roles dinámicos; `FeatureCode.WEBSITE` apagado por defecto y `@RequiresModule` en todo lo nuevo.
- El repositorio es público y el código sirve a varios institutos: nombre, textos, contacto y claves son datos, nunca constantes.
- Contrato OpenAPI solo aditivo.

## 10. Decisiones del dueño

| # | Pregunta | Opciones | Recomendación |
|---|---|---|---|
| D1 | ¿La web tiene código y despliegue propios? | a) Sí: híbrido (C). b) No: seguir con el estático de E78 | **Decidido (30-dic): a** |
| D2 | ¿Dónde se aloja? | a) Alojamiento gestionado. b) VPS propio. c) PC del instituto | **Decidido (30-dic): c** |
| D3 | Si la plataforma no responde, ¿cuánto se muestran precios y disponibilidad viejos? | a) 72 horas. b) 24 horas. c) Siempre | **Decidido (30-dic): a** |
| D4 | ¿Se publica el número de lugares? | a) Solo estado. b) Número exacto. c) Número cuando quedan pocos | **Decidido (30-dic): c**, con umbral configurable |
| D5 | ¿Quién emite y revoca las claves? | a) Administrador de la plataforma. b) Director con un permiso dedicado | **Decidido (30-dic): a** |
| D6 | ¿Qué edita el instituto en la plataforma? | a) Fichas y datos de contacto. b) Todo, incluidas páginas y menú | **Decidido (30-dic): b** |
| D7 | Áreas de la web | a) Usar la lista actual de la plataforma. b) Agregar «Gestión» | **Decidido (30-dic): b** |
| D8 | Con la plataforma caída, ¿qué pasa con una consulta? | a) La web la guarda cifrada hasta 7 días y la reenvía. b) Muestra error y ofrece WhatsApp | **Decidido (30-dic): b** |
| D9 | ¿Comentarios de alumnos con nombre? | a) Sí, con consentimiento registrado. b) Sin nombre. c) No publicar | **Decidido (30-dic): a** |
| D10 | ¿Cuán libre es el editor de páginas? (P5 de E78) | a) Bloques predefinidos. b) Constructor libre de arrastrar y soltar. c) Solo texto e imagen | **a**: b cuesta varias veces más y permite romper el diseño |

Siguen abiertas las de E78 que afectan a la preinscripción (P8 menores, P15 cupo, P17 bandeja). El tratamiento de datos personales requiere revisión legal (Ley 25.326).

## 11. Fuera de alcance

Desarrollo del diseño de la web, analítica y embebidos de terceros, escritura de cualquier dato académico desde la web, acceso de la web a datos de alumnos, API para terceros distintos de la web propia y cambios en el checkout de E78.
