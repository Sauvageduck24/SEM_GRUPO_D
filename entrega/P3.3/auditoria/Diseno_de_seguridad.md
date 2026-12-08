# Diseño de seguridad · JADE Salud

Grupo D del Supergrupo 1 · Seguridad en Entornos Móviles · P3.3

## 1. Aplicación y modelo de amenazas

SaludApp permite iniciar sesión, consultar registros de salud y abrir su detalle, y guarda en Room una copia del listado para cuando falla la red, siempre con los datos ficticios del backend.

Los activos son la contraseña, el token, el usuario y el historial de salud, y como adversarios consideramos a quien consigue los archivos del móvil, a una app que envía Intents, a quien controla la red y a quien analiza o redistribuye el APK. El proceso de la app, Keystore y el backend son los límites de confianza, mientras que dejamos fuera el control total del sistema, el acceso físico al servidor y la ingeniería social, porque un dispositivo comprometido puede observar los datos mientras se usan.

## 2. Datos en reposo

El token y el usuario se guardan juntos en el campo `datos` de `sesion.xml`, cifrados con AES-GCM, una clave de 256 bits de Android Keystore y un nonce nuevo en cada cifrado, y BiometricPrompt autoriza cada operación con su CryptoObject, así que si cambia la huella o la sesión no se puede recuperar la app vuelve a pedir el acceso. Al abrir la app se eliminan los campos antiguos en claro y la contraseña del formulario solo queda en memoria.

Room conserva en SQLite el listado de cada cuenta y cerrar sesión borra las filas de esa cuenta y la sesión local, aunque pueden quedar restos en el archivo de SQLite y el servidor sigue aceptando el token. `allowBackup=false` deshabilita la copia normal, y tanto las reglas antiguas como las de Android 12 o superior excluyen preferencias y bases de datos, en las nuevas también para la transferencia entre dispositivos.

## 3. Datos en tránsito

HTTP queda bloqueado, incluido loopback, y Retrofit usa HTTPS sin seguir redirecciones, mientras que en publicación solo se admiten las CA del sistema y, cuando se compila con un backend configurado, se exigen para ese host exacto dos pines SHA-256 de clave pública, el actual y uno de reserva.

El APK de publicación de esta entrega apunta a `appsalud.invalid` porque el grupo no tiene un servidor público, así que para usar la app con datos entregamos también la variante de verificación, que apunta a `https://127.0.0.1:8443/`, confía solo para ese host en la CA del laboratorio y exige el pin de la hoja incluida o el de reserva hasta el 31-12-2028. La CA del laboratorio no está en el APK de publicación.

La rotación es un procedimiento previsto que todavía no hemos ejecutado, en el que se probarían antes las dos hojas y se publicaría la clave siguiente con antelación, de modo que el equipo de servidor avise del cambio con al menos 60 días y solo se cambie al alcanzar un umbral de versiones compatibles que aún no hemos fijado, comprobando después acceso, listado y detalle. En la verificación de P3.2 del 23-11-2026 comprobamos con una compilación de verificación anterior, con sus propios pines de prueba (APK con SHA-256 `aee7a711…bc3fbaa1df`), que se aceptaban la hoja actual y la de reserva y se rechazaba una tercera clave de la misma CA, y si una rotación fallara se volvería a la hoja anterior mientras su clave siga siendo segura, y cuando vence el pin Android sigue validando la cadena y el nombre del host, aunque con el tráfico cifrado se siguen viendo la IP, los tamaños y los tiempos.

## 4. Superficie y endurecimiento

MainActivity está exportada para el lanzador y para el enlace `appsegura://detalle/{id}`, que solo se acepta con un entero positivo y después de comprobar que hay sesión, aunque quien decide si el registro se puede leer es el servidor. Hemos retirado CAMERA porque la captura de informes sigue pendiente, USE_FINGERPRINT se mantiene por compatibilidad con Android 8, ProfileInstallReceiver queda protegido por DUMP y el proveedor de inicialización no está exportado.

FLAG_SECURE se aplica al listado y al detalle porque los dos muestran información de salud, los registros de red de publicación están en NONE y R8 reduce y renombra el código. Las reglas del proyecto conservan firmas genéricas y anotaciones para Retrofit, los modelos de la API y el constructor de Room, y el mapa de R8 se queda en los resultados internos de compilación.

Como medida de resiliencia, al arrancar la app compara la huella SHA-256 de su certificado de firma con la del grupo y, si no coincide, escribe “FIRMA DISTINTA DE LA ESPERADA” en logcat con la etiqueta RESILIENCIA y sigue funcionando, porque solo avisa de un cambio de firmante y ese aviso se queda en el propio dispositivo. Medimos 4,6 s para instalar y arrancar una compilación debug de SaludApp firmada con otra clave, en cuyo logcat apareció el aviso, así que ese tiempo es lo que cuesta poner en marcha una copia con otro firmante y no lo que cuesta eludir la medida en el APK entregado, que no hemos cronometrado, y como la comprobación no bloquea nada, una copia firmada con otra clave ya funciona sin tocarla, y para que tampoco aparezca el aviso habría que modificar o quitar la comprobación del código.

Generamos una clave de firma propia del Grupo D, y el almacén y sus credenciales están fuera del repositorio, en el equipo de Esteban, pero todavía no hemos acordado una copia cifrada del almacén accesible a otro integrante ni un gestor de contraseñas compartido para la contraseña, así que mientras no lo hagamos, si Esteban no está, nadie más puede volver a firmar. El estado entregado es el commit `33bec22`, con la etiqueta `bloque-III` publicada en el repositorio del grupo, y los dos APK registran ese mismo commit en sus metadatos de control de versiones.

La tabla indica en qué APK se comprobó cada punto, porque el de publicación y el de verificación comparten el código pero no la configuración de red.

| Punto | Estado | Justificación o riesgo asumido |
| --- | --- | --- |
| Firma con la clave del grupo | Verificado en los dos APK | apksigner verifica el esquema v2 con el certificado CN=JADE Salud Grupo D, SHA-256 `bf0a8ab0…cc03358d`. |
| Sin android:debuggable | Verificado en los dos APK | El atributo no aparece en el manifiesto extraído de cada APK. |
| Sin anclas de laboratorio en publicación | Verificado en publicación | Su política solo declara las CA del sistema. La de verificación incluye a propósito la CA del laboratorio para 127.0.0.1. |
| Componentes exportados | Verificado en los dos APK | MainActivity para el lanzador y el enlace y ProfileInstallReceiver con DUMP. El servicio de Room y el proveedor de Startup no están exportados. |
| Permisos justificados | Verificado en los dos APK | INTERNET para HTTPS, USE_BIOMETRIC y USE_FINGERPRINT para la huella desde Android 8 y el permiso de firma que añade AndroidX Core a sus receptores internos. |
| Manifiesto fusionado revisado | Revisado | Hemos revisado el manifiesto de cada APK y el informe de fusión de publicación. |
| Intents y enlaces con datos anómalos | Probado en verificación | Con adb probamos el enlace válido con sesión, sin sesión y tras cerrarla, un id inexistente, texto, negativo y desbordamiento, y los tres últimos se descartan. La prueba instrumentada de debug cubre el enlace válido sin sesión. |
| Reenvío de Intents | No aplica | Se extrae el id y se navega dentro de la app sin reenviar el Intent recibido. |
| PendingIntent inmutable y explícito | No aplica | El código de la app no crea PendingIntent. |
| Copias de seguridad | Verificado en los dos APK | allowBackup=false y reglas antiguas y nuevas que excluyen preferencias y bases de datos. No hemos probado una restauración. |
| Registros sin datos sensibles | Evidencia parcial | El recorrido de acceso, listado y detalle se hizo con verificación y el extracto de logcat guardado solo contiene la línea RESILIENCIA “Firma correcta”, sin constar el filtro usado, así que falta revisar el logcat completo durante un recorrido. En publicación solo se observó el arranque sin sesión. |
| Pantallas sensibles en recientes | Probado | La miniatura de AppSalud en recientes sale en negro. La captura no indica la variante. |
| Portapapeles y notificaciones | No aplica | La app no copia datos ni publica notificaciones. |
| Dependencias fijas e inventariadas | Verificado | Inventario de releaseRuntimeClasspath con las transitivas. El catálogo de versiones no usa rangos dinámicos. |
| Reducción y reglas de conservación | Verificado en los dos APK | R8 activo, un DEX de 3.424 clases en cada APK. Cada regla conservada tiene su motivo en el apartado anterior. |
| Resiliencia con límite y tiempo | Probado con debug | Solo avisa en logcat y la app sigue. Instalar y arrancar debug firmada con otra clave tardó 4,6 s y su logcat mostró “FIRMA DISTINTA DE LA ESPERADA”. Eludirla en el APK final no se cronometró. |

## 5. Riesgos asumidos

- La caché SQLite se mantiene legible para el listado sin red, así que sus datos se pueden leer desde un proceso comprometido.
- La huella protege la sesión guardada, pero al volver de segundo plano con el proceso vivo la sesión puede seguir abierta.
- El backend docente tiene una autorización incompleta por registro, el token es predecible y el cierre de sesión local no lo revoca.
- R8 deja a la vista rutas, dominios y otros textos, y FLAG_SECURE limita la imagen que expone Android pero no una foto de la pantalla ni un servicio de accesibilidad.
- La app no copia datos al portapapeles ni publica notificaciones con información de salud, aunque el teclado sigue siendo parte del entorno del usuario.
