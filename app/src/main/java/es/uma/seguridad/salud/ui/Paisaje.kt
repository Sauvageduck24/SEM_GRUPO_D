package es.uma.seguridad.salud.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import kotlin.random.Random
import kotlin.math.sin

// Ilustración vectorial. Las capas comparten el horizonte y el sol aparece al entrar.
@Composable
internal fun Paisaje(alto: Dp) {
    val noche = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(700)) }
    Canvas(Modifier.fillMaxWidth().height(alto).clipToBounds()) {
        val cielo = if (noche) 0xff143d45 else 0xffbce9e3
        val horizonte = if (noche) 0xff639b9b else 0xffffe5b3
        drawRect(Brush.verticalGradient(listOf(Color(cielo), Color(horizonte)), endY = size.height * .76f))
        val x = size.width / 400
        val y = size.height / 220
        drawCircle(Color(if (noche) 0xfff5f5d9 else 0xfffffaf0), minOf(35*x,41*y),
            Offset(276*x, (88+30*(1-entrada.value))*y))
        scale(x, y, Offset.Zero) {
            fun plano(color: Long, trazo: Path.() -> Unit) {
                val p = Path().apply(trazo)
                p.lineTo(400f,220f)
                p.lineTo(0f,220f)
                p.close()
                drawPath(p, Color(color))
            }
            plano(if (noche) 0xff396769 else 0xff99cbbd) {
                moveTo(0f,105f)
                cubicTo(90f,145f,130f,63f,201f,109f)
                cubicTo(295f,166f,313f,77f,400f,92f)
            }
            plano(if (noche) 0xff23505a else 0xff62aa9c) {
                moveTo(0f,84f)
                cubicTo(100f,80f,118f,146f,241f,151f)
                cubicTo(308f,148f,329f,101f,400f,110f)
            }
            drawRect(Brush.verticalGradient(listOf(Color(horizonte), Color(0xff59b5a6)),150f,220f),
                Offset(0f,150f), Size(400f,70f))
            val azar = Random(82)
            repeat(48) {
                val py = 151f + azar.nextFloat()*68
                val px = 274 + (azar.nextFloat()-.5f)*(py-110)
                drawLine(Color.White.copy(alpha=.6f),Offset(px,py),Offset(px+azar.nextFloat()*15,py),.9f)
            }
            fun bosque(color: Long, base: Float, pendiente: Float, arbol: Float) {
                val tinta = Color(color)
                fun suelo(i: Float) = base + pendiente*i + 5*sin(i/38) + 2*sin(i/17)
                plano(color) {
                    moveTo(0f, suelo(0f))
                    for (i in 1..400) lineTo(i.toFloat(), suelo(i.toFloat()))
                }
                for (i in 0..400 step 2) {
                    val altura = suelo(i.toFloat())
                    if (altura > 220) continue
                    val h = arbol * (.12f + azar.nextFloat()) * ((220-altura)/90).coerceIn(.08f,1f)
                    val xArbol = i + azar.nextFloat()*2
                    drawPath(Path().apply {
                        moveTo(xArbol, altura-h)
                        for (lado in listOf(1f, -1f)) {
                            if (lado < 0) moveTo(xArbol, altura-h)
                            repeat(4) { rama ->
                                lineTo(xArbol+lado*h*(.045f+.024f*rama), altura-h*(.6f-rama*.23f))
                                lineTo(xArbol+lado*h*(.015f+.015f*rama), altura-h*(.66f-rama*.23f))
                            }
                            lineTo(xArbol, altura+2)
                            close()
                        }
                    }, tinta)
                }
            }
            bosque(0xff267f72,128f,.34f,30f)
            bosque(0xff125c55,346f,-.5f,56f)
            bosque(0xff063d38,170f,.31f,67f)
            repeat(3) { i ->
                translate(183f+i*16, if (i==1) 65f else 73f+i*3) {
                    drawPath(Path().apply {
                        moveTo(-5f,-2f); quadraticTo(-1f,-2f,0f,1f); quadraticTo(2f,-2f,5f,-2f)
                    },Color(if (noche) 0xffc7e9e3 else 0xff174f4a),style=Stroke(1.3f,cap=StrokeCap.Round))
                }
            }
        }
    }
}
