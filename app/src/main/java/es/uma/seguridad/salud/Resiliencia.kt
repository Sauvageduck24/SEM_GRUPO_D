package es.uma.seguridad.salud

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest

object Resiliencia {

    private const val ETIQUETA = "RESILIENCIA"

        private const val FIRMA_ESPERADA = "bf0a8ab0e812ec864aeb520adbdfee3d75e7b210817292b5c4574478cc03358d"

    fun comprobar(contexto: Context) {
        val actual = resumenDeLaFirma(contexto)

        if (actual == null) {
            Log.w(ETIQUETA, "No se ha podido leer la firma del artefacto")
            return
        }

        if (actual.equals(FIRMA_ESPERADA, ignoreCase = true)) {
            Log.w(ETIQUETA, "Firma correcta")
        } else {
            Log.w(ETIQUETA, "FIRMA DISTINTA DE LA ESPERADA")
        }
    }

    private fun resumenDeLaFirma(contexto: Context): String? = try {
        val gestor = contexto.packageManager
        val paquete = contexto.packageName

        val firmas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = gestor.getPackageInfo(
                paquete, PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            gestor.getPackageInfo(paquete, PackageManager.GET_SIGNATURES).signatures
        }

        firmas?.singleOrNull()?.let { firma ->
            MessageDigest.getInstance("SHA-256")
                .digest(firma.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }
    } catch (e: Exception) {
        Log.w(ETIQUETA, "Error al leer la firma: ${e.javaClass.simpleName}")
        null
    }
}
