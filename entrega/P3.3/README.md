# Entrega P3.3 · JADE Salud

- [Publicación](auditoria/SaludApp-release.apk). APK firmado y reducido, que sirve para comprobar el arranque y el manifiesto. Usa las CA de Android y apunta a `appsalud.invalid`, así que no inicia sesión sin un servidor HTTPS configurado.
- [Verificación](auditoria/SaludApp-verificacion.apk). APK firmado y reducido para probar el acceso, el listado y el detalle con el backend local siguiendo la [guía de puesta en marcha](auditoria/Puesta_en_marcha.pdf). El certificado y la clave TLS incluidos son exclusivamente de laboratorio para los datos ficticios (no se incluye la clave privada de la CA).
- [Memoria del Bloque III](Memoria_Bloque_3.pdf) (fuente en [`docs/MEMORIA_BLOQUE_3.md`](../../docs/MEMORIA_BLOQUE_3.md)). Documento para el profesor que reúne el trabajo grupal consolidado de P3.1, P3.2 y P3.3 y la declaración de uso de IA.

El [ZIP de auditoría](P3.3_auditoria.zip) tiene los dos APK, el backend, el [diseño de seguridad](auditoria/Diseno_de_seguridad.pdf) y la guía. El paquete del profesor, con el proyecto completo y la memoria del Bloque III, no se publica en el repositorio porque el enunciado reserva el código al profesor, y se genera con `git archive` desde la etiqueta para conservar los finales de línea y el permiso de ejecución de `gradlew`. La versión anterior de ese paquete sigue en el historial de `main`, y como el repositorio es público, qué hacer con ese acceso y con el del código lo tiene que decidir el grupo o el profesor.

Los dos APK se construyeron desde el commit `33bec22`, etiquetado como `bloque-III`. Las comprobaciones de la revisión del 08-12-2026 están en [evidencias/revision-2026-12-08](evidencias/revision-2026-12-08).

Los PDF se regeneran con `python herramientas/generar_pdf.py <navegador Chromium> auditoria/*.md`, que necesita `markdown` y `pikepdf`.
