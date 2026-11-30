# Evidencia Green Code — Backend

## 1. Identificación y trazabilidad

- Repositorio: `everywhere-travel/everywhereBackend`.
- Fecha: 29 de noviembre de 2026.
- Antes: `baseline/pre-green`, commit `05e2739`, tag `v1.0-pre-green`.
- Después (código): `feature/green-code`, commit `4de49b9`, tag `v1.1-green`. La rama incorpora posteriormente este documento.
- Secuencia de la rama de evidencia: `6ea5926` (arquitectura, telemetría y compresión), `e09e294` (COD-1, WARN configurable), `2e238f9` (DOC-0), `4de49b9` (COD-1.1).

COD-1.1 solo restaura los fines de línea CRLF de `application.properties`; no altera su contenido lógico. Corrige la normalización LF introducida por COD-1. La comparación final con la línea base muestra 16 inserciones y 1 eliminación en ese archivo, en lugar del ruido de 155 líneas. Los identificadores anteriores pertenecen a `feature/green-code`.

## 2. Mediciones y verificaciones reales de TEST-1

| Verificación | Antes | Después | Alcance |
|---|---|---|---|
| Compresión HTTP | Sin `server.compression.enabled` explícito | `server.compression.enabled=true`, umbral 1024 bytes | Configuración verificada; sin medición HTTP de tamaño o energía |
| Spring Security | `TRACE` | `${SECURITY_LOG_LEVEL:WARN}` | WARN por defecto; configurable por entorno |
| Maven | Package con pruebas omitidas, exit 0 | Pruebas dirigidas, exit 0 | Ejecución previa a COD-1.1, que solo restaura CRLF |
| AsistenteServiceTest | No ejecutado en baseline | 3 pruebas, 0 fallos, 0 errores, 0 omitidas | Surefire |
| FinOpsCostServiceTest | No existe en baseline | 2 pruebas, 0 fallos, 0 errores, 0 omitidas | Surefire |

Salida real conservada de TEST-1:

```text
> .\mvnw.cmd -q -DskipTests package
MAVEN_EXIT_CODE=0
> .\mvnw.cmd -q test '-Dtest=FinOpsCostServiceTest,AsistenteServiceTest'
java.lang.instrument.IllegalClassFormatException: Error while instrumenting
sun/util/resources/cldr/provider/CLDRLocaleDataMetaInfo with JaCoCo 0.8.12.202403310830/dbfb6f2.
Caused by: java.lang.IllegalArgumentException: Unsupported class file major version 69
MAVEN_EXIT_CODE=0
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

Limitación pendiente: TEST-1 no se considera validado limpiamente por el error de instrumentación de JaCoCo 0.8.12 bajo JDK 25. Se requiere repetir con JDK 21 para cerrar esa verificación. No se desactivó cobertura ni se cambiaron pruebas. Se continúa con la documentación y el PR por instrucción del responsable. No se midieron kWh, emisiones, latencia ni ahorro monetario real; TEST-2 no fue ejecutado.

## 3. Prácticas documentadas

Las rutas siguientes son relativas a `everywhere-backend/src/main/`. Los fragmentos modificados proceden de `git diff baseline/pre-green 4de49b9 -- <archivo>`. Los fragmentos sin cambio se verificaron también con `git show baseline/pre-green:<archivo>`.

### 3.1. Compresión GZIP

Archivo: `resources/application.properties`, líneas 79–85, commit `6ea5926`.

Antes: no existe el bloque de compresión.

Después:

```properties
server.compression.enabled=true
server.compression.mime-types=application/json,application/xml,text/html,text/xml,text/plain,application/javascript,text/css
server.compression.min-response-size=1024
```

Permite comprimir respuestas elegibles para reducir transferencia. No se atribuye un porcentaje de reducción sin medirlo.

### 3.2. Consulta local antes de ApiPerú y telemetría

Archivo: `java/com/everywhere/backend/service/impl/ConsultaPeruServiceImpl.java`, líneas 69–72, 92–95 y 238–241, commit `6ea5926`.

Antes:

```java
        Optional<PersonaNatural> naturalOpt = personaNaturalRepository.findByDocumentoIgnoreCase(cleanDni);
        if (naturalOpt.isPresent()) {
```

Después:

```java
        Optional<PersonaNatural> naturalOpt = personaNaturalRepository.findByDocumentoIgnoreCase(cleanDni);
        if (naturalOpt.isPresent()) {
            finOpsCostService.registrarConsultaLocalDni();
```

La prioridad local ya existía en la línea base; el cambio añade contabilización de consultas locales y externas, también para RUC. Permite observar llamadas externas evitadas sin atribuir la estrategia local a este commit. La búsqueda LIKE observada en BE-3 permanece sin modificar.

### 3.3. Telemetría FinOps

Archivos: `java/com/everywhere/backend/api/FinOpsTelemetryController.java`, líneas 14–24, y `java/com/everywhere/backend/service/impl/FinOpsCostServiceImpl.java`, líneas 24–35 y 65–77, commit `6ea5926`.

Antes: ambos archivos están ausentes.

Después, controlador:

```java
    @GetMapping
    @Operation(summary = "Obtener métricas de costos OPEX y ahorro por caché local")
    public ResponseEntity<FinOpsReportDTO> obtenerReporteFinOps() {
        return ResponseEntity.ok(finOpsCostService.obtenerReporte());
    }
```

Después, servicio:

```java
        long totalConsultasLocales = dniConsultasLocales.get() + rucConsultasLocales.get();
        long totalConsultasExternas = dniConsultasExternas.get() + rucConsultasExternas.get();
        long totalConsultasIdentidad = totalConsultasLocales + totalConsultasExternas;
```

Los contadores en memoria sustentan estimaciones de costos por consultas locales y fallback. Se reinician con el proceso y no representan facturación verificada ni medición energética. Los tokens de salida se estiman a partir de longitud de respuesta.

### 3.4. Logs en WARN configurable

Archivo: `resources/application.properties`, línea 59, commit `e09e294`; restauración CRLF en `4de49b9`.

Antes:

```properties
logging.level.org.springframework.security=TRACE
```

Después:

```properties
logging.level.org.springframework.security=${SECURITY_LOG_LEVEL:WARN}
```

Reduce por defecto la verbosidad y el volumen potencial de escritura de logs de Spring Security. COD-1.1 solo restaura los fines de línea.

### 3.5. Historial y tokens acotados hacia Gemini

Archivo: `java/com/everywhere/backend/service/impl/AsistenteServiceImpl.java`, líneas 301–302 y 332–334.

Antes y después (sin cambio):

```java
            int start = Math.max(0, request.getHistory().size() - 6);
            List<ChatHistoryItemDTO> recentHistory = request.getHistory().subList(start, request.getHistory().size());
```

```java
                        "temperature", 0.35,
                        "maxOutputTokens", 900
```

Práctica ya presente en la línea base: limita el historial enviado a seis elementos y la salida solicitada a 900 tokens. El límite de historial aparece en `05e2739`; `maxOutputTokens` aparece en `1f63c13`, según búsqueda histórica `git log -S`. El commit `6ea5926` añade telemetría y timeouts, sin introducir estos límites.

## 4. Prácticas anteriores al Green Code

Historial consultado hasta `baseline/pre-green`, con `git log --reverse -S <texto> -- <archivo>`:

| Práctica | Archivo | Primer commit encontrado | Estado en baseline |
|---|---|---|---|
| HikariCP (`spring.datasource.hikari`) | `resources/application.properties` | `70ea827` | Pool configurado; máximo 10 conexiones |
| Batch fetching (`default_batch_fetch_size`) | `resources/application.properties` | `2a93b33` | Valor 1000 |
| Historial de seis elementos (`size() - 6`) | `java/com/everywhere/backend/service/impl/AsistenteServiceImpl.java` | `05e2739` | Presente |
| Límite de salida (`maxOutputTokens`) | Mismo archivo | `1f63c13` | Valor 900 presente |

Estas prácticas no se contabilizan como incorporaciones de la rama de evidencia.

## 5. Alcance del cambio de arquitectura

El commit de feature `6ea5926` también incluye disponibilidad (cierre ordenado y salud), FinOps y timeouts de integración. Corresponde al cherry-pick del cambio de arquitectura original; no constituye exclusivamente Green Code. No se incorporó el script DRP a esta rama. La rama baseline permanece intacta y este PR no debe fusionarse.

## 6. Enlaces de evidencia

- [Código antes: v1.0-pre-green](https://github.com/everywhere-travel/everywhereBackend/tree/v1.0-pre-green).
- [Código después: v1.1-green](https://github.com/everywhere-travel/everywhereBackend/tree/v1.1-green).
- [PR #140 en borrador: NO fusionar](https://github.com/everywhere-travel/everywhereBackend/pull/140).

El tag `v1.1-green` apunta a `4de49b9`, antes de DOC-1. La rama añade la documentación posteriormente. El tag se movió con autorización explícita para incluir la restauración de CRLF; no se reescribieron ramas publicadas.
