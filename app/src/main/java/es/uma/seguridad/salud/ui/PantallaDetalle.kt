package es.uma.seguridad.salud.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.*
import es.uma.seguridad.salud.modelo.*

@Composable
internal fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
internal fun Fallo(motivo: MotivoError, reintentar: () -> Unit) {
    Column(Modifier.padding(24.dp)) {
        Text(textoDeError(motivo), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = reintentar) { Text("Reintentar") }
    }
}

@Composable
fun PantallaDetalle(
    id: Int,
    estado: EstadoUi<RegistroSalud>,
    onCargar: (Int) -> Unit,
    onVolver: () -> Unit
) {
    LaunchedEffect(id) { onCargar(id) }
    Column(Modifier.fillMaxSize().fondoJade().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Box {
            TextButton(onClick = onVolver, modifier = Modifier.statusBarsPadding().padding(12.dp),
                colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("Volver", Modifier.padding(horizontal = 8.dp))
            }
        }
        when (estado) {
            EstadoUi.Reposo, EstadoUi.Cargando -> Cargando()
            is EstadoUi.Error -> Fallo(estado.motivo) { onCargar(id) }
            is EstadoUi.Exito -> if (estado.datos.id != id) Cargando() else {
                val dato = estado.datos
                val entrada = remember(id) { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(entrada, enter = fadeIn() + slideInVertically { it / 8 }) {
                    Column(Modifier.fillMaxWidth().padding(24.dp)) {
                        Box(Modifier.fillMaxWidth().padding(vertical=16.dp), contentAlignment=Alignment.Center) { Documento(dato, 104.dp) }
                        Spacer(Modifier.height(24.dp))
                        Text(fechaLarga(dato.fecha), color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Titulo(dato.titulo)
                        HorizontalDivider(Modifier.padding(vertical=24.dp))
                        Text(dato.contenido, fontSize=18.sp, lineHeight=29.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
