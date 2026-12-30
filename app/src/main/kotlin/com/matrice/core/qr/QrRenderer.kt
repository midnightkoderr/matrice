package com.matrice.core.qr

import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.Gradient
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.Symbology
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToInt

/** One filled path. With [gradient], the drawing's gradient fills it instead of [color]. */
class QrLayer(
    val color: Int,
    val evenOdd: Boolean = false,
    val gradient: Boolean = false,
    val draw: PathSink.() -> Unit,
)

/** A blend from [from] to [to] over the area of the code, in modules. */
class QrGradient(
    val type: Gradient,
    val from: Int,
    val to: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float get() = (left + right) / 2
    val centerY: Float get() = (top + bottom) / 2
    val radius: Float get() = hypot(right - left, bottom - top) / 2

    fun colorAt(x: Float, y: Float): Int {
        val part = if (type == Gradient.RADIAL) {
            hypot(x - centerX, y - centerY) / radius
        } else {
            val dx = right - left
            val dy = bottom - top
            ((x - left) * dx + (y - top) * dy) / (dx * dx + dy * dy)
        }.coerceIn(0f, 1f)
        fun channel(shift: Int): Int {
            val start = from shr shift and 0xFF
            val end = to shr shift and 0xFF
            return (start + (end - start) * part).roundToInt() shl shift
        }
        return 0xFF000000.toInt() or channel(16) or channel(8) or channel(0)
    }
}

data class QrRect(val left: Float, val top: Float, val size: Float)

/** A styled code as filled paths on [width] x [height] modules, quiet zone and frame included. */
class QrDrawing(
    val width: Float,
    val height: Float,
    val background: Int,
    val layers: List<QrLayer>,
    val logo: QrRect?,
    val gradient: QrGradient?,
)

object QrRenderer {
    /** Free modules around the code that scanners rely on. */
    const val QUIET_ZONE = 4f
    private const val FRAME_BAND = 2f
    private const val BARCODE_QUIET_ZONE = 10f

    /** Height of the bars as a part of their width. */
    private const val BAR_HEIGHT = 0.4f

    /** Only QR codes have shapes, frames and logos. The others just take the colors. */
    fun render(matrix: QrMatrix, style: QrStyleConfig): QrDrawing = when {
        matrix.symbology == Symbology.QR -> renderQr(matrix, style)
        matrix.symbology.linear -> renderBars(matrix, style)
        else -> renderModules(matrix, style)
    }

    private fun renderModules(matrix: QrMatrix, style: QrStyleConfig): QrDrawing {
        val width = matrix.size + 2 * QUIET_ZONE
        val height = matrix.height + 2 * QUIET_ZONE
        val layer = QrLayer(style.foreground, gradient = true) {
            for (y in 0 until matrix.height) {
                runs(matrix, y) { start, end ->
                    roundRect(QUIET_ZONE + start, QUIET_ZONE + y, QUIET_ZONE + end, QUIET_ZONE + y + 1, 0f)
                }
            }
        }
        val gradient = gradient(style, QUIET_ZONE, QUIET_ZONE, width - QUIET_ZONE, height - QUIET_ZONE)
        return QrDrawing(width, height, style.background, listOf(layer), null, gradient)
    }

    private fun renderBars(matrix: QrMatrix, style: QrStyleConfig): QrDrawing {
        val bar = (matrix.size * BAR_HEIGHT).roundToInt().toFloat()
        val width = matrix.size + 2 * BARCODE_QUIET_ZONE
        val height = bar + 2 * QUIET_ZONE
        val layer = QrLayer(style.foreground, gradient = true) {
            runs(matrix, 0) { start, end ->
                roundRect(BARCODE_QUIET_ZONE + start, QUIET_ZONE, BARCODE_QUIET_ZONE + end, QUIET_ZONE + bar, 0f)
            }
        }
        val gradient = gradient(style, BARCODE_QUIET_ZONE, QUIET_ZONE, width - BARCODE_QUIET_ZONE, QUIET_ZONE + bar)
        return QrDrawing(width, height, style.background, listOf(layer), null, gradient)
    }

    /** Neighbors are drawn as one shape, so that no hairlines show between them. */
    private inline fun runs(matrix: QrMatrix, y: Int, run: (start: Int, end: Int) -> Unit) {
        var x = 0
        while (x < matrix.size) {
            val start = x
            while (matrix[x, y]) x++
            if (x > start) run(start, x) else x++
        }
    }

    private fun gradient(style: QrStyleConfig, left: Float, top: Float, right: Float, bottom: Float): QrGradient? =
        style.activeGradientColor?.let { QrGradient(style.gradient, style.foreground, it, left, top, right, bottom) }

    private fun renderQr(matrix: QrMatrix, style: QrStyleConfig): QrDrawing {
        val origin = QUIET_ZONE + if (style.frame == FrameStyle.NONE) 0f else FRAME_BAND
        val total = matrix.size + 2 * origin
        val hole = logoHole(matrix.size, style.logoScale)
        val holeRange = (matrix.size - hole) / 2 until (matrix.size + hole) / 2

        fun isHole(x: Int, y: Int) = x in holeRange && y in holeRange
        fun isPixel(x: Int, y: Int) = matrix[x, y] && !matrix.isEye(x, y) && !isHole(x, y)

        val far = matrix.size - 3.5f
        val eyes = listOf(3.5f to 3.5f, far to 3.5f, 3.5f to far).map { (x, y) -> origin + x to origin + y }

        val layers = buildList {
            if (style.frame != FrameStyle.NONE) add(frame(style.frame, total, style.foreground))
            add(
                QrLayer(style.foreground, gradient = true) {
                    for (y in 0 until matrix.size) {
                        for (x in 0 until matrix.size) {
                            if (isPixel(x, y)) {
                                pixel(style.pixel, x, y, origin, ::isPixel)
                            } else if (!matrix.isEye(x, y) && !isHole(x, y)) {
                                fillets(style.pixel, x, y, origin, ::isPixel)
                            }
                        }
                    }
                },
            )
            add(
                QrLayer(style.resolvedEyeColor, evenOdd = true, gradient = style.eyeColor == null) {
                    eyes.forEach { (x, y) ->
                        eyeOutline(style.eye, x, y, 3.5f)
                        eyeOutline(style.eye, x, y, 2.5f)
                    }
                },
            )
            add(
                QrLayer(style.resolvedPupilColor, gradient = style.eyeColor == null && style.pupilColor == null) {
                    eyes.forEach { (x, y) -> pupil(style.pupil, style.eye, x, y) }
                },
            )
        }
        val logo = if (hole == 0) null else QrRect(origin + holeRange.first + 0.5f, origin + holeRange.first + 0.5f, hole - 1f)
        val gradient = gradient(style, origin, origin, origin + matrix.size, origin + matrix.size)
        return QrDrawing(total, total, style.background, layers, logo, gradient)
    }

    /** Modules cleared per side: the logo plus half a module of space around it. Odd like the matrix, to stay centered. */
    private fun logoHole(size: Int, scale: Float): Int {
        if (scale <= 0f) return 0
        val modules = ceil(size * scale.coerceAtMost(QrStyleConfig.MAX_LOGO_SCALE)).toInt()
        return if (modules % 2 == 0) modules + 1 else modules
    }

    private fun frame(style: FrameStyle, total: Float, color: Int) = QrLayer(color, evenOdd = true, gradient = true) {
        /** A closed line whose outer edge is [inset] away from the border. */
        fun line(inset: Float, width: Float, radius: Float = 0f) {
            roundRect(inset, inset, total - inset, total - inset, radius)
            val inner = inset + width
            roundRect(inner, inner, total - inner, total - inner, (radius - width).coerceAtLeast(0f))
        }
        when (style) {
            FrameStyle.NONE -> Unit
            FrameStyle.THIN -> line(0.8f, 0.3f)
            FrameStyle.ROUND -> line(0.6f, 0.6f, radius = 3f)
            FrameStyle.THICK -> line(0.5f, 1.2f)
            FrameStyle.DOUBLE -> {
                line(0.5f, 0.3f)
                line(1.2f, 0.3f)
            }
            FrameStyle.DASH, FrameStyle.DOT -> {
                val near = 1f
                val far = total - near
                val count = ((far - near) / if (style == FrameStyle.DOT) 1.2f else 2.4f).toInt()
                val step = (far - near) / count
                for (i in 0 until count) {
                    if (style == FrameStyle.DOT) {
                        // Each side leaves its last corner to the next side
                        val at = i * step
                        ellipse(near + at, near, 0.32f)
                        ellipse(far, near + at, 0.32f)
                        ellipse(far - at, far, 0.32f)
                        ellipse(near, far - at, 0.32f)
                    } else {
                        val start = near + (i + 0.2f) * step
                        val end = near + (i + 0.8f) * step
                        roundRect(start, near - 0.25f, end, near + 0.25f, 0.2f)
                        roundRect(start, far - 0.25f, end, far + 0.25f, 0.2f)
                        roundRect(near - 0.25f, start, near + 0.25f, end, 0.2f)
                        roundRect(far - 0.25f, start, far + 0.25f, end, 0.2f)
                    }
                }
            }
        }
    }
}
