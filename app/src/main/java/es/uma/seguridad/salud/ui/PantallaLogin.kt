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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import es.uma.seguridad.salud.modelo.*

@Composable
internal fun Marca() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Simbolo(Modifier.size(30.dp))
        Text("JADE Salud", fontSize = 21.sp, letterSpacing = (-.8).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Titulo(texto: String) {
    Text(texto, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp,
        letterSpacing = (-1).sp, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
internal fun Acceso(titulo: String, huella: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().fondoJade().imePadding()) {
        val alto = (maxHeight * .29f).coerceIn(108.dp, 280.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding()
            .padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Marca()
            Portada(huella, alto)
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 24.dp)) {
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
        colors = ButtonDefaults.buttonColors(disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = .76f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary)) {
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
