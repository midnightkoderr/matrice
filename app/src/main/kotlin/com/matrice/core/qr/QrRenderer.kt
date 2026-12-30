package com.matrice.core.qr

import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.PupilStyle
import com.matrice.domain.model.QrStyleConfig
import kotlin.math.ceil

/** One filled path. */
class QrLayer(val color: Int, val evenOdd: Boolean = false, val draw: PathSink.() -> Unit)

data class QrRect(val left: Float, val top: Float, val size: Float)

/** A styled code as filled paths on a square of [size] x [size] modules, quiet zone and frame included. */
class QrDrawing(val size: Float, val background: Int, val layers: List<QrLayer>, val logo: QrRect?)

object QrRenderer {
    /** Free modules around the code that scanners rely on. */
    const val QUIET_ZONE = 4f
    private const val FRAME_BAND = 2f

    fun render(matrix: QrMatrix, style: QrStyleConfig): QrDrawing {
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
                QrLayer(style.foreground) {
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
                QrLayer(style.resolvedEyeColor, evenOdd = true) {
                    eyes.forEach { (x, y) ->
                        eyeOutline(style.eye, x, y, 3.5f)
                        eyeOutline(style.eye, x, y, 2.5f)
                    }
                },
            )
            add(
                QrLayer(style.resolvedPupilColor) {
                    eyes.forEach { (x, y) ->
                        if (style.pupil == PupilStyle.NONE) {
                            val inside = { col: Int, row: Int -> col in 0..2 && row in 0..2 }
                            val sink = shifted(x - 1.5f, y - 1.5f)
                            for (row in 0..2) for (col in 0..2) sink.pixel(style.pixel, col, row, 0f, inside)
                        } else {
                            pupil(style.pupil, x, y)
                        }
                    }
                },
            )
        }
        val logo = if (hole == 0) null else QrRect(origin + holeRange.first + 0.5f, origin + holeRange.first + 0.5f, hole - 1f)
        return QrDrawing(total, style.background, layers, logo)
    }

    /** Modules cleared per side: the logo plus half a module of space around it. Odd like the matrix, to stay centered. */
    private fun logoHole(size: Int, scale: Float): Int {
        if (scale <= 0f) return 0
        val modules = ceil(size * scale.coerceAtMost(QrStyleConfig.MAX_LOGO_SCALE)).toInt()
        return if (modules % 2 == 0) modules + 1 else modules
    }

    private fun PathSink.shifted(dx: Float, dy: Float): PathSink = object : PathSink {
        override fun moveTo(x: Float, y: Float) = this@shifted.moveTo(x + dx, y + dy)
        override fun lineTo(x: Float, y: Float) = this@shifted.lineTo(x + dx, y + dy)
        override fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
            this@shifted.cubicTo(x1 + dx, y1 + dy, x2 + dx, y2 + dy, x + dx, y + dy)
        override fun close() = this@shifted.close()
    }

    private fun frame(style: FrameStyle, total: Float, color: Int) = QrLayer(color, evenOdd = true) {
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
