package es.uma.seguridad.salud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Claro = lightColorScheme(
    primary = Color(0xffcc0000), onPrimary = Color.White,
    background = Color(0xfff9f9fb), surface = Color(0xfff9f9fb),
    onSurface = Color(0xff19191d), onBackground = Color(0xff19191d),
    onSurfaceVariant = Color(0xff60616a), outline = Color(0xff888890),
    outlineVariant = Color(0xffe7e6eb), surfaceContainer = Color(0xffefedf0),
    surfaceContainerLowest = Color.White, primaryContainer = Color(0xffffdad7)
)
private val Oscuro = darkColorScheme(
    primary = Color(0xffff918b), onPrimary = Color(0xff450000),
    background = Color(0xff131316), surface = Color(0xff131316),
    onSurface = Color(0xfffafafa), onBackground = Color(0xfffafafa),
    onSurfaceVariant = Color(0xffc2bfc5), outline = Color(0xff928e94),
    outlineVariant = Color(0xff39383e), surfaceContainer = Color(0xff302f36),
    surfaceContainerLowest = Color(0xff222127), primaryContainer = Color(0xff652526)
)

@Composable
fun AppSaludTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Oscuro else Claro, typography = Typography) {
        Surface(content = content)
    }
}
