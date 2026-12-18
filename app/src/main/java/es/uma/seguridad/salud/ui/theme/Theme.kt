package es.uma.seguridad.salud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Claro = lightColorScheme(
    primary = Color(0xff00684f), onPrimary = Color.White,
    background = Color(0xfff9faf6), surface = Color(0xfff9faf6),
    onSurface = Color(0xff112e28), onBackground = Color(0xff112e28),
    onSurfaceVariant = Color(0xff526860), outline = Color(0xff748880),
    outlineVariant = Color(0xffd9e3dc), surfaceContainer = Color(0xffeaf0eb),
    surfaceContainerLowest = Color.White, primaryContainer = Color(0xffccf2df)
)
private val Oscuro = darkColorScheme(
    primary = Color(0xff89e4be), onPrimary = Color(0xff00382c),
    background = Color(0xff0d1d19), surface = Color(0xff0d1d19),
    onSurface = Color(0xffeff8f2), onBackground = Color(0xffeff8f2),
    onSurfaceVariant = Color(0xffb3c9bf), outline = Color(0xff82988e),
    outlineVariant = Color(0xff354b43), surfaceContainer = Color(0xff1f352e),
    surfaceContainerLowest = Color(0xff162a24), primaryContainer = Color(0xff214f40)
)

@Composable
fun AppSaludTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Oscuro else Claro, typography = Typography) {
        Surface(content = content)
    }
}
