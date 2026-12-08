# Memoria del Bloque III · JADE Salud

Seguridad en Entornos Móviles · Universidad de Málaga · Curso 2026/27  
Grupo D (Supergrupo 1): Ángel Gallego Güeto, David López Callejón, Jorge de Torres Suárez y Esteban Sánchez Gámez  
Dominio: Salud (AppSalud, historial médico personal) · Etiqueta del código entregado: `bloque-III` (`33bec22f0724`)

## 1. Visión general de la aplicación y del Bloque III

**AppSalud** (`es.uma.seguridad.salud`, Kotlin + Jetpack Compose, `minSdk 26`, `targetSdk 37`) permite a un usuario autenticarse, consultar su listado de registros de salud, conservar una caché local del listado en Room para consulta sin red y abrir el detalle de cada registro (siempre contra la API) desde la lista o mediante el enlace profundo `appsegura://detalle/{id}`. Toda la ejecución de laboratorio utiliza datos ficticios servidos por `laboratorio/backend_salud.py` sobre el backend docente.

Durante el Bloque III hemos integrado y verificado tres capas de seguridad sobre el proyecto base del Bloque II (`bloque-II`): cifrado del almacenamiento local en **P3.1**, comunicaciones seguras con TLS y anclaje de clave pública en **P3.2**, y endurecimiento del manifiesto, mitigación de fugas, reducción con R8, inventario de dependencias, medida de resiliencia, firma con clave de grupo y empaquetado de entrega en **P3.3**.

| Integrante | Ámbito principal en el equipo | Aportación destacada en el Bloque III |
| --- | --- | --- |
| Ángel Gallego Güeto | Autenticación, sesión y navegación | Cifrado de sesión con Android Keystore, puerta biométrica con `CryptoObject` y retirada de secretos de logcat (PR #6). |
| David López Callejón | Almacenamiento local, inventario y empaquetado | Inventario de datos, revisión del empaquetado multiplataforma (`git archive`), coherencia documental y auditoría de evidencias (PR #12). |
| Jorge de Torres Suárez | API remota y comunicaciones seguras | Consolidación grupal de P3.1 (PR #8), HTTPS, bloqueo de HTTP en loopback, anclaje SPKI con pin de reserva y verificación de P3.2 (PR #9). |
| Esteban Sánchez Gámez | Permisos, informes y endurecimiento final | Gestión de permiso `CAMERA` en P3.1 (PR #7), endurecimiento P3.3, R8, firma con clave del grupo, resiliencia y publicación inicial de artefactos (PR #10 y #11). |

Esta memoria reúne los trabajos de grupo de P3.1, P3.2 y P3.3 y acompaña a `Diseno_de_seguridad.pdf` (5 apartados y lista de 16 puntos) y `Puesta_en_marcha.pdf` para la auditoría del Bloque IV.

## 2. Práctica P3.1 · Cifrado del almacenamiento local

### 2.1. Trabajo realizado

- **Cifrado autenticado en reposo (`Cripto.kt`, `SesionLocal.kt`):** el token de sesión y el nombre de usuario se empaquetan juntos en el campo `datos` de `shared_prefs/sesion.xml` usando **AES-256-GCM** (etiqueta de 128 bits, nonce de 12 bytes generado por el sistema en cada cifrado) con una clave simétrica `clave_datos` en **Android Keystore**.
- **Vinculación biométrica (`PuertaBiometrica.kt`):** la clave exige autenticación por operación (`setUserAuthenticationRequired(true)`) y se invalida al registrar una nueva huella (`setInvalidatedByBiometricEnrollment(true)`). `BiometricPrompt` recibe el `Cipher` dentro de un `CryptoObject` y solo devuelve un cifrador usable tras validar la huella. Si la clave queda invalidada o el paquete no se puede descifrar, la app borra preferencias y clave y devuelve al acceso.
- **Migración y limpieza:** al arrancar tras actualizar desde P2.3 se eliminan automáticamente los antiguos campos en claro (`token` y `usuario`). Al pulsar **Salir**, se limpian memoria (`estadoLogin`, `estadoLista`, `estadoDetalle`, token/usuario) y `sesion.xml` y se borran las filas de esa cuenta en Room (`dao.borrarDe(propietario)`).
- **Retirada de secretos en logcat:** se eliminó el registro del objeto `RespuestaLogin` en `Repositorio.kt` y se bajó `HttpLoggingInterceptor` a `BASIC` en debug (y a `NONE` en `release`/`verificacion` a partir de P3.3).
- **Permiso de cámara (estado en P3.1 y cambio posterior):** en P3.1 (PR #7) Esteban aisló la petición de `CAMERA` con explicación previa, tolerancia a denegación y comprobación al volver de Ajustes sin almacenar aún fotografías; posteriormente en P3.3 se retiró `CAMERA` del manifiesto por mínimo privilegio al seguir pendiente la captura real.

### 2.2. Tabla comparativa de P3.1 (antes y después)

| Dato | Antes de P3.1 (`bloque-II`) | Después de P3.1 (consolidado) | Qué sigue sin proteger |
| --- | --- | --- | --- |
| Token de sesión | Texto plano en `sesion.xml` (`token`) | Cifrado con AES-256-GCM en `datos` con clave de Keystore ligada a huella (`CryptoObject`) | Visible en memoria del proceso mientras la sesión está abierta; el cierre local no lo revoca en el servidor. |
| Usuario y datos de login | Texto plano en `sesion.xml` (`usuario`) | Usuario cifrado junto al token en `datos`; campos antiguos borrados al migrar | Usuario, `nombre` y `rol` de `RespuestaLogin` permanecen en memoria durante la sesión; `propietario` sigue legible en Room. |
| Registros de salud (Room) | SQLite (`appbase.db`) legible en claro | Separados por `propietario` (clave primaria `id`) y borrados al cerrar sesión (`borrarDe`) | La base SQLite y sus ficheros `-wal`/`-shm` siguen sin cifrado de aplicación y pueden quedar restos en páginas libres. |
| Registros de la aplicación (logcat) | Token, contraseña y cuerpos completos en logcat (`BODY` + `Log.d`) | `Log.d` sustituido por mensaje sin datos; `BASIC` en debug (`NONE` en publicación/verificación desde P3.3) | En `debug` `BASIC` conserva método, URL, código y tamaño; en publicación `Resiliencia` escribe su etiqueta de aviso sin datos de usuario. |
| Fotografías de informes | Solo solicitud de permiso `CAMERA`, sin ficheros | Permiso aislado y verificado en P3.1; retirado del manifiesto en P3.3 hasta implementar captura | Si en el futuro se guardan fotos habrá que cifrarlas y definir política de recuperación propia. |

### 2.3. Verificación grupal de P3.1

En la verificación grupal documentada en `docs/p31/VERIFICACION.md` (23-11-2026, Android 17 / API 37) se comprobaron el flujo completo (acceso, confirmación con huella, listado, detalle, cierre forzado con desbloqueo y cancelación, y salida) y las tres evidencias: `sesion.xml` contenía únicamente `datos` (nonce de 12 bytes, cifrado + etiqueta de 40 bytes, vacío tras salir), `appbase.db` conservaba las filas en claro mientras la sesión estaba abierta y 0 filas tras salir, y logcat no contenía contraseña, token, `Authorization` ni contenido clínico. También se validó la migración limpiando un `sesion.xml` simulado de P2.3. El inventario actualizado hasta P3.3 está en `docs/p22/INVENTARIO_DATOS.md`.

## 3. Práctica P3.2 · Comunicaciones seguras y anclaje

### 3.1. Trabajo realizado

- **Política de red generada por variante (`GenerarPoliticaRed` en `app/build.gradle.kts`):** bloquea HTTP globalmente (`cleartextTrafficPermitted="false"`) y explícitamente en loopback (`localhost`, `ip6-localhost`, `127.0.0.1`, `::1`), cerrando el comportamiento permisivo de Android 17 para loopback.
- **Separación estricta de entornos:** `debug` coloca el almacén de usuario (y, si se pasa `p32LabCa`, la CA de laboratorio) dentro de `<debug-overrides>`. `release` elimina por completo `<debug-overrides>` y la CA de laboratorio, confiando solo en las CA del sistema y exigiendo pines SPKI cuando se configura `p32ReleaseUrl`. `verificacion` (`debuggable=false`) permite validar el anclaje contra `https://127.0.0.1:8443/` con la CA de laboratorio restringida a ese host y dos pines SPKI válidos hasta el `2028-12-31`.
- **Cliente HTTP (`ApiServicio.kt`):** desactiva redirecciones (`followRedirects(false)`) y valida en compilación que la URL sea HTTPS.

### 3.2. Tabla comparativa de P3.2 (antes y después)

| Aspecto | Antes de P3.2 | Después de P3.2 | Qué sigue sin proteger |
| --- | --- | --- | --- |
| Credenciales en tránsito | Visibles en claro en proxy/red (HTTP) | Cifradas sobre TLS 1.2/1.3 y ancladas por SPKI | Visibles si se compromete el dispositivo, se modifica la app o se accede al servidor. |
| Token de sesión (`Authorization`) | Visible en cada petición HTTP | Cifrado y anclado en el canal HTTPS | El token sigue siendo predecible en el backend docente y visible en los extremos. |
| Contenido de los registros | Visible en respuestas HTTP | Cifrado en tránsito sobre HTTPS | Persistencia local en Room sin cifrar y exposición si el dispositivo está comprometido. |
| Metadatos de la conexión | Visibles en claro | URLs y cabeceras cifradas por TLS | Un observador de red sigue viendo IP de destino, momentos de conexión y tamaños aproximados. |
| Autorización del servidor | Sin comprobar propiedad del registro | Sin cambios en el cliente (fallo del backend docente) | Cualquier usuario autenticado puede consultar `/api/elementos/{id}` de otra cuenta (riesgo asumido en §5 del diseño). |

### 3.3. Decisión de anclaje, rotación y verificación grupal

En producción aplicaríamos anclaje SPKI con pin de reserva y fecha de caducidad dado el carácter sanitario de los datos y el control propio sobre el backend. El procedimiento de rotación previsto (aviso con 60 días, convivencia de ambos pines durante la transición, despliegue al alcanzar ≥95 % de sesiones activas en versiones compatibles, rechazo solo en versiones que carezcan del pin de la nueva hoja mientras no actualicen o venza `<pin-set>`, monitorización TLS y vuelta atrás a la hoja previa si sigue siendo segura) está detallado en el apartado 3 de `Diseno_de_seguridad.pdf`.

En la verificación grupal histórica de `docs/p32/VERIFICACION.md` (23-11-2026, Android 17) se demostró con sonda de instrumentación y cliente Retrofit: HTTP bloqueado en loopback en las tres variantes; HTTP 200 en `verificacion` con la hoja actual y con la de reserva; rechazo `Pin verification failed` frente a una tercera hoja de la misma CA; y rechazo `Trust anchor for certification path not found` en una compilación `release` configurada para el host de ensayo con dos pines frente a la CA de laboratorio. En la entrega final P3.3, `SaludApp-release.apk` apunta a `https://appsalud.invalid/` y carece de `<pin-set>` (conservando solo CA del sistema y bloqueo de HTTP), mientras que `SaludApp-verificacion.apk` sí incluye los dos pines SPKI para `127.0.0.1`.

## 4. Práctica P3.3 · Endurecimiento, empaquetado y cierre

### 4.1. Trabajo realizado

- **Manifiesto y superficie:** retirada de `CAMERA` por mínimo privilegio; verificación del manifiesto fusionado (`fusion-release.txt`), dejando exportados solo `MainActivity` y `ProfileInstallReceiver` (protegido por `DUMP`), con `android:debuggable` ausente, `android:allowBackup="false"` y reglas duales de exclusión (`backup_rules.xml` para API 26–30 y `data_extraction_rules.xml` para API 31+ con `<cloud-backup>` y `<device-transfer>`).
- **Validación de enlaces profundos:** `MainActivity` filtra `appsegura://detalle/{id}` con `/[1-9][0-9]{0,9}`, rechaza query/fragment, elimina extras externos (`sinDatosExternos()`) y exige sesión abierta en memoria.
- **Cinco fugas:** `FLAG_SECURE` aplicado a listado y detalle (`VentanaSegura`); `HttpLoggingInterceptor.Level.NONE` y `Registro.d`/`w` desactivados en variantes no debug; copias y transferencias cerradas; portapapeles y notificaciones revisados (no aplican).
- **Reducción R8 y dependencias:** R8 activo sin `packageScope` en `release` y `verificacion`, produciendo **1 único `classes.dex` con 3.424 clases** en cada APK. Los **tres bloques de directivas** de `app/src/main/keepRules/reglas.keep` (Retrofit, `modelo.**` y constructores de `RoomDatabase`) tienen motivo escrito y `Resiliencia` no lleva `-keep` (`R8$$REMOVED$$CLASS$$557`). El inventario de `releaseRuntimeClasspath` (`entrega/P3.3/evidencias/dependencias.txt`) registra **19 entradas directas** y **146 módulos resueltos** (incluido el BOM de Compose `2026.02.01`), con **0 versiones dinámicas**.
- **Medida de resiliencia (`Resiliencia.kt`):** comprueba el SHA-256 del certificado firmante frente a la huella del grupo (`bf0a8ab0…cc03358d`) y registra el resultado en `Log.w` con la etiqueta `RESILIENCIA` sin bloquear la ejecución. En `Diseno_de_seguridad.pdf` §4.3 se documentan el adversario objetivo, los 4,6 s medidos al instalar/arrancar `debug` con otra firma, la estimación de 10–20 min para elusión completa, las consecuencias y el compromiso de usar `Log.w` en publicación.
- **Firma de grupo, trazabilidad y revisión del empaquetado:** ambos APK están firmados con la clave propia del Grupo D (`CN=JADE Salud Grupo D`, esquema v2), sin `.jks` ni `claves.properties` en Git ni en su historial, y vinculados a `bloque-III` (`33bec22`). El 08-12-2026 se rehizo el ZIP del profesor con `git archive bloque-III` (`gradlew` en LF), se comprobó `./gradlew :app:assembleRelease :app:testDebugUnitTest :app:lintRelease` en macOS (0 errores de lint, test correcto) y se completó la comprobación independiente de `Puesta_en_marcha.pdf` en dos emuladores recién reiniciados: Android 14 en macOS (`ana` y `luis`, logcat completo sin datos sensibles) y Android 17 en Linux (`ana`, recientes en negro por `FLAG_SECURE`, logcat limpio y arranque de `SaludApp-release.apk`). Queda pendiente únicamente la copia cifrada de respaldo y el gestor compartido de la clave de firma con un segundo integrante.

### 4.2. Entregables finales y verificación de integridad

- **Paquete del profesor (`P3.3_profesor.zip`, entrega en Campus Virtual):** código fuente generado con `git archive bloque-III` (`33bec22f0724`), `Memoria_Bloque_3.pdf`, `P3.3_auditoria.zip`, `evidencias/` y `LEEME.txt`.
- **Paquete de auditoría (`entrega/P3.3/P3.3_auditoria.zip`):** incluye los dos APK firmados y reducidos, `Diseno_de_seguridad.pdf`, `Puesta_en_marcha.pdf` y el backend ficticio de laboratorio (`backend/`):
  - `SaludApp-release.apk` — SHA-256: `36e8815d9afc0a91fb584cbc97dae9f56526b29217ac9e5b7f65dd20792a3c77`
  - `SaludApp-verificacion.apk` — SHA-256: `06f896a844fa388cd1ac0ea13188e42f70ef618e890ab25aec48afedff5ad26a`

## 5. Declaración de uso de herramientas de inteligencia artificial

El equipo se ha apoyado puntualmente en asistentes de inteligencia artificial (Claude y GPT) para tareas de apoyo en programación, comprobaciones, revisión técnica y redacción de la documentación (esta memoria, el documento de diseño de seguridad y la nota de puesta en marcha), siempre bajo la dirección, criterio y revisión final de los integrantes del grupo.
