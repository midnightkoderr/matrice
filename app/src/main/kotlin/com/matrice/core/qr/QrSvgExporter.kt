package com.matrice.core.qr

import com.matrice.domain.model.QrStyleConfig
import java.util.Base64
import kotlin.math.roundToInt

object QrSvgExporter {
    /** [logoPng] is embedded in the file and only drawn if the style has a logo size. */
    fun export(matrix: QrMatrix, style: QrStyleConfig, logoPng: ByteArray? = null): String {
        val drawing = QrRenderer.render(matrix, style)
        val size = number(drawing.size)
        return buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $size $size" width="1024" height="1024">""")
            append("""<rect width="$size" height="$size" fill="${hex(drawing.background)}"/>""")
            drawing.layers.forEach { layer ->
                append("""<path fill="${hex(layer.color)}"""")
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
