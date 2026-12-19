package com.remnantbox.app.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin

enum class WaveEdge { Top, Bottom }

/**
 * A rectangle whose top or bottom edge is a smooth S-shaped wave.
 *
 * [amplitude] is the wave height; the shape needs at least 2 x amplitude of height.
 * [crestFirst] flips which half of the wave bulges out, so stacked layers don't run parallel.
 */
@Immutable
data class WaveShape(
    val amplitude: Dp,
    val edge: WaveEdge = WaveEdge.Top,
    val crestFirst: Boolean = true,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = with(density) { amplitude.toPx() }
        val w = size.width
        val h = size.height
        val s = if (crestFirst) 1f else -1f
        val path = Path()
        when (edge) {
            WaveEdge.Top -> {
                path.moveTo(0f, a)
                path.quadraticBezierTo(w * 0.25f, a - s * a, w * 0.5f, a)
                path.quadraticBezierTo(w * 0.75f, a + s * a, w, a)
                path.lineTo(w, h)
                path.lineTo(0f, h)
            }
            WaveEdge.Bottom -> {
                val base = h - a
                path.moveTo(0f, 0f)
                path.lineTo(w, 0f)
                path.lineTo(w, base)
                path.quadraticBezierTo(w * 0.75f, base - s * a, w * 0.5f, base)
                path.quadraticBezierTo(w * 0.25f, base + s * a, 0f, base)
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * A soft, hand-drawn-looking blob. Points sit around an ellipse at the given [radii] (0..1 of the
 * half-size) and are joined with smooth curves. Use as a decorative background shape.
 */
@Immutable
data class BlobShape(
    val radii: List<Float> = listOf(1.0f, 0.86f, 0.97f, 0.80f, 0.94f, 0.84f, 0.99f),
    val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val count = radii.size
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rotation = Math.toRadians(rotationDegrees.toDouble())
        val points = List(count) { i ->
            val angle = 2.0 * Math.PI * i / count + rotation
            Offset(
                x = cx + (cos(angle) * radii[i] * cx).toFloat(),
                y = cy + (sin(angle) * radii[i] * cy).toFloat(),
            )
        }
        val path = Path()
        path.moveTo(points[0].x, points[0].y)
        for (i in 0 until count) {
            val p0 = points[(i - 1 + count) % count]
            val p1 = points[i]
            val p2 = points[(i + 1) % count]
            val p3 = points[(i + 2) % count]
            path.cubicTo(
                p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                p2.x, p2.y,
            )
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A small family of blobs so decorations don't all look identical. */
object RbBlobs {
    val Large = BlobShape()
    val Medium = BlobShape(radii = listOf(0.92f, 1.0f, 0.82f, 0.96f, 0.86f, 1.0f), rotationDegrees = 40f)
    val Small = BlobShape(radii = listOf(1.0f, 0.88f, 0.96f, 0.82f, 0.98f), rotationDegrees = 110f)
}
