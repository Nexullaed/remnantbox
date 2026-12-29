package com.remnantbox.app.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.remnantbox.app.core.ui.theme.MidnightNavy

// Traced from the supplied artwork. Do not edit by hand.
private class Piece(val d: String, val dx: Float, val dy: Float)

private val pieces = listOf(
    Piece("M315.18,282.48 L559.25,282.25 L559.25,487.44 C559.25,522.26 531.01,550.47 496.19,550.44 L291.25,550.25 L291.71,305.93 C291.73,292.98 302.23,282.49 315.18,282.48 Z", 0f, 0f),
    Piece("M195.34,131.76 L536.76,131.99 C549.19,131.99 559.25,142.06 559.25,154.49 L559.25,258.00 L304.32,258.00 C291.62,258.00 279.45,252.97 270.45,244.02 L185.02,158.99 C180.66,154.65 178.90,148.35 180.37,142.39 L180.04,143.73 C181.78,136.70 188.09,131.75 195.34,131.76 Z", 0f, -0.6f),
    Piece("M164.77,172.62 L254.76,262.96 C262.60,270.83 267.00,281.49 267.00,292.60 L267.00,550.25 L162.82,550.46 C150.92,550.48 141.26,540.83 141.28,528.93 L141.71,182.13 C141.72,170.09 156.28,164.09 164.77,172.62 Z", -0.6f, 0f),
    Piece("M583.50,282.25 L709.25,282.25 L709.45,530.83 C709.48,566.14 680.89,594.81 645.58,594.88 L646.88,594.87 C611.89,594.94 583.50,566.61 583.50,531.62 L583.50,282.25 Z", 0.6f, 0f),
    Piece("M291.25,574.75 L540.55,574.95 C574.95,574.98 602.86,602.80 603.00,637.20 L603.00,637.50 C603.14,672.53 574.78,701.00 539.75,701.00 L291.50,701.00 L291.25,574.75 Z", 0f, 0.6f),
    Piece("M603.82,169.62 L692.00,258.00 L583.40,258.00 L583.60,177.50 C584.40,167.37 596.66,162.44 603.82,169.62 Z", 0.6f, -0.6f),
    Piece("M181.71,574.95 L267.00,574.75 L267.00,683.75 L174.84,591.59 C168.71,585.46 173.04,574.97 181.71,574.95 Z", -0.6f, 0.6f)
)

/** progress 0 = scattered and invisible, 1 = assembled. */
@Composable
fun BoxLogo(modifier: Modifier = Modifier, color: Color = MidnightNavy, progress: () -> Float = { 1f }) {
    val paths = remember { pieces.map { PathParser().parsePathString(it.d).toPath() } }
    Canvas(modifier.semantics { contentDescription = "RemnantBox logo" }) {
        val side = 580f // square crop around the artwork: x 135..715, y 126..706
        val s = size.minDimension / side
        val p = progress()
        scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            pieces.forEachIndexed { i, piece ->
                val local = ((p - i * 0.07f) / 0.58f).coerceIn(0f, 1f)
                val eased = 1f - (1f - local) * (1f - local) * (1f - local)
                translate(-135f + piece.dx * side * (1 - eased), -126f + piece.dy * side * (1 - eased)) {
                    drawPath(paths[i], color, alpha = eased)
                }
            }
        }
    }
}
