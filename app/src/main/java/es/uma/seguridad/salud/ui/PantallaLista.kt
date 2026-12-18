package es.uma.seguridad.salud.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import es.uma.seguridad.salud.modelo.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formato = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' uuuu", Locale.forLanguageTag("es"))
internal fun fechaLarga(fecha: String) = runCatching { LocalDate.parse(fecha).format(formato) }.getOrDefault(fecha)

private enum class Tipo(val filtro: String, val tinta: Color) {
    Consulta("Consultas", Color(0xff16735e)),
    Informe("Informes", Color(0xff5953a4)),
    Antecedente("Antecedentes", Color(0xffac5b2a)),
    Otro("Otros", Color(0xff435f75))
}

private fun RegistroSalud.tipo() = Tipo.entries.firstOrNull { titulo.startsWith(it.name, true) } ?: Tipo.Otro

@Composable
internal fun Documento(dato: RegistroSalud, ancho: Dp) {
    val tinta = dato.tipo().tinta
    Canvas(Modifier.width(ancho).aspectRatio(.8f)) {
        scale(size.width/48, size.height/60, Offset.Zero) {
            drawRoundRect(tinta.copy(alpha=.22f), Offset(1f,2f), Size(47f,58f), CornerRadius(6f))
            drawRoundRect(Color.White, size=Size(46f,58f), cornerRadius=CornerRadius(6f))
            drawRoundRect(tinta.copy(alpha=.3f), size=Size(46f,58f), cornerRadius=CornerRadius(6f), style=Stroke(1f))
            drawLine(tinta,Offset(8f,14f),Offset(18f,14f),3.5f)
            drawLine(tinta,Offset(13f,9f),Offset(13f,19f),3.5f)
            drawLine(tinta,Offset(25f,14f),Offset(38f,14f),2f)
            repeat(4) {
                val y = 27f+it*6
                drawLine(tinta.copy(alpha=.32f), Offset(8f,y),Offset(if (it==3) 24f else 38f,y),2f)
            }
        }
    }
}

@Composable
fun PantallaLista(
    estado: EstadoUi<List<RegistroSalud>>,
    onRecargar: () -> Unit,
    onSalir: () -> Unit,
    onAbrir: (Int) -> Unit
) {
    LaunchedEffect(Unit) { if (estado is EstadoUi.Reposo) onRecargar() }
    var salir by remember { mutableStateOf(false) }
    var busqueda by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf<Tipo?>(null) }
    if (salir) AlertDialog(onDismissRequest = { salir = false },
        title = { Text("¿Cerrar sesión?") },
        confirmButton = { TextButton(onClick = onSalir) { Text("Cerrar sesión") } },
        dismissButton = { TextButton(onClick = { salir = false }) { Text("Cancelar") } })
    val registros = (estado as? EstadoUi.Exito)?.datos.orEmpty()
    val tipos = remember(registros) { registros.map { it.tipo() }.distinct() }
    val actual = filtro?.takeIf { it in tipos }
    val resultados = remember(registros, busqueda, actual) {
        val texto = busqueda.trim()
        registros.filter {
            (actual == null || it.tipo() == actual) &&
                (it.titulo.contains(texto,true) || it.contenido.contains(texto,true) ||
                    fechaLarga(it.fecha).contains(texto,true))
        }.sortedByDescending { it.fecha }
    }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box {
                Paisaje(168.dp)
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=24.dp,end=12.dp,top=8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Marca()
                    TextButton(onClick = { salir = true }) { Text("Salir", color = tintaPaisaje()) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(start=24.dp,end=12.dp,top=20.dp,bottom=12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Titulo("Mi historial") }
                IconButton(onClick = onRecargar, enabled = estado !is EstadoUi.Cargando) {
                    val tinta = MaterialTheme.colorScheme.primary
                    Canvas(Modifier.size(24.dp).semantics { contentDescription = "Recargar" }) {
                        scale(size.width/24, size.height/24, Offset.Zero) {
                            drawArc(tinta, -30f, 308f, false, Offset(3f,3f), Size(18f,18f),style=Stroke(2f,cap=StrokeCap.Round))
                            drawPath(Path().apply { moveTo(15f,7f); lineTo(21f,7f); lineTo(21f,1f) },
                                tinta,style=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
                        }
                    }
                }
            }
        }
        when (estado) {
            EstadoUi.Cargando, EstadoUi.Reposo -> item { Cargando() }
            is EstadoUi.Error -> item { Fallo(estado.motivo, onRecargar) }
            is EstadoUi.Exito -> {
                if (registros.isEmpty()) {
                    item { Text("Todavía no tienes registros.", Modifier.padding(24.dp)) }
                } else {
                    item {
                        Column(Modifier.padding(horizontal = 24.dp)) {
                            OutlinedTextField(busqueda, { busqueda = it }, Modifier.fillMaxWidth(),
                                placeholder = { Text("Buscar en el historial") }, singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                leadingIcon = {
                                    val tinta = MaterialTheme.colorScheme.onSurfaceVariant
                                    Canvas(Modifier.size(20.dp)) {
                                        drawCircle(tinta,size.width*.34f,center=size.center*.8f,style=Stroke(2.dp.toPx()))
                                        drawLine(tinta,size.center*1.3f,size.center*1.86f,2.dp.toPx(),StrokeCap.Round)
                                    }
                                },
                                trailingIcon = if (busqueda.isEmpty()) null else {
                                    { TextButton(onClick = { busqueda = "" }) { Text("Borrar") } }
                                })
                            if (tipos.size > 1) FlowRow(Modifier.fillMaxWidth().padding(vertical=12.dp),
                                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                for (tipo in listOf(null) + tipos) {
                                    val elegido = actual == tipo
                                    val fondo by animateColorAsState(if (elegido) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer)
                                    Surface(selected = elegido, onClick = { filtro = tipo },
                                        shape = RoundedCornerShape(50), color = fondo,
                                        contentColor = if (elegido) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant) {
                                        Text(tipo?.filtro ?: "Todos", Modifier.padding(horizontal=10.dp, vertical=8.dp),
                                            fontSize=13.sp, lineHeight=18.sp, fontWeight=FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                    if (resultados.isEmpty()) item {
                        Text("No hay registros que coincidan.", Modifier.padding(24.dp))
                    }
                    items(resultados, key = { it.id }) { dato ->
                        Row(Modifier.animateItem().fillMaxWidth().clickable { onAbrir(dato.id) }
                            .padding(horizontal=24.dp, vertical=20.dp),
                            verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            Documento(dato, 48.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(fechaLarga(dato.fecha), color=MaterialTheme.colorScheme.primary, fontSize=13.sp)
                                Text(dato.titulo, fontSize=18.sp, fontWeight=FontWeight.SemiBold)
                                Text(dato.contenido, color=MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines=2, overflow=TextOverflow.Ellipsis, style=MaterialTheme.typography.bodyMedium)
                            }
                            val tinta = MaterialTheme.colorScheme.outline
                            Canvas(Modifier.size(16.dp)) {
                                drawPath(Path().apply { moveTo(center.x*.6f,0f); lineTo(center.x*1.6f,center.y)
                                    lineTo(center.x*.6f,size.height) },tinta,style=Stroke(1.6.dp.toPx()))
                            }
                        }
                        HorizontalDivider(Modifier.padding(horizontal=24.dp))
                    }
                }
            }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}
