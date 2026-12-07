package es.uma.seguridad.salud.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun VentanaSegura() {
    val contexto = LocalContext.current
    DisposableEffect(Unit) {
        val ventana = contexto.actividad()?.window
        ventana?.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        // Al salir de la pantalla se quita, para que el resto de la
        // aplicacion siga permitiendo capturas.
        onDispose {
            ventana?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private fun Context.actividad(): Activity? {
    var actual = this
    while (actual is ContextWrapper) {
        if (actual is Activity) return actual
        actual = actual.baseContext
    }
    return null
}
