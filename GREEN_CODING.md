# Estándar y Metas de Software Verde (Green Coding) - EveryWhere Travel

**Fecha de emisión**: 13 de noviembre de 2026
**Proyecto**: EveryWhere Travel
**Repositorios asociados**: `everywhereFrontend` y `everywhereBackend`
**Referencia de auditoría**: Alineado con el [Plan de Software Verde](PLAN_SOFTWARE_VERDE.md) y [HANDOFF_GREEN_CODE.md](HANDOFF_GREEN_CODE.md)

---

## 1. Metas de Sostenibilidad y Eficiencia de Software

Para mitigar el consumo innecesario de cómputo, red y energía en servidores y dispositivos cliente, EveryWhere Travel establece tres metas cuantitativas y verificables:

| Meta | Indicador | Método de Verificación | Línea Base (13/11/2026) | Estado Actual (UI-1) |
| :--- | :--- | :--- | :--- | :--- |
| **1. Carga Inicial de Frontend < 1.00 MB** | Tamaño bruto inicial (*Raw size*) y transferencia estimada de red en la compilación de producción de Angular. | Compilación con metafile de esbuild: `npm run build -- --stats-json` y validación de presupuestos (*budgets*) en `angular.json`. | **1.83 MB** raw<br>473.94 kB transfer<br>*(Advertencia presupuestal)* | **685.39 kB** raw (-62.5 %)<br>**163.06 kB** transfer (-65.6 %)<br>✅ **Cumplido (< 1 MB)** |
| **2. Eficiencia de Identidad: ≥ 70 % Local** | Proporción de consultas DNI y RUC atendidas directamente desde la base de datos PostgreSQL local respecto al total de consultas. | Telemetría operativa en endpoint FinOps: `GET /api/v1/telemetria/finops`.<br>Fórmula: `(localHits) / (localHits + externalHits) * 100`. | En instrumentación en memoria por instancia. | 🔄 **En monitoreo operativo** |
| **3. Compresión HTTP GZIP activa (≥ 1.024 B)** | Respuestas API JSON comprimidas con algoritmo GZIP cuando el cliente incluye `Accept-Encoding: gzip`. | Inspección de cabeceras de respuesta HTTP: `Content-Encoding: gzip` en peticiones con payload superior a 1 KB. | Configuración activa en `application.properties` (`server.compression.enabled=true`). | ✅ **Activo en producción y pruebas** |

---

## 2. Registro Histórico de Mediciones de Paquetes (Frontend)

Este registro distingue la línea base inicial, el resultado tras la optimización diferida de ECharts y el espacio para entregas futuras:

| Hito / Entrega | Fecha | Commit | Node / Herramienta | Carga Inicial Bruta | Transferencia Estimada | ECharts / zrender en Inicial | Presupuesto Angular |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Línea Base (DIAG-1)** | 13/11/2026 | `a3da0cd` | Node v24.19.0<br>Angular 20.2 | 1,827.31 kB (~1.83 MB) | 473.94 kB | 1,122.55 kB (62.91 % del total inicial) | ⚠️ Excedido (+827.31 kB sobre 1 MB) |
| **Optimización UI-1** | 13/11/2026 | `develop` | Node v24.19.0<br>Angular 20.2 | **685.39 kB** (~0.67 MB) | **163.06 kB** | **0 kB (0.00 %)**<br>*(Trasladado a chunk diferido de 1.14 MB)* | ✅ Conforme (Sin advertencias) |
| **Optimización COD-1** | 13/11/2026 | `develop` | Spring Boot 3.5<br>Angular 20.2 | **685.40 kB** (~0.67 MB) | **163.09 kB** | Historial EveryBot acotado a 6 msgs · Logs Spring Security en WARN | ✅ Conforme |
| **Entrega TEST-2** | *Pendiente* | *Por definir* | Lighthouse / DevTools | — | — | — | — |

---

## 3. Reglas de Programación Sostenible (Green Coding Rules)

Todo desarrollador o agente que contribuya al código de EveryWhere Travel debe cumplir estrictamente con los siguientes lineamientos:

### 3.1. Arquitectura Frontend (Angular)
1. **Carga Diferida Obligatoria de Componentes y Bibliotecas Pesadas**:
   - Todas las rutas deben resolverse mediante `loadComponent` o `loadChildren`.
   - Las librerías de gran tamaño (como `echarts` y sus extensiones vectoriales) no deben importarse estáticamente a nivel de aplicación (`app.config.ts`). Deben inyectarse mediante promesas de carga dinámica:
     ```typescript
     provideEchartsCore({ echarts: () => import('echarts') })
     ```
   - Las referencias a tipos e interfaces deben emplear `import type` para asegurar que el compilador TypeScript elimine por completo el rastro en tiempo de ejecución.
2. **Presupuestos de Compilación Estrictos**:
   - Monitorear `angular.json` en cada compilación. La advertencia se mantiene en **1 MB** y el error en **2 MB**.
   - Tras validar la estabilidad de la carga diferida, se endurecerá el límite de error a **1.2 MB**.
3. **Caché Eficiente de Archivos Estáticos**:
   - Nginx debe mantener directivas de expiración prolongadas (mínimo 6 meses) para hashes inmutables de JavaScript, CSS y tipografías.

### 3.2. Arquitectura Backend (Spring Boot & PostgreSQL)
1. **Paginación Forzosa en Listados Dinámicos**:
   - Prohibido el uso de consultas no acotadas (`findAll()`) en entidades transaccionales (cotizaciones, liquidaciones, clientes, auditoría).
   - Utilizar siempre `Pageable` de Spring Data JPA con tamaños de página predeterminados moderados (10 a 25 registros).
2. **Priorización de Caché y Almacenamiento Local**:
   - Antes de realizar cualquier petición hacia APIs externas de facturación o identidad (ApiPerú), el sistema debe consultar las entidades locales de base de datos (`persona_natural`, `persona_juridica`, `detalle_documento`).
3. **Nivel de Logs Acotado en Producción**:
   - En entornos productivos, el nivel general de bitácoras debe configurarse en `INFO` o `WARN`, reservando niveles verbose (`DEBUG` o `TRACE`) exclusivamente para diagnósticos temporales controlados, evitando escritura innecesaria en disco y sobrecarga de I/O.
4. **Optimización de Contexto en Inferencia de Inteligencia Artificial (EveryBot)**:
   - Limitar la ventana de historial transmitida a modelos LLM externos (máximo 6 mensajes anteriores).
   - Acotar tokens de salida (`maxOutputTokens: 900`) para minimizar el tiempo de cómputo en inferencia y la latencia de red.

---

## 4. Ciclo de Vida y Gobernanza de Datos

1. **Gestión de Respaldos y Depuración**:
   - El script de recuperación y continuidad [drp-recovery.sh](scripts/drp-recovery.sh) automatiza respaldos locales con una política de retención y rotación de **30 días**, eliminando respaldos obsoletos para evitar consumo residual de almacenamiento.
2. **Protección Criptográfica sin Redundancia**:
   - El cifrado en reposo para datos sensibles (AES-256 para documentos de identidad) se implementa mediante conversores JPA deterministas (`DniEncryptionConverter`), permitiendo búsquedas indexadas y evitando duplicación masiva de tablas sin cifrar.
3. **Auditoría en Tabla Única (*Single Master Table*)**:
   - La pista de auditoría centraliza todos los cambios del sistema en una sola tabla estructurada (`auditoria`) con diferencias en JSON (`audi_cambios_diff_json`), evitando la creación y mantenimiento de múltiples tablas réplica redundantes por cada entidad de negocio.
