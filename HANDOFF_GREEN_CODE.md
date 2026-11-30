# Green Software en EveryWhere Travel

**Fecha de revisión** · 13 de noviembre de 2026
**Versiones revisadas** · Backend `develop` (`3e3b163`) y frontend `develop` (`a3da0cd`).

## 1. Contexto del proyecto

EveryWhere Travel es un sistema de gestión para una agencia de viajes peruana. Centraliza la administración de clientes, viajeros, cotizaciones, liquidaciones y documentos de cobranza. También incluye un módulo de auditoría y EveryBot, un asistente que responde preguntas sobre la operación.

La solución combina una aplicación web Angular 20, una API REST desarrollada con Spring Boot y una base de datos PostgreSQL. El frontend se puede servir mediante Nginx. Para las consultas de identidad se integra con ApiPerú y, para el asistente, con Gemini.

## 2. Cómo se implementa Green Code

En el proyecto, **Green Code** se materializa en cambios de configuración, código y despliegue que reducen o limitan el trabajo necesario para una operación. Las medidas implementadas actúan sobre el volumen de datos transferidos, las consultas externas y la carga inicial de la aplicación.

| Medida | Implementación y efecto esperado |
| --- | --- |
| **Compresión de respuestas de la API** | Spring Boot configura GZIP para tipos de contenido compatibles, como JSON y HTML, desde **1.024 bytes**, cuando el cliente admite compresión. La medida busca reducir los bytes transferidos, con trabajo adicional de compresión en el servidor. [Configuración HTTP](everywhere-backend/src/main/resources/application.properties#L80) |
| **Consultas DNI y RUC con prioridad local** | La API revisa los registros de PostgreSQL antes de consultar ApiPerú. Si encuentra el registro que necesita, responde con los datos disponibles y evita la petición externa. [Flujo DNI](everywhere-backend/src/main/java/com/everywhere/backend/service/impl/ConsultaPeruServiceImpl.java#L70) · [Flujo RUC](everywhere-backend/src/main/java/com/everywhere/backend/service/impl/ConsultaPeruServiceImpl.java#L239) |
| **Carga diferida en Angular** | Angular divide la aplicación en paquetes que se cargan según la ruta. Por ejemplo, la página de auditoría se importa mediante `loadComponent`, lo que permite cargar su código al acceder a esa vista. [Rutas Angular](../everywhereFrontend/everywhere-frontend/src/app/app.routes.ts#L86) |
| **Caché de archivos estáticos** | La configuración de Nginx establece una vigencia de **seis meses** para extensiones como JavaScript, CSS, imágenes y fuentes. Cuando el despliegue utiliza esta configuración, los navegadores pueden reutilizar los archivos vigentes. Angular incluye hashes en los nombres de los paquetes de producción para distinguir versiones. [Nginx](../everywhereFrontend/everywhere-frontend/nginx.conf#L12) · [Configuración Angular](../everywhereFrontend/everywhere-frontend/angular.json#L45) |
| **Límites en el contexto enviado a Gemini** | EveryBot usa hasta **seis mensajes previos** al construir la solicitud a Gemini y fija un máximo de **900 tokens de salida**. El widget aún envía al backend todo el historial de la sesión. Si Gemini carece de configuración o de una respuesta utilizable, el backend genera una respuesta local. [EveryBot](everywhere-backend/src/main/java/com/everywhere/backend/service/impl/AsistenteServiceImpl.java#L110) · [Límites de Gemini](everywhere-backend/src/main/java/com/everywhere/backend/service/impl/AsistenteServiceImpl.java#L298) · [Widget](../everywhereFrontend/everywhere-frontend/src/app/shared/components/chatbot-widget/chatbot-widget.component.ts#L76) |

## 3. Qué acredita la evidencia disponible

- **Compilación del frontend.** `npm run build` terminó correctamente. Angular informó **1,83 MB** de carga inicial y **473,94 kB** de transferencia estimada. La carga inicial supera el umbral de advertencia de **1 MB**. El paquete diferido de Auditoría pesó **61,38 kB** en el mismo build. Estas cifras provienen de la compilación local y no de una medición de tráfico en producción. [Presupuestos de Angular](../everywhereFrontend/everywhere-frontend/angular.json#L46)
- **Telemetría operativa.** `GET /api/v1/telemetria/finops` expone contadores de consultas locales y externas, respuestas de Gemini y respuestas locales de EveryBot. Los contadores viven en memoria por instancia y el ahorro económico se estima con costos unitarios fijos. Una respuesta local de EveryBot puede ocurrir después de un intento fallido contra Gemini, por lo que el contador de respuestas locales, por sí solo, no permite contabilizar llamadas evitadas. [Endpoint FinOps](everywhere-backend/src/main/java/com/everywhere/backend/api/FinOpsTelemetryController.java#L14) · [Cálculo](everywhere-backend/src/main/java/com/everywhere/backend/service/impl/FinOpsCostServiceImpl.java#L65)
- **Impacto ambiental pendiente de medición.** La revisión acredita las prácticas implementadas y el tamaño del build. La evidencia disponible se limita al código, la configuración y la salida de compilación. Para cuantificar el impacto ambiental quedan pendientes una línea base comparable y mediciones de energía o emisiones. El apagado ordenado tiene un límite de **30 segundos por fase** y pertenece a la gestión de disponibilidad. [Configuración de apagado](everywhere-backend/src/main/resources/application.properties#L75)

## 4. Validación para una próxima entrega

Para cuantificar el impacto, se debe comparar `main` y `develop` con los mismos datos y condiciones. Se pueden medir los bytes transferidos al ingresar por primera vez y en visitas repetidas, el volumen de respuesta de la API con y sin GZIP, y la proporción de consultas DNI/RUC resueltas localmente. Cualquier estimación de emisiones requiere además definir el alcance, registrar o estimar el consumo energético y documentar el factor de emisión utilizado.

## 5. Texto para el informe

> EveryWhere Travel incorpora prácticas de Green Software mediante la compresión de respuestas HTTP, la priorización de consultas de identidad en PostgreSQL, la carga diferida de rutas y la reutilización de archivos estáticos mediante caché. EveryBot limita el historial que envía a Gemini y el tamaño máximo de sus respuestas. Estas medidas buscan reducir la transferencia de datos y las solicitudes a servicios externos. La revisión de `develop` confirma su implementación y registra el tamaño de los paquetes generados por Angular. La reducción de consumo energético y emisiones queda pendiente de medición.

## 6. Estándar y Metas de Programación Sostenible

Para consultar las metas cuantitativas (< 1 MB de carga inicial, ≥ 70 % de consultas locales y compresión GZIP), el registro histórico de mediciones y las reglas de arquitectura y desarrollo sostenible, véase [GREEN_CODING.md](GREEN_CODING.md).
