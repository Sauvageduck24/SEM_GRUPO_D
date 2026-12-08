# Puesta en marcha · JADE Salud

P3.3 · Etiqueta `bloque-III` · Commit `33bec22f0724`

El paquete trae dos APK firmados con la clave del grupo. `SaludApp-verificacion.apk` es el que permite entrar con las cuentas de prueba, y `SaludApp-release.apk` es el artefacto de publicación, que solo llega a la pantalla de acceso porque apunta a `https://appsalud.invalid/`.

1. Abre un emulador Android 8.0 o superior con bloqueo de pantalla y una huella registrada y comprueba que `adb devices` lo muestra. Si PowerShell no encuentra ADB, ejecuta `$env:Path = "$env:LOCALAPPDATA\Android\Sdk\platform-tools;$env:Path"`.
2. Desde la carpeta del paquete, arranca el backend con Python 3.

```powershell
# Windows (PowerShell)
$env:PUERTO = "8443"
$env:CERT = (Resolve-Path .\backend\cert.pem).Path
$env:CLAVE = (Resolve-Path .\backend\clave.pem).Path
python .\backend\backend_salud.py .\backend\servidor.py
```

```sh
# macOS y Linux
export PUERTO=8443 CERT=backend/cert.pem CLAVE=backend/clave.pem
python3 backend/backend_salud.py backend/servidor.py
```

3. En otro terminal, ejecuta `adb reverse tcp:8443 tcp:8443`, `adb install -r SaludApp-verificacion.apk` y `adb shell am start -n es.uma.seguridad.salud.verificacion/es.uma.seguridad.salud.MainActivity`, porque los dos APK aparecen en el lanzador como AppSalud.
4. Entra con `ana` y `Practica2024` y pulsa Entrar. En la pantalla “Proteger tu sesión” pulsa Confirmar y, cuando salga el diálogo de huella, toca el sensor o ejecuta `adb emu finger touch 1` en el emulador. En “Mis registros de salud” pulsa Recargar y abre “Consulta de prueba”, y si quieres probar la otra cuenta, `luis` usa la misma contraseña y ve “Informe de prueba”.

La variante de verificación espera `https://127.0.0.1:8443/` y ancla la clave pública de `backend/cert.pem` (emitido por `backend/ca.pem` con `127.0.0.1` en el SAN, hoja válida hasta el **26-02-2029**; `<pin-set>` válido hasta el **31-12-2028**). Un certificado nuevo solo pasaría el anclaje si su clave pública coincide con uno de los dos pines (el de `backend/clave.pem` o el de reserva) y además lo firma la CA del laboratorio, cuya clave privada no va en el paquete, así que hay que usar la hoja incluida. La clave TLS es de laboratorio y solo sirve para estos datos ficticios.

Para el APK de publicación, ejecuta `adb install -r SaludApp-release.apk` y `adb shell am start -n es.uma.seguridad.salud/.MainActivity`. Usa las CA de Android y no conecta con el backend local.

**SHA-256 de `SaludApp-release.apk`:** `36e8815d9afc0a91fb584cbc97dae9f56526b29217ac9e5b7f65dd20792a3c77`

**SHA-256 de `SaludApp-verificacion.apk`:** `06f896a844fa388cd1ac0ea13188e42f70ef618e890ab25aec48afedff5ad26a`

Para terminar, detén Python con Ctrl+C y ejecuta `adb reverse --remove tcp:8443`.

*Comprobación independiente:* el 08-12-2026 otro integrante del grupo distinto de quien redactó la guía (Ángel Gallego Güeto) siguió estos pasos desde cero en Linux sobre un emulador Android 17 (API 37) recién reiniciado con bloqueo y huella: arrancó el backend del paquete (`200` por HTTPS con `backend/ca.pem`), completó en `SaludApp-verificacion.apk` el acceso con `ana`, Confirmar + huella, Recargar, detalle 2, captura de recientes en negro y Salida (logcat completo del proceso sin datos sensibles, solo `W/RESILIENCIA: Firma correcta`), y verificó el arranque de `SaludApp-release.apk` hasta Acceso con `W/RESILIENCIA: Firma correcta`.
