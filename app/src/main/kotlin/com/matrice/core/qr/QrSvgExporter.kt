package com.matrice.core.qr

import com.matrice.domain.model.Gradient
import com.matrice.domain.model.QrStyleConfig
import java.util.Base64
import kotlin.math.roundToInt

object QrSvgExporter {
    private const val GRADIENT_ID = "code"

    /** [logoPng] is embedded in the file and only drawn if the style has a logo size. */
    fun export(matrix: QrMatrix, style: QrStyleConfig, logoPng: ByteArray? = null): String {
        val drawing = QrRenderer.render(matrix, style)
        val width = number(drawing.width)
        val height = number(drawing.height)
        val pixelHeight = (1024 * drawing.height / drawing.width).roundToInt()
        return buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height" width="1024" height="$pixelHeight">""")
            drawing.gradient?.let { appendGradient(it) }
            append("""<rect width="$width" height="$height" fill="${hex(drawing.background)}"/>""")
            drawing.layers.forEach { layer ->
                val fill = if (layer.gradient && drawing.gradient != null) "url(#$GRADIENT_ID)" else hex(layer.color)
                append("""<path fill="$fill"""")
                if (layer.evenOdd) append(""" fill-rule="evenodd"""")
                append(""" d="""")
                layer.draw(SvgPathSink(this))
                append(""""/>""")
            }
            val logo = drawing.logo
            if (logo != null && logoPng != null) {
                append("""<image x="${number(logo.left)}" y="${number(logo.top)}" """)
                append("""width="${number(logo.size)}" height="${number(logo.size)}" """)
                append("""href="data:image/png;base64,${Base64.getEncoder().encodeToString(logoPng)}"/>""")
            }
            append("</svg>")
        }
    }

    private fun StringBuilder.appendGradient(gradient: QrGradient) {
        val tag = if (gradient.type == Gradient.RADIAL) "radialGradient" else "linearGradient"
        append("""<defs><$tag id="$GRADIENT_ID" gradientUnits="userSpaceOnUse" """)
        if (gradient.type == Gradient.RADIAL) {
            append("""cx="${number(gradient.centerX)}" cy="${number(gradient.centerY)}" r="${number(gradient.radius)}">""")
        } else {
            append("""x1="${number(gradient.left)}" y1="${number(gradient.top)}" """)
            append("""x2="${number(gradient.right)}" y2="${number(gradient.bottom)}">""")
        }
        append("""<stop offset="0" stop-color="${hex(gradient.from)}"/>""")
        append("""<stop offset="1" stop-color="${hex(gradient.to)}"/>""")
        append("</$tag></defs>")
    }

    private fun hex(argb: Int): String = "#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0')

    private fun number(value: Float): String {
        val thousandths = (value * 1000).roundToInt()
        return if (thousandths % 1000 == 0) (thousandths / 1000).toString() else (thousandths / 1000f).toString()
    }

    private class SvgPathSink(private val out: StringBuilder) : PathSink {
        override fun moveTo(x: Float, y: Float) = command('M', x, y)
        override fun lineTo(x: Float, y: Float) = command('L', x, y)
        override fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
            command('C', x1, y1, x2, y2, x, y)

        override fun close() {
            out.append('Z')
        }

        private fun command(name: Char, vararg values: Float) {
            out.append(name)
            values.joinTo(out, " ") { number(it) }
        }
    }
}
