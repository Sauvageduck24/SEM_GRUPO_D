package es.uma.seguridad.salud.datos

import android.util.Log
import es.uma.seguridad.salud.BuildConfig

object Registro {

    fun d(etiqueta: String, mensaje: String) {
        if (BuildConfig.DEBUG) Log.d(etiqueta, mensaje)
    }

    fun w(etiqueta: String, mensaje: String) {
        if (BuildConfig.DEBUG) Log.w(etiqueta, mensaje)
    }

        fun error(etiqueta: String, mensaje: String) {
        Log.e(etiqueta, mensaje)
    }
}
