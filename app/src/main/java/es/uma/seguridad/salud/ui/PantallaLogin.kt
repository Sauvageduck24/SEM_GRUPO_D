package es.uma.seguridad.salud.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import es.uma.seguridad.salud.modelo.*

@Composable
internal fun tintaPaisaje() =
    if (MaterialTheme.colorScheme.surface.luminance() < .4f) Color.White else Color(0xff073c34)

@Composable
internal fun Marca() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tinta = tintaPaisaje()
        Canvas(Modifier.size(28.dp)) {
            repeat(4) { i ->
                rotate(90f*i) {
                    drawRoundRect(tinta,size = size*.46f,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width*.17f))
                }
            }
        }
        Text("JADE Salud", fontSize = 19.sp, letterSpacing = (-.6).sp,
            fontWeight = FontWeight.SemiBold, color = tinta)
    }
}

@Composable
internal fun Titulo(texto: String) {
    Text(texto, fontFamily = FontFamily.Serif, fontSize = 36.sp, lineHeight = 42.sp,
        letterSpacing = (-1).sp, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
internal fun Acceso(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val alto = (maxHeight * .36f).coerceIn(164.dp, 360.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Paisaje(alto)
                Box(Modifier.statusBarsPadding().padding(24.dp)) { Marca() }
            }
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp)) {
                Titulo(titulo)
                Spacer(Modifier.height(20.dp))
                contenido()
            }
        }
    }
}

@Composable
internal fun Principal(texto: String, activo: Boolean = true, accion: () -> Unit) {
    Button(onClick = accion, enabled = activo, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        colors = ButtonDefaults.buttonColors(disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
        Text(texto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PantallaLogin(estado: EstadoUi<RespuestaLogin>, onEntrar: (String, String) -> Unit) {
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val foco = LocalFocusManager.current
    val ocupado = estado is EstadoUi.Cargando
    val activo = usuario.isNotBlank() && clave.isNotBlank() && !ocupado
    val entrar = {
        if (activo) {
            foco.clearFocus()
            visible = false
            onEntrar(usuario.trim(), clave)
        }
    }
    Acceso("Inicia sesión") {
        OutlinedTextField(usuario, { usuario = it }, Modifier.fillMaxWidth(), enabled = !ocupado,
            label = { Text("Usuario") }, singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onNext = { foco.moveFocus(FocusDirection.Down) }))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(clave, { clave = it }, Modifier.fillMaxWidth(), enabled = !ocupado,
            label = { Text("Contraseña") }, singleLine = true, shape = RoundedCornerShape(16.dp),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { entrar() }),
            trailingIcon = {
                TextButton(onClick = { visible = !visible }, enabled = !ocupado) {
                    Text(if (visible) "Ocultar" else "Mostrar")
                }
            })
        if (estado is EstadoUi.Error) Text(textoDeError(estado.motivo),
            Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(28.dp))
        Principal(if (ocupado) "Entrando…" else "Entrar", activo, entrar)
    }
}

internal fun textoDeError(motivo: MotivoError): String = when (motivo) {
    MotivoError.SinConexion -> "No se ha podido conectar. Inténtalo de nuevo."
    MotivoError.CredencialesNoValidas -> "Usuario o contraseña incorrectos."
    MotivoError.SesionCaducada -> "La sesión ha caducado. Vuelve a entrar."
    MotivoError.Desconocido -> "Ha ocurrido un error. Inténtalo de nuevo."
}
