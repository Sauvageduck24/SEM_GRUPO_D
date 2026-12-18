package es.uma.seguridad.salud.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp

@Composable
internal fun Modifier.fondoJade(): Modifier {
    val fondo = MaterialTheme.colorScheme.surface
    val oscuro = fondo.luminance() < .4f
    return background(Brush.verticalGradient(0f to Color(if (oscuro) 0xff462029 else 0xffffd6d3),
        .28f to fondo, 1f to fondo))
}

private fun DrawScope.corazon(color: Color) {
    drawPath(Path().apply {
        moveTo(12f,22f)
        cubicTo(9f,19f,1f,14f,1f,8f)
        cubicTo(1f,2f,8f,0f,12f,5f)
        cubicTo(16f,0f,23f,2f,23f,8f)
        cubicTo(23f,14f,15f,19f,12f,22f)
    },color)
}

@Composable
internal fun Simbolo(modifier: Modifier) {
    val rojo = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        scale(size.width/24,size.height/24,Offset.Zero) {
            corazon(rojo)
            drawPath(Path().apply {
                moveTo(2f,11f); lineTo(8f,11f); lineTo(10f,7f); lineTo(13f,15f)
                lineTo(15f,11f); lineTo(22f,11f)
            },Color.White,style=Stroke(1.7f,join=StrokeJoin.Round))
        }
    }
}

private fun DrawScope.hoja(tinta: Color) {
    val esquina = CornerRadius(8f)
    drawRoundRect(Color(0x16000000), Offset(1f,3f),Size(80f,100f),esquina)
    drawRoundRect(Brush.verticalGradient(listOf(Color.White,Color(0xfff3f2f5)),0f,100f),
        size=Size(80f,100f),cornerRadius=esquina)
    drawRoundRect(Color(0x21000000),size=Size(80f,100f),cornerRadius=esquina,style=Stroke(1f))
    translate(9f,9f) { scale(.65f,.65f,Offset.Zero) { corazon(tinta) } }
    drawLine(tinta,Offset(32f,17f),Offset(66f,17f),4f,StrokeCap.Round)
    repeat(4) { i ->
        val y = 33f+i*7
        drawLine(Color(0xffcdccd2),Offset(12f,y),Offset(if(i==3) 53f else 68f,y),2f)
    }
    repeat(7) { i ->
        val h = listOf(10,15,8,19,12,16,24)[i]
        drawRoundRect(tinta.copy(alpha=.45f+i*.08f),Offset(12f+i*8,86f-h),Size(5f,h.toFloat()),CornerRadius(2f))
    }
}

@Composable
internal fun Documento(dato: es.uma.seguridad.salud.modelo.RegistroSalud, ancho: Dp) {
    val color = dato.tipo().tinta
    Canvas(Modifier.width(ancho).aspectRatio(.84f)) {
        scale(size.width/88,size.height/106,Offset.Zero) {
            translate(4f,2f) {
                rotate(-6f,Offset(40f,50f)) { hoja(Color.LightGray) }
                rotate(3f,Offset(40f,50f)) { hoja(color) }
            }
        }
    }
}

@Composable
internal fun Portada(huella: Boolean, alto: Dp) {
    val avance = remember { Animatable(0f) }
    LaunchedEffect(huella) { avance.animateTo(1f,tween(550)) }
    Canvas(Modifier.fillMaxWidth().height(alto)) {
        val escala = minOf(size.width/290,size.height/210)
        translate(center.x,center.y) {
            scale(escala,escala,Offset.Zero) {
                scale(1f,.14f,Offset.Zero) {
                    drawCircle(Brush.radialGradient(listOf(Color(0x35a30914),Color.Transparent),
                        Offset(0f,542f),105f),105f,Offset(0f,542f))
                }
                val lacado = Brush.linearGradient(listOf(Color(0xffff8279),Color(0xffed191d),Color(0xffb4000b)),
                    Offset(-58f,-56f),Offset(40f,72f))
                if (huella) {
                    drawCircle(lacado,65f,Offset.Zero)
                    val trazo = Stroke(3.2f,cap=StrokeCap.Round)
                    for (i in 0..3) {
                        val r = 36f-i*9
                        val arco = Path().apply {
                            moveTo(-r-6f+i*2, 8f+i*6)
                            quadraticTo(-r, 4f, -r, -5f)
                            arcTo(Rect(-r, -5f-r, r, -5f+r), 180f, 180f, false)
                            quadraticTo(r, 18f, r-9f, 27f+i*4)
                        }
                        val medida = PathMeasure().apply { setPath(arco, false) }
                        val visible = Path()
                        medida.getSegment(0f, medida.length*avance.value, visible, true)
                        drawPath(visible,Color.White,style=trazo)
                    }
                    drawPath(Path().apply { moveTo(0f,-5f); quadraticTo(0f,20f,-10f,35f) },
                        Color.White,style=trazo)
                } else {
                    rotate(-7f,Offset.Zero) {
                        drawRoundRect(Color(0xffaa0011),Offset(-80f,-38f),Size(160f,102f),CornerRadius(14f))
                        drawRoundRect(Color(0xffaa0011),Offset(-80f,-51f),Size(72f,33f),CornerRadius(12f))
                        translate(0f,25*(1-avance.value)) {
                            rotate(-9f,Offset.Zero) { translate(-57f,-72f) { hoja(Color.Gray) } }
                            rotate(16f,Offset.Zero) { translate(-27f,-84f) { hoja(Color(0xffcc0000)) } }
                        }
                        drawRoundRect(lacado,Offset(-82f,-18f),Size(164f,89f),CornerRadius(15f))
                        drawRoundRect(Color(0x6affffff),Offset(-82f,-18f),Size(164f,89f),CornerRadius(15f),style=Stroke(1.5f))
                        translate(-19f,8f) { scale(1.6f,1.6f,Offset.Zero) { corazon(Color.White) } }
                    }
                }
            }
        }
    }
}
