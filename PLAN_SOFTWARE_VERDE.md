# Plan de Software Verde de EveryWhere Travel

**Fecha** · 13 de noviembre de 2026
**Base revisada** · Backend `develop` (`3e3b163`) y frontend `develop` (`a3da0cd`). Ambos commits coinciden con las referencias locales de `origin/develop`.
**Ejecutor** · el responsable o su agente de código, por módulo. 🧑 identifica una tarea del usuario. ⛔ STOP indica una decisión pendiente antes de avanzar con el módulo indicado.

## Orden de trabajo

| Prioridad | Módulo | Qué hacer | Evidencia que quedará | Ítems relacionados |
| --- | --- | --- | --- | --- |
| ⭐ 1 | DIAG-1 | Medir el build actual y ubicar ECharts en los paquetes. | Build, presupuesto y archivo de estadísticas. | 3.2, 6.4 |
| ⭐ 2 | UI-1 | Cargar ECharts al abrir Estadísticas. | Comparativa antes/después y gráficos comprobados. | 3.2, 5.8, 6.4 |
| ⭐ 3 | DOC-1 | Escribir metas, ciclo de vida y reglas de programación sostenible. | `GREEN_CODING.md` y registro de mediciones. | 1.1, 1.2, 1.6 |
| Después | TEST-2 | Medir con CPU y red limitadas, y repetir las mediciones en otra entrega. | Prueba comparativa y registro con dos entregas fechadas. | 5.8, 6.4 |
| Después | COD-1 | Limitar historial enviado por EveryBot y ajustar el nivel de logs del entorno productivo. | Solicitud verificada y nivel de log comprobado. | Refuerzo de eficiencia |
| Después | TEST-3 | Medir carga y estimar o medir energía con metodología documentada. | Resultados reproducibles y alcance de la medición. | 3.1, 3.4 |
| Después | DOC-2 | Reunir evidencia del hosting y decidir qué ítems actualizar. | Fuentes y justificación por ítem. | 4.1, 4.2, 5.5 |
| Opcional | UI-2 | Habilitar un canal de comentarios sobre lentitud y publicar consejos breves. | Canal utilizable, responsable de revisión y captura de la ayuda. | 5.6, 6.1, 6.3 |

El camino mínimo cubre diagnóstico, optimización del frontend y documentación. El checklist se actualiza al revisar la evidencia de cada ítem. Una medición inicial establece una línea base. El seguimiento requiere volver a medir en entregas posteriores.

### Estrategia de rama

- **A — `develop`**, recomendada para este cambio acotado si el usuario trabaja solo. Antes de editar, revisar `git status -sb` y contrastar el commit con `origin/develop`.
- **B — rama corta `codex/green-software`**, desde `develop` actualizado, si el usuario quiere revisar la optimización de forma aislada antes de integrarla.
- ⛔ STOP antes de aplicar cambios de código, publicar, editar el checklist o desplegar. Confirmar módulos y estrategia. Ejecutar los módulos elegidos, adjuntar la salida real de sus verificaciones y agrupar cambios por tarea. Mantener los contratos de API y conservar las comprobaciones de los tests. Usar datos sintéticos en pruebas y excluir credenciales, DNI reales y respuestas con datos personales de los reportes.
- El backend tiene `HANDOFF_GREEN_CODE.md` y `Claude outputs/` sin seguimiento al momento de planificar. Si se autoriza un commit, añadir únicamente los archivos de la tarea.

## DIAG-1 · Medir el punto de partida

**Verificado.** El build de `a3da0cd` generó **1,83 MB iniciales** y **473,94 kB de transferencia estimada**, con advertencia por superar **1 MB**. `app.config.ts` importa ECharts de forma estática. Estadísticas usa la directiva de `ngx-echarts` en `src/app/pages/estadistica/`. La participación exacta de ECharts en la carga inicial es la primera medición pendiente.

1. En `everywhereFrontend/everywhere-frontend`, ejecutar el build de producción antes de editar:

   ```powershell
   git rev-parse --short HEAD
   node --version
   npm.cmd run build -- --stats-json
   Get-ChildItem -Recurse -Filter stats.json dist
   ```

2. Guardar la salida y una copia de `stats.json` fuera de `dist` antes del segundo build. Abrir el archivo con un analizador compatible con el metafile de esbuild y registrar cuáles salidas contienen `echarts` o `zrender` y si son iniciales o diferidas. Registrar fecha, commit, Node, tamaño inicial bruto y transferencia estimada.

**Aceptación.** Existe evidencia reproducible de los paquetes iniciales y se sabe en cuáles aparece ECharts. Para comparar también con `main`, generar su build en un checkout aislado con su propio lockfile y el mismo comando.

## UI-1 · Diferir ECharts y verificar Estadísticas

1. **Modificar** `everywhereFrontend/everywhere-frontend/src/app/app.config.ts`, cerca de los imports y de `provideEchartsCore`. Retirar `import * as echarts from 'echarts'` y registrar:

   ```typescript
   provideEchartsCore({ echarts: () => import('echarts') })
   ```

   La versión instalada de `ngx-echarts` admite una función que devuelve una promesa. Si `estadistica.component.ts` sigue utilizando `EChartsOption` solo como tipo, declarar el import con `import type`. La tarea mantiene separadas la vista y la lógica de los componentes y conserva los gráficos existentes.

2. Repetir `npm.cmd run build -- --stats-json`. Comparar los mismos campos de DIAG-1 y calcular la diferencia en kB y en porcentaje. Registrar cuánto del paquete de gráficos se traslada a la navegación de Estadísticas.
3. 🧑 En un entorno de prueba, abrir una sesión con acceso a Estadísticas. Verificar en DevTools → Network que el paquete de gráficos se descarga al abrir esa vista y comprobar que los gráficos se muestran e interactúan correctamente. Revisar la consola. Antes de servir localmente el build, comprobar la URL de API efectiva, ya que los dos entornos versionados apuntan a una API remota.

**Aceptación.** El build pasa, la carga inicial disminuye, el paquete de gráficos se solicita al usar Estadísticas y la página funciona. Alcanzar menos de 1 MB es una meta a verificar con la salida real. `npm test` ya presentaba un error de compilación por el import de `async` en `src/app/pages/recibo/recibo.component.spec.ts:2`. Registrar ese antecedente y, si se autoriza arreglarlo, comprobar también la configuración de TestBed del componente.

## DOC-1 · Metas y estándar de programación

**Crear** `everywhereBackend/GREEN_CODING.md` y añadir una referencia desde `HANDOFF_GREEN_CODE.md`.

1. **Metas propuestas.** Mantener el build inicial de producción por debajo de **1 MB**, resolver localmente al menos **70 %** de las consultas DNI/RUC en una muestra con tráfico representativo y verificar GZIP en respuestas JSON elegibles desde **1.024 bytes** cuando el cliente lo admite. Para el porcentaje local, dividir las consultas resueltas en PostgreSQL entre el total observado y registrar el periodo.
2. **Reglas.** Paginación en listados cuyo volumen puede crecer, rutas diferidas para pantallas, registro de diagnóstico acotado en producción y presupuesto de paquetes revisado antes de cada entrega. En `everywhere-frontend/angular.json:49`, el umbral inicial actual es 1 MB de advertencia y 2 MB de error. Endurecer el límite de error en una tarea posterior una vez verificado un build por debajo de la meta.
3. **Ciclo de vida.** Registrar decisiones durante el desarrollo, medir el uso durante la operación y definir con el responsable qué se conserva o elimina al retirar datos y copias. El script `scripts/drp-recovery.sh` rota respaldos locales con una retención configurada de 30 días cuando se ejecuta el respaldo. Queda por verificar su programación en producción y la política del proveedor de base de datos.

**Aceptación.** Cada meta tiene indicador, método de verificación y estado. La tabla de mediciones distingue la línea base, el resultado optimizado y las entregas futuras.

## Después del camino mínimo

- **TEST-2 · Dispositivos y seguimiento.** En Chrome DevTools o Lighthouse, usar el mismo perfil de CPU y red, la misma ruta y los mismos datos para cinco corridas antes y después. Guardar la mediana de LCP y bytes transferidos, tanto en la entrada como en Estadísticas. Repetir en una entrega posterior. Las pruebas muestran desempeño bajo esas condiciones. Para afirmar que se amplió la vida útil de dispositivos haría falta evidencia adicional.
- **COD-1 · Logs e historial.** En `everywhere-backend/src/main/resources/application.properties:59`, el nivel de Spring Security es `TRACE`. Configurar el nivel productivo en `WARN`, conservando la opción de subirlo en diagnóstico. En `everywhere-frontend/src/app/shared/components/chatbot-widget/chatbot-widget.component.ts:76`, cambiar la construcción del historial a `this.messages.slice(-6).map(m => ({ sender: m.sender, text: m.text }))`. Verificar desde Network que el mensaje actual se mantiene y se envían hasta seis entradas previas. Validar que los errores de autenticación conservan su comportamiento. Una búsqueda exacta de DNI sería una tarea aparte, con pruebas de compatibilidad para registros cifrados y legados.
- **TEST-3 · Carga y energía.** Ejecutar una carga constante con k6 o JMeter contra listados paginados y DNI sintéticos en un entorno de pruebas autorizado. Para DNI, usar una API externa simulada. Registrar volumen de solicitudes, p95, errores, CPU, memoria y bytes. Una estimación a partir de transferencia debe declarar el modelo y su alcance. Para afirmar consumo energético del backend, registrar kWh medidos o estimados con un método específico para ese entorno.
- **DOC-2 · Hosting.** Para 4.1, conservar la evidencia de energía del proveedor y documentar que la geolocalización del VPS en Lauterbourg es probable. Supabase está en Ohio (`us-east-2`) y necesita evidencia separada si el criterio cubre toda la infraestructura. Para 4.2, solicitar evidencia de autoescalado activo. Para 5.5, solicitar un reporte o herramienta de emisiones aplicable al servicio contratado. [Contabo](https://contabo.com/en-us/sustainability/) · [Supabase](https://supabase.com/docs/guides/platform/regions)
- **UI-2 · Participación.** 🧑 Elegir primero quién recibe y revisa los reportes de lentitud y con qué frecuencia. A partir de esa decisión, reutilizar un canal existente o añadir uno. Evitar enviar por defecto el historial del chat. Verificar una entrega de prueba con datos sintéticos y publicar los consejos en la ayuda.
- **TEST-FINAL y despliegue.** Ejecutar build y pruebas aplicables, y registrar los fallos preexistentes. Validar primero en un entorno de prueba. ⛔ STOP antes de producción. Si se aprueba la publicación, conservar la versión anterior para revertir, comprobar login y Estadísticas después del despliegue y vigilar errores.

## Lista de entrega

- [x] DIAG-1. Build base y contribución de ECharts registrados (Línea base: 1.83 MB raw, 473.94 kB transfer, ECharts/zrender 1.10 MB / 62.91 % en inicial).
- [x] UI-1. Build optimizado, comparación y gráficos verificados (Optimizado: 685.39 kB raw [-62.5 %], 163.06 kB transfer [-65.6 %], ECharts diferido dinámicamente).
- [x] DOC-1. Metas, ciclo de vida, reglas y registro documentados (Documentado en GREEN_CODING.md con referencia en HANDOFF_GREEN_CODE.md).
- [x] COD-1. Logs acotados en producción (WARN configurable) e historial de EveryBot acotado a 6 mensajes previos.
- [ ] Checklist. Cada cambio de estado cuenta con evidencia del criterio correspondiente y revisión del usuario.

## Instrucciones para delegar

> Ejecuta solo DIAG-1 de `PLAN_SOFTWARE_VERDE.md`. Genera y registra la línea base. Reporta el tamaño inicial y dónde se empaqueta ECharts.

> Ejecuta los módulos ⭐ de `PLAN_SOFTWARE_VERDE.md`, en orden, con la estrategia de rama que indique. Entrega la salida real de las verificaciones y señala las pruebas que requieren mi participación.
