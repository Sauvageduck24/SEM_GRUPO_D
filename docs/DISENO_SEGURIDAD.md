# Diseño de seguridad · JADE Salud

Grupo D del Supergrupo 1 · Seguridad en Entornos Móviles · Bloque III (P3.3)  
Integrantes: Ángel Gallego Güeto, David López Callejón, Jorge de Torres Suárez y Esteban Sánchez Gámez

## 1. Aplicación y modelo de amenazas

### 1.1. Descripción funcional y arquitectura

**AppSalud** (`es.uma.seguridad.salud`, `minSdk 26`, `targetSdk 37`, Kotlin + Jetpack Compose) es una aplicación de historial médico personal para consultar registros de salud (antecedentes, consultas e informes) con caché local del listado para consulta sin conexión, siempre sobre datos ficticios del backend docente.

Se estructura en cuatro capas dentro del módulo `app/`:

- **Interfaz y navegación (`ui/`):** `MainActivity` (extiende `FragmentActivity` para alojar `BiometricPrompt`) envuelve `Navegacion` dentro de `PuertaBiometrica`. Las pantallas son: **Acceso** (`PantallaLogin`, contraseña enmascarada con `PasswordVisualTransformation`), **Puerta biométrica** (`PuertaBiometrica`, bloquea la composición de la navegación en `PENDIENTE_DE_GUARDAR` y `BLOQUEADA` exigiendo huella mediante `CryptoObject`), **Listado** (`PantallaLista`, acciones **Recargar**, apertura de detalle y **Salir**) y **Detalle** (`PantallaDetalle`, muestra título, contenido y fecha del `id` seleccionado).
- **Estado (`VistaModelo`):** expone `StateFlow<EstadoUi<T>>` (`Reposo`, `Cargando`, `Exito`, `Error`) y coordina las operaciones en `viewModelScope` sin mostrar trazas ni mensajes crudos de excepción.
- **Datos (`datos/`):** `Repositorio` media en `Dispatchers.IO` entre: **Red** (`ApiServicio`, `ClienteRed` sobre Retrofit + OkHttp + `kotlinx.serialization`, endpoints `POST /api/login`, `GET /api/elementos`, `GET /api/elementos/{id}` y `GET /api/perfil`, este último sin pantalla activa), **Sesión** (`SesionLocal`, `Cripto`, token y usuario cifrados en `shared_prefs/sesion.xml` con Android Keystore) y **Caché local** (`BaseDatos`, `RegistroSaludDao` en Room `appbase.db`, tabla `elementos` con clave primaria `id` y filtro por `propietario`; el modo sin red solo cubre el listado, mientras que el detalle consulta siempre la API).
- **Entrada externa:** `MainActivity` acepta `appsegura://detalle/{id}`, validado antes de navegar y solo ejecutable con sesión abierta en memoria.

### 1.2. Activos, límites de confianza y adversarios

- **Activos:** contraseña, token de sesión, identificador de usuario (además de `nombre` y `rol` devueltos en memoria al iniciar sesión), registros de salud y la operación autenticada de consulta.
- **Límites de confianza:** el proceso de la app, Android Keystore y el backend docente. Quedan fuera la red, otras apps locales, los canales de copia/transferencia y el APK distribuido.
- **Adversarios considerados:** (1) acceso a archivos locales o copias del dispositivo; (2) aplicación maliciosa local que lanza Intents o enlaces profundos; (3) atacante en red (wifi pública, proxy o certificado suplantado); (4) analista o redistribuidor con el APK.
- **Adversarios descartados:** control total del sistema (`root`/kernel comprometido, porque puede leer memoria e instrumentar la app mientras se usa), acceso físico o compromiso del servidor backend (corresponde a infraestructura del servidor) e ingeniería social sobre el usuario legítimo (actúa con credenciales válidas).

| Activo | Adversario | Vía de ataque | Control aplicado o supuesto asumido |
| --- | --- | --- | --- |
| Token y usuario guardados | Acceso físico / copias | Lectura de `sesion.xml` o backup/transferencia | AES-256-GCM en Android Keystore con huella (`CryptoObject`), `allowBackup=false` y reglas duales de exclusión. |
| Contraseña y tráfico | Atacante de red | Escucha en claro o MITM | HTTP bloqueado (incluido loopback), HTTPS sin redirecciones, CA del sistema en publicación y anclaje SPKI con reserva. |
| Historial en pantalla | Observador / segundo plano | Captura o miniatura de recientes | `FLAG_SECURE` en listado y detalle (`VentanaSegura`). |
| Caché local del listado | Acceso privado / `root` | Lectura de `appbase.db` | Filtro por `propietario`, borrado al salir, `debuggable=false` y exclusión en backup; sin cifrado SQLite (§5). |
| Navegación al detalle | App maliciosa local | Enlace `appsegura://detalle/{id}` manipulado | Validación de URI/entero positivo, limpieza de extras y sesión activa; la falta de autorización por registro en el backend docente queda como riesgo asumido (§5). |
| Integridad del APK | Analista / redistribuidor | Decompilación o refirmado | R8 activo con directivas mínimas justificadas y aviso local de firma en `Resiliencia` (§4.3 y §5). |

## 2. Datos en reposo

El token y el usuario se almacenan juntos en `datos` dentro de `shared_prefs/sesion.xml`, cifrados con **AES-256-GCM** (etiqueta de 128 bits), una clave en **Android Keystore** (`clave_datos`) y un nonce de 12 bytes generado por el sistema en cada operación. La clave exige autenticación por uso (`setUserAuthenticationRequired(true)`) y se invalida al registrar una biometría nueva (`setInvalidatedByBiometricEnrollment(true)`). `PuertaBiometrica` pasa el `Cipher` a `BiometricPrompt` vía `CryptoObject` y solo opera con el cifrador autorizado devuelto por el sistema; si la clave se invalida o falla el descifrado, se borran preferencias y clave y se solicita de nuevo el acceso. Al arrancar también se borran los campos antiguos en claro de P2.3 (`token`, `usuario`), y la contraseña nunca se persiste.

Room conserva en `appbase.db` la copia local del listado para modo sin conexión, separada por `propietario`. Al pulsar **Salir**, se limpian memoria (`estadoLogin`, `estadoLista`, `estadoDetalle`, token/usuario), `sesion.xml` y las filas de esa cuenta (`dao.borrarDe(propietario)`), aunque pueden quedar restos en páginas libres o `-wal`/`-shm` y el servidor no revoca el token. `android:allowBackup="false"` desactiva la copia en la nube, `backup_rules.xml` excluye `sharedpref` y `database` en API 26–30 y `data_extraction_rules.xml` excluye ambos dominios en API 31+ tanto en `<cloud-backup>` como en `<device-transfer>`.

## 3. Datos en tránsito

### 3.1. Política de red y variantes

`GenerarPoliticaRed` (`app/build.gradle.kts`) genera `network_security_config.xml` por variante bloqueando HTTP globalmente y en loopback (`localhost`, `ip6-localhost`, `127.0.0.1`, `::1`, necesario en Android 17). OkHttp desactiva redirecciones (`followRedirects(false)`).

- **Publicación (`release`):** solo admite CA del sistema (`<certificates src="system"/>`), sin `<debug-overrides>` ni CA de laboratorio. Cuando se compila con `p32ReleaseUrl`, exige dos pines SPKI distintos y caducidad futura. El `SaludApp-release.apk` entregado apunta a `https://appsalud.invalid/` (al no existir servidor público del grupo), por lo que **no lleva `<pin-set>`**.
- **Verificación (`verificacion`):** comparte código, firma de grupo y R8 con `release` (`debuggable=false`), apunta a `https://127.0.0.1:8443/`, confía solo para ese host en la CA del laboratorio y exige uno de dos pines SPKI (hoja incluida o reserva) hasta el **31-12-2028**.
- **Depuración (`debug`):** concentra las excepciones en `<debug-overrides>` (almacén de usuario y, si se suministra `p32LabCa`, la CA de laboratorio).

### 3.2. Decisión sobre anclaje en producción

En producción **sí aplicaríamos anclaje SPKI con pin de reserva y fecha de caducidad**: el dominio maneja información sanitaria y el backend sería administrado por el propio equipo, lo que permite planificar renovaciones. Para mitigar el riesgo de bloquear a usuarios que tardan en actualizar en una revocación urgente, se mantiene siempre una clave de reserva prepublicada y expiración del `<pin-set>` para degradar a validación estándar de CA del sistema en lugar de dejar la app inutilizable.

### 3.3. Procedimiento de rotación y límites del canal

La rotación es un procedimiento diseñado y aún no ejecutado en producción: el equipo de servidor avisa con al menos **60 días** de antelación; se prueban ambas hojas (actual y reserva) antes del cambio; durante la transición **ambos pines** (el de la hoja vigente y el de la clave siguiente/reserva) conviven en `<pin-set>` al publicar la actualización de la app; y el servidor sustituye el certificado solo al alcanzarse un umbral operativo propuesto de **≥95 % de sesiones activas** en versiones compatibles. Los clientes cuyas versiones no incluyan el pin de la nueva hoja (las que ya llevan el pin de reserva siguen conectando) fallarán la validación tras el cambio y verán error de conexión hasta actualizar o hasta que expire `<pin-set>`, por lo que se acompañaría de aviso de actualización in-app y monitorización de errores de handshake/login. Ante un fallo tras rotar, se volvería a la hoja anterior mientras su clave privada siga siendo segura. Al vencer `<pin-set>`, Android mantiene la validación de cadena de CA y nombre de host.

Como validación técnica previa, en P3.2 (23-11-2026, APK de prueba `aee7a711…bc3fbaa1df`) se verificó que `verificacion` aceptaba la hoja actual y la de reserva y rechazaba con `Pin verification failed` una tercera hoja de la misma CA. El canal TLS **no protege** metadatos (IP, tiempos, tamaños), terminales o servidor comprometidos ni la **autorización por registro en el backend docente**.

## 4. Superficie y endurecimiento

### 4.1. Componentes, permisos y validación de entradas

- **Componentes:** solo están exportados `MainActivity` (lanzador y `appsegura://detalle/{id}`) y `ProfileInstallReceiver` (protegido por `DUMP`). Startup provider y `MultiInstanceInvalidationService` de Room no están exportados.
- **Enlace profundo e Intents:** `MainActivity` exige esquema `appsegura`, autoridad `detalle`, ausencia de query/fragment y ruta `/[1-9][0-9]{0,9}`, limpia extras/data/clipData/selector (`sinDatosExternos()`) antes de pasar el Intent a Compose, y `Navegacion` comprueba sesión abierta antes de abrir el detalle. No hay reenvío de Intents ni `PendingIntent`.
- **Permisos:** `INTERNET`, `USE_BIOMETRIC`, `USE_FINGERPRINT` (compatibilidad con Android 8) y el permiso de firma `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de AndroidX Core. `CAMERA` se retiró en P3.3 por mínimo privilegio al seguir pendiente la captura de informes.

### 4.2. Fugas, reducción R8 y dependencias

- **Cinco fugas:** `FLAG_SECURE` activo en listado y detalle (no en `PantallaLogin`, donde la contraseña va enmascarada); `HttpLoggingInterceptor.Level.NONE` y `Registro.d`/`w` desactivados en variantes no debug; copias y transferencias cerradas por manifiesto y reglas duales; portapapeles y notificaciones no aplican.
- **Reducción R8:** activa en `release` y `verificacion` (1 DEX, 3.424 clases; `mapping.txt` solo en salida de compilación). `app/src/main/keepRules/reglas.keep` agrupa **tres bloques de directivas** con motivo escrito: (1) atributos `Signature`, `InnerClasses`, `EnclosingMethod`, `RuntimeVisibleAnnotations`, `AnnotationDefault` y `retrofit2.Call`/`kotlin.coroutines.Continuation` (con ofuscación/reducción permitidas) para la resolución reflexiva de métodos `suspend` en Retrofit; (2) conservación de `es.uma.seguridad.salud.modelo.**` y su `Companion` (regla amplia del material de P3.3 para preservar los modelos de serialización, asumiendo que deja legibles sus nombres en el binario); y (3) constructores sin argumentos de `RoomDatabase` para `BaseDatos_Impl`. `Resiliencia` no lleva `-keep` y queda eliminada/integrada por R8 (`R8$$REMOVED$$CLASS$$557`).
- **Dependencias:** `entrega/P3.3/evidencias/dependencias.txt` (`releaseRuntimeClasspath`) inventaría **19 entradas directas** y **146 módulos resueltos** (incluidas transitivas y el BOM de Compose `2026.02.01`), con **0 versiones dinámicas**.

### 4.3. Medida de resiliencia (comprobación de firma)

En `MainActivity.onCreate`, `Resiliencia.comprobar` calcula el SHA-256 del certificado firmante del paquete y lo compara con la huella del grupo (`bf0a8ab0…cc03358d`), escribiendo `Firma correcta` o `FIRMA DISTINTA DE LA ESPERADA` mediante `Log.w` bajo la etiqueta `RESILIENCIA` sin bloquear la ejecución:

- **Adversario objetivo:** quien reempaqueta y redistribuye el APK firmado con otra clave; la medida **detecta** el cambio de firmante con un aviso local, pero no lo impide.
- **Tiempo medido por nosotros:** **4,6 s** para instalar y arrancar una compilación `debug` firmada con otra clave; apareció el aviso `FIRMA DISTINTA DE LA ESPERADA` y la app operó normalmente. No se ha cronometrado el parcheo del APK de publicación para silenciar también el aviso.
- **Estimación para alguien con práctica:** **10–20 minutos** (estimación) para decompilar con `apktool`/`jadx`, localizar las cadenas `RESILIENCIA` / `FIRMA DISTINTA DE LA ESPERADA` / huella en `classes.dex`, neutralizar la llamada y refirmar.
- **Consecuencia si la elude:** podría redistribuir un APK alterado sin que aparezca el aviso en logcat; aun así, una app con otra firma no puede actualizar sobre la original ni leer su sesión cifrada ni su clave de Keystore (aislamiento de firma/UID en Android).
- **Compromiso de `Log.w` en publicación:** llama a `Log.w` directamente para poder comprobar la medida en release; asumimos que expone la etiqueta `RESILIENCIA` y el texto de aviso (nunca datos de usuario ni la huella esperada en el mensaje de fallo).

### 4.4. Clave del grupo, custodia y trazabilidad

Los dos APK están firmados con la clave del Grupo D (`CN=JADE Salud Grupo D, O=UMA, C=ES`, esquema v2). Ni el `.jks` ni `claves.properties` figuran en Git ni en su historial.

- **Custodia (§6.1):** actualmente el almacén `.jks` y su contraseña se conservan únicamente en el equipo local de **Esteban Sánchez Gámez** (fuera del repositorio y sin compartir en el chat). Aún no se ha entregado copia cifrada a un segundo integrante ni configurado un gestor compartido, por lo que si Esteban no estuviera disponible hoy nadie más podría volver a firmar; queda asumido como riesgo operativo pendiente de cerrar mediante copia cifrada a un segundo custodio y gestor de contraseñas compartido.
- **Trazabilidad:** ambos APK corresponden al commit `33bec22` (`bloque-III`), registrado en `META-INF/version-control-info.textproto`.

### 4.5. Lista de verificación (sección 5 de P3.3)

| Punto | Estado | Justificación o riesgo asumido |
| --- | --- | --- |
| Firma con la clave del grupo | Verificado en los dos APK | `apksigner` verifica v2 con `CN=JADE Salud Grupo D`, SHA-256 `bf0a8ab0…cc03358d`. |
| Sin `android:debuggable` | Verificado en los dos APK | Atributo ausente en el manifiesto extraído de ambos APK. |
| Sin anclas de laboratorio en publicación | Verificado en publicación | `release` solo declara CA del sistema. `verificacion` añade la CA de laboratorio solo para `127.0.0.1`. |
| Componentes exportados | Verificado en los dos APK | Solo `MainActivity` (lanzador y enlace) y `ProfileInstallReceiver` (`DUMP`). Servicio Room y Startup no exportados. |
| Permisos justificados | Verificado en los dos APK | `INTERNET`, `USE_BIOMETRIC`, `USE_FINGERPRINT` (API 26–27) y permiso de firma AndroidX Core. `CAMERA` retirado. |
| Manifiesto fusionado revisado | Revisado | Revisados el manifiesto binario de ambos APK y `manifest-merger-release-report.txt`. |
| Intents y enlaces con datos anómalos | Probado en verificación | Probados por `adb`: válido con/sin sesión y tras salir, id inexistente, texto, negativo y desbordamiento (últimos 3 descartados); test en debug cubre válido sin sesión. |
| Reenvío de Intents | No aplica | Se extrae `id` y se navega internamente sin reenviar el Intent; se limpian extras. |
| `PendingIntent` inmutable y explícito | No aplica | La app no crea `PendingIntent`. |
| Copias de seguridad | Verificado en los dos APK | `allowBackup=false`, `backup_rules.xml` y `data_extraction_rules.xml` (`cloud-backup` y `device-transfer`) excluyen `sharedpref` y `database`. Sin prueba de restauración. |
| Registros sin datos sensibles | Verificado en verificación | Código confirmado (`Level.NONE` y `Registro.d`/`w` desactivados en release/verificación) y logcat completo revisado el 08-12-2026 en dos emuladores: Android 14 (`ana` y `luis`, 210 líneas del proceso y 46.750 del sistema) y Android 17 (`ana`, 109 líneas del proceso), con 0 apariciones de contraseña, token, `Authorization` ni datos de salud; solo `W/RESILIENCIA: Firma correcta`. |
| Pantallas sensibles en recientes | Verificado en verificación | `FLAG_SECURE` activo en listado y detalle; comprobado en `SaludApp-verificacion.apk` (Android 17, API 37) que la miniatura de AppSalud en recientes aparece completamente en negro (`recientes-verificacion-api37.png`). |
| Portapapeles y notificaciones | No aplica | La app no escribe en el portapapeles ni publica notificaciones. |
| Dependencias fijas e inventariadas | Verificado | `releaseRuntimeClasspath`: 19 entradas directas, 146 módulos resueltos (con BOM), 0 versiones dinámicas. |
| Reducción y reglas de conservación | Verificado en los dos APK | R8 activo, 1 DEX de 3.424 clases; 3 bloques de directivas justificados en §4.2 y `Resiliencia` sin `-keep`. |
| Resiliencia con límite y tiempo | Probado con debug | Solo avisa en logcat; 4,6 s en instalar/arrancar `debug` con otra firma (`FIRMA DISTINTA DE LA ESPERADA`); 10–20 min estimados para elusión; sin cronometrar parcheo del APK final. |

## 5. Riesgos asumidos

- **Caché SQLite legible:** `appbase.db` queda sin cifrado de aplicación para sostener el listado sin conexión; un atacante con acceso privado o `root` puede leerlo o inspeccionar restos en `-wal`/páginas libres tras cerrar sesión.
- **Sesión en memoria:** mientras el proceso siga vivo en segundo plano, la sesión permanece abierta sin pedir nueva huella.
- **Backend docente:** autorización incompleta por registro en `/api/elementos/{id}`, token predecible y ausencia de revocación al cerrar sesión.
- **Límites de R8 y `FLAG_SECURE`:** R8 deja legibles cadenas (rutas, dominios, etiqueta `RESILIENCIA`) y los nombres de `modelo.**`. `FLAG_SECURE` no se aplica en `PantallaLogin` ni evita fotos externas ni servicios de accesibilidad.
- **Canales externos y custodia:** el teclado forma parte del entorno del usuario; hasta crear la copia cifrada de respaldo y el gestor compartido, la clave de firma depende de un único custodio (Esteban).

## 6. Declaración de uso de herramientas de inteligencia artificial

El equipo se ha apoyado puntualmente en asistentes de inteligencia artificial (Claude y GPT) para tareas de apoyo en programación, comprobaciones, revisión técnica y redacción de la documentación (apartados de este documento, nota de puesta en marcha y memoria del bloque), siempre bajo la dirección, criterio y revisión final de los integrantes del grupo.
