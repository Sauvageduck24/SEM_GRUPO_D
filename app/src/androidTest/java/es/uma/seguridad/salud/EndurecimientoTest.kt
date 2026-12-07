package es.uma.seguridad.salud

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EndurecimientoTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Suppress("DEPRECATION")
    fun camaraYBackupFueraDelManifiesto() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(Manifest.permission.CAMERA in info.requestedPermissions.orEmpty())
        assertFalse((app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0)
    }

    @Test
    fun enlaceValidoSinSesionMantieneElAcceso() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("appsegura://detalle/2"), activity, MainActivity::class.java)
            )
        }
        compose.onNodeWithText("Entrar").assertExists()
        compose.onNodeWithText("Registro de salud 2").assertDoesNotExist()
    }
}
