# Puesta en marcha · JADE Salud

P3.3 · Etiqueta `bloque-III` · Commit `33bec22f0724`.

Si PowerShell no encuentra ADB, carga la ruta habitual del SDK.

```powershell
$env:Path = "$env:LOCALAPPDATA\Android\Sdk\platform-tools;$env:Path"
```

1. Abre un emulador Android con bloqueo de pantalla y una huella registrada. Comprueba que `adb devices` muestra el dispositivo.
2. En esta carpeta, arranca el backend con Python 3.

```powershell
$env:PUERTO = "8443"
$env:CERT = (Resolve-Path .\backend\cert.pem).Path
$env:CLAVE = (Resolve-Path .\backend\clave.pem).Path
python .\backend\backend_salud.py .\backend\servidor.py
```

3. En otro terminal, ejecuta `adb reverse tcp:8443 tcp:8443` y `adb install -r SaludApp-verificacion.apk`. Abre SaludApp. En un emulador, `adb emu finger touch 1` simula la huella 1 durante el diálogo.
4. Entra con `ana` y `Practica2024`. Confirma la huella. Pulsa Recargar y abre «Consulta de prueba» en el listado. La cuenta `luis` usa la misma contraseña de prueba.

La variante de verificación espera `https://127.0.0.1:8443/`. Usa la hoja de laboratorio incluida, con el SAN y la clave pública ya anclados. La clave TLS incluida es la de esa hoja de prueba. Se usa solo con los datos ficticios del backend local.

`SaludApp-release.apk` es el artefacto de publicación. Instálalo con `adb install -r SaludApp-release.apk` y ábrelo con `adb shell am start -n es.uma.seguridad.salud/.MainActivity`. Usa las CA de Android y apunta a `https://appsalud.invalid/`. Para consultar los datos ficticios se usa el APK de verificación del paso 3.

SHA-256 de SaludApp-release.apk
`36e8815d9afc0a91fb584cbc97dae9f56526b29217ac9e5b7f65dd20792a3c77`

SHA-256 de SaludApp-verificacion.apk
`06f896a844fa388cd1ac0ea13188e42f70ef618e890ab25aec48afedff5ad26a`


Para terminar, detén Python con Ctrl+C y ejecuta `adb reverse --remove tcp:8443`.

La guía se comprobó en el emulador durante esta práctica. Queda pendiente la prueba por otra persona.
