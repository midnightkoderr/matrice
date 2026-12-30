package com.matrice.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.matrice.domain.model.ErrorCorrection
import com.matrice.domain.model.EyeStyle
import com.matrice.domain.model.FrameStyle
import com.matrice.domain.model.Gradient
import com.matrice.domain.model.PixelStyle
import com.matrice.domain.model.PupilStyle
import com.matrice.domain.model.QrStyleConfig
import com.matrice.domain.model.Symbology
import com.matrice.ui.editor.builtInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Draws codes into pixels and reads them back with an independent decoder. */
class QrRendererTest {
    private val content = "https://example.com/matrice?id=12345"

    @Test
    fun `every style can be scanned`() {
        val styles = PixelStyle.entries.map { QrStyleConfig(pixel = it) } +
            EyeStyle.entries.flatMap { eye -> PupilStyle.entries.map { QrStyleConfig(eye = eye, pupil = it) } } +
            FrameStyle.entries.map { QrStyleConfig(frame = it) } +
            builtInTemplates.map { it.style } +
            QrStyleConfig(logoScale = QrStyleConfig.MAX_LOGO_SCALE)
        val unreadable = styles.filter { scan(content, it) != content }
        assertTrue("Unreadable:\n" + unreadable.joinToString("\n"), unreadable.isEmpty())
    }

    @Test
    fun `gradients can be scanned`() {
        val styles = listOf(Gradient.LINEAR, Gradient.RADIAL).map {
            QrStyleConfig(foreground = 0xFF0D1B4C.toInt(), gradient = it, gradientColor = 0xFF9B0F2E.toInt())
        }
        styles.forEach { assertEquals(it.toString(), content, scan(content, it)) }
    }

    @Test
    fun `every barcode format can be scanned`() {
        val samples = mapOf(
            Symbology.DATA_MATRIX to (content to BarcodeFormat.DATA_MATRIX),
            Symbology.AZTEC to (content to BarcodeFormat.AZTEC),
            Symbology.PDF_417 to (content to BarcodeFormat.PDF_417),
            Symbology.EAN_13 to ("5901234123457" to BarcodeFormat.EAN_13),
            Symbology.EAN_8 to ("96385074" to BarcodeFormat.EAN_8),
            Symbology.UPC_A to ("036000291452" to BarcodeFormat.UPC_A),
            Symbology.UPC_E to ("04252614" to BarcodeFormat.UPC_E),
            Symbology.CODE_128 to ("Matrice-1.2 ~{}" to BarcodeFormat.CODE_128),
            Symbology.CODE_39 to ("MATRICE-1.3 $/+%" to BarcodeFormat.CODE_39),
            Symbology.CODE_93 to ("Matrice-1.3 ~{}" to BarcodeFormat.CODE_93),
            Symbology.CODABAR to ("B12-$:/.+34D" to BarcodeFormat.CODABAR),
            Symbology.ITF to ("00012345678905" to BarcodeFormat.ITF),
        )
        assertEquals(Symbology.entries.size - 1, samples.size)
        val style = QrStyleConfig(gradient = Gradient.LINEAR, gradientColor = 0xFF0D1B4C.toInt())
        samples.forEach { (symbology, sample) ->
            val (text, format) = sample
            val matrix = checkNotNull(QrMatrixGenerator.generate(text, symbology = symbology))
            assertEquals(symbology.name, text, decode(matrix, style, format))
        }
    }

    @Test
    fun `text outside ASCII is kept in 2D barcodes`() {
        val text = "Grüße, привет, 你好"
        val formats = mapOf(
            Symbology.DATA_MATRIX to BarcodeFormat.DATA_MATRIX,
            Symbology.AZTEC to BarcodeFormat.AZTEC,
            Symbology.PDF_417 to BarcodeFormat.PDF_417,
        )
        formats.forEach { (symbology, format) ->
            val matrix = checkNotNull(QrMatrixGenerator.generate(text, symbology = symbology))
            assertEquals(symbology.name, text, decode(matrix, QrStyleConfig(), format))
        }
    }

    @Test
    fun `SVG holds the gradient`() {
        val matrix = checkNotNull(QrMatrixGenerator.generate(content))
        val style = QrStyleConfig(gradient = Gradient.RADIAL, gradientColor = 0xFF123456.toInt())
        val svg = QrSvgExporter.export(matrix, style)
        listOf("<radialGradient", "#123456", "url(#code)").forEach { assertTrue(it, it in svg) }
    }

    @Test
    fun `text outside ASCII is kept`() {
        val text = "Grüße, привет, 你好 🎉"
        assertEquals(text, scan(text, QrStyleConfig()))
    }

    @Test
    fun `content that does not fit gives no matrix`() {
        assertNull(QrMatrixGenerator.generate(""))
        assertNull(QrMatrixGenerator.generate("x".repeat(3000), ErrorCorrection.L))
    }

    @Test
    fun `logo area is centered and only there when asked for`() {
        val matrix = checkNotNull(QrMatrixGenerator.generate(content, ErrorCorrection.H))
        assertNull(QrRenderer.render(matrix, QrStyleConfig()).logo)
        val drawing = QrRenderer.render(matrix, QrStyleConfig(logoScale = 0.2f))
        val logo = checkNotNull(drawing.logo)
        assertEquals(drawing.width / 2, logo.left + logo.size / 2, 0.001f)
        assertEquals(drawing.height / 2, logo.top + logo.size / 2, 0.001f)
    }

    @Test
    fun `SVG holds the colors and the logo`() {
        val matrix = checkNotNull(QrMatrixGenerator.generate(content))
        val style = QrStyleConfig(foreground = 0xFF00000A.toInt(), eyeColor = 0xFF123456.toInt(), logoScale = 0.2f)
        val svg = QrSvgExporter.export(matrix, style, byteArrayOf(1, 2, 3))
        assertTrue(svg.startsWith("<svg ") && svg.endsWith("</svg>"))
        listOf("#00000a", "#123456", "#ffffff", "base64,AQID").forEach { assertTrue(it, it in svg) }
        assertTrue("NaN" !in svg)
    }

    private fun scan(text: String, style: QrStyleConfig): String? {
        val matrix = QrMatrixGenerator.generate(text, style.effectiveErrorCorrection)
        assertNotNull(matrix)
        return decode(matrix!!, style, BarcodeFormat.QR_CODE)
    }

    private fun decode(matrix: QrMatrix, style: QrStyleConfig, format: BarcodeFormat): String? {
        val drawing = QrRenderer.render(matrix, style)
        val width = (drawing.width * SCALE).toInt()
        val height = (drawing.height * SCALE).toInt()
        val pixels = IntArray(width * height) { drawing.background }
        drawing.layers.forEach { layer ->
            val sink = FlatteningSink().also { layer.draw(it) }
            val gradient = drawing.gradient.takeIf { layer.gradient }
            sink.fill(pixels, width, height, layer.evenOdd) { x, y -> gradient?.colorAt(x, y) ?: layer.color }
        }
        val image = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels)))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(format),
            // Like the app's scanner
            DecodeHintType.RETURN_CODABAR_START_END to true,
        )
        return try {
            MultiFormatReader().decode(image, hints).text
        } catch (_: ReaderException) {
            null
        }
    }

    /** Turns curves into short lines and fills them row by row. */
    private class FlatteningSink : PathSink {
        private class Edge(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

        private val edges = mutableListOf<Edge>()
        private var startX = 0f
        private var startY = 0f
        private var x = 0f
        private var y = 0f

        override fun moveTo(x: Float, y: Float) {
            startX = x
            startY = y
            this.x = x
            this.y = y
        }

        override fun lineTo(x: Float, y: Float) {
            if (y != this.y) edges += Edge(this.x, this.y, x, y)
            this.x = x
            this.y = y
        }

        override fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) {
            val fromX = this.x
            val fromY = this.y
            for (i in 1..8) {
                val t = i / 8f
                val u = 1 - t
                lineTo(
                    u * u * u * fromX + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x,
                    u * u * u * fromY + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y,
                )
            }
        }

        override fun close() = lineTo(startX, startY)

        fun fill(pixels: IntArray, width: Int, height: Int, evenOdd: Boolean, color: (Float, Float) -> Int) {
            for (row in 0 until height) {
                val at = (row + 0.5f) / SCALE
                val crossings = edges.filter { (it.y1 <= at) != (it.y2 <= at) }
                    .map { (it.x1 + (at - it.y1) / (it.y2 - it.y1) * (it.x2 - it.x1)) to if (it.y2 > it.y1) 1 else -1 }
                    .sortedBy { it.first }
                var winding = 0
                var next = 0
                for (col in 0 until width) {
                    while (next < crossings.size && crossings[next].first <= (col + 0.5f) / SCALE) {
                        winding += crossings[next++].second
                    }
                    if (if (evenOdd) winding % 2 != 0 else winding != 0) {
                        pixels[row * width + col] = color((col + 0.5f) / SCALE, at)
                    }
                }
            }
        }
    }

    private companion object {
        const val SCALE = 8
    }
}
