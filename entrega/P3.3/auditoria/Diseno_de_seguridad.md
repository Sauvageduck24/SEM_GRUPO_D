# Diseño de seguridad · JADE Salud

Grupo D del Supergrupo 1 · Seguridad en Entornos Móviles · P3.3

## 1. Aplicación y modelo de amenazas

SaludApp permite iniciar sesión, consultar registros de salud y abrir su detalle. Room mantiene una copia del listado para cuando falla la red. El backend usa datos ficticios.

Los activos son la contraseña, el token, el usuario y el historial de salud. Se considera a quien consigue los archivos del móvil, una app que envía Intents, alguien que controla la red y quien analiza o redistribuye el APK. El proceso de la app, Keystore y el backend son límites de confianza. Quedan fuera el control del sistema, el acceso físico al servidor y la ingeniería social. Un dispositivo comprometido puede observar datos mientras se usan.

## 2. Datos en reposo

Token y usuario se guardan juntos en el campo `datos` de `sesion.xml`. AES-GCM usa una clave de 256 bits de Android Keystore y un nonce nuevo por cifrado. BiometricPrompt autoriza cada operación con su CryptoObject. Si cambia la huella o la sesión no se puede recuperar, se pide el acceso de nuevo. Los campos antiguos en claro se eliminan al abrir la app. La contraseña del formulario queda en memoria.

Room conserva el listado por cuenta en SQLite. Cerrar sesión borra las filas de esa cuenta y la sesión local. Pueden quedar restos en SQLite y el servidor conserva el token. `allowBackup=false` deshabilita la copia normal. Las reglas antiguas y las de Android 12+ excluyen preferencias y bases de datos. En las nuevas se aplica también a la transferencia entre dispositivos.

## 3. Datos en tránsito

HTTP queda bloqueado, incluido loopback. Retrofit usa HTTPS y no sigue redirecciones. En publicación solo se admiten CA del sistema. Con backend configurado se exigen dos pines SHA-256 de la clave pública, actual y reserva, para el host exacto. El APK de publicación de esta entrega apunta a `appsalud.invalid`, porque el grupo no dispone de un servidor público configurado. La variante local de verificación usa `127.0.0.1:8443`, la CA docente y los dos pines. La CA de laboratorio queda fuera de publicación.

Para rotar se prueban ambas hojas y se publica la siguiente clave con antelación. El equipo de servidor comunica el cambio como mínimo 60 días antes. Se cambia al alcanzar el umbral acordado de versiones compatibles y se comprueban login, listado y detalle. Ante un fallo se recupera la hoja anterior si su clave sigue segura. Al vencer el pin, Android conserva la validación de la cadena y del host. Se pueden observar IP, tamaños y tiempos aunque el tráfico vaya cifrado.

## 4. Superficie y endurecimiento

MainActivity está exportada para el lanzador y el enlace. Solo acepta `appsegura://detalle/{id}` con un entero positivo y comprueba la sesión antes de abrir el detalle. El servidor decide el acceso al registro. Se retiró CAMERA porque la captura de informes sigue pendiente. USE_FINGERPRINT mantiene la compatibilidad con Android 8. ProfileInstallReceiver queda protegido por DUMP y el proveedor de inicialización es interno.

Se aplica FLAG_SECURE al listado y al detalle porque ambos contienen información de salud. Los registros de red de publicación quedan en NONE. R8 reduce y renombra el código. Las reglas del proyecto conservan firmas genéricas y anotaciones para Retrofit, modelos de la API y el constructor de Room. El mapa se guarda con los resultados internos de compilación.

Al arrancar se compara la huella SHA-256 del certificado con la esperada. Una firma distinta queda en logcat y la app sigue funcionando. La medida avisa de un cambio de firmante. Una persona que controle la app también puede modificar esa comprobación.

Se generó una clave local de firma para Grupo D. El almacén y sus credenciales se guardaron fuera del proyecto en el equipo de Esteban. Queda acordar con el equipo una copia cifrada accesible al suplente y un gestor de contraseñas compartido. La entrega se identifica con la etiqueta local `bloque-III` de la rama `feature/p33-endurecimiento`. Queda pendiente que otro integrante revise la puesta en marcha.

| Punto | Estado | Justificación |
| --- | --- | --- |
| Firma de publicación | Verificado | Clave local de Grupo D. |
| APK sin android:debuggable | Verificado | El atributo no aparece en el manifiesto release. |
| Sin CA docente en release | Verificado | La política empaquetada solo declara el almacén del sistema. |
| Componentes exportados | Verificado | MainActivity sirve al lanzador y al enlace. ProfileInstallReceiver exige DUMP. Room y Startup son internos. |
| Permisos justificados | Verificado | INTERNET para HTTPS. USE_BIOMETRIC y USE_FINGERPRINT para la huella y su compatibilidad desde Android 8. AndroidX Core añade un permiso de firma para receptores internos. |
| Manifiesto fusionado revisado | Verificado | Revisé el XML del APK y el informe de fusión. |
| Entradas y formatos anómalos | Probado | Se valida acción, esquema, host y ruta con entero positivo. La prueba de SaludApp cubre caso válido, sin sesión, ausente, texto, negativo y desbordamiento. |
| Reenvío de Intents externos | No aplica | Se extrae el ID y se crea una navegación interna. No se reenvía el Intent recibido. |
| PendingIntent explícito e inmutable | No aplica | El código de la app no crea PendingIntent. |
| Copias de seguridad | Verificado en APK | allowBackup=false. Se excluyen preferencias y bases de datos en reglas antiguas, nube y transferencia. Restauración sin probar. |
| Registros de publicación | Probado | Acceso, listado y detalle por TLS en verificación. Solo quedó el aviso de firma. |
| Datos en Recientes | Probado | La captura de SaludApp muestra la miniatura del detalle en negro. |
| Portapapeles y notificaciones | No aplica | La app no copia datos sensibles ni publica notificaciones. |
| Dependencias inventariadas | Verificado | Versiones de releaseRuntimeClasspath. El árbol incluye las transitivas. |
| Reducción y reglas de conservación | Verificado | R8 activo. Conservo atributos Retrofit, modelos de la API y constructor de Room. |
| Resiliencia y límite | Probado | La firma distinta produce un aviso. El proceso sigue. Instalar y arrancar debug de SaludApp tardó 4,6 s. La modificación del APK final no se cronometró. |


## 5. Riesgos asumidos

- La caché SQLite se mantiene legible para el listado sin red. Los datos se pueden leer dentro de un proceso comprometido.
- La huella protege la sesión persistida. Volver de segundo plano con el proceso vivo puede conservar la sesión abierta.
- El backend docente tiene autorización incompleta por registro. El testigo sigue siendo predecible y el cierre local no lo revoca.
- R8 deja visibles rutas, dominios y otros textos. FLAG_SECURE limita la imagen que expone Android y quedan una foto externa o un servicio de accesibilidad.
- La app no copia datos al portapapeles ni publica notificaciones con información de salud. El teclado sigue siendo parte del entorno del usuario.
