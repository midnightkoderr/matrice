package com.matrice.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.matrice.core.qr.PathSink
import com.matrice.core.qr.QrMatrix
import com.matrice.core.qr.QrRect
import com.matrice.core.qr.QrRenderer
import com.matrice.domain.model.QrStyleConfig
import kotlin.math.roundToInt

/** A styled code converted to Compose paths. Build it once and draw it at any size. */
class QrPicture(matrix: QrMatrix, style: QrStyleConfig) {
    private val drawing = QrRenderer.render(matrix, style)
    private val paths = drawing.layers.map { layer ->
        val path = Path().apply { fillType = if (layer.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero }
        layer.draw(ComposePathSink(path))
        path to Color(layer.color)
    }

    /** Width and height in modules. */
    val size: Float get() = drawing.size

    /** Fills the smaller side of the draw area, starting at the top left. A [region] in modules draws only that part. */
    fun draw(
        scope: DrawScope,
        logo: ImageBitmap? = null,
        region: QrRect = QrRect(0f, 0f, drawing.size),
    ) = with(scope) {
        val side = scope.size.minDimension
        val factor = side / region.size
        withTransform({
            clipRect(0f, 0f, side, side)
            translate(-region.left * factor, -region.top * factor)
        }) {
            scale(factor, pivot = Offset.Zero) {
                drawRect(Color(drawing.background), size = Size(drawing.size, drawing.size))
                paths.forEach { (path, color) -> drawPath(path, color) }
            }
            val area = drawing.logo
            if (area != null && logo != null) {
                // Fits the logo into its square without stretching it
                val fit = area.size * factor / maxOf(logo.width, logo.height)
                val width = logo.width * fit
                val height = logo.height * fit
                val centerX = (area.left + area.size / 2) * factor
                val centerY = (area.top + area.size / 2) * factor
                drawImage(
                    image = logo,
                    dstOffset = IntOffset((centerX - width / 2).roundToInt(), (centerY - height / 2).roundToInt()),
                    dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                    filterQuality = FilterQuality.High,
                )
            }
        }
    }
}

private class ComposePathSink(private val path: Path) : PathSink {
    override fun moveTo(x: Float, y: Float) = path.moveTo(x, y)
    override fun lineTo(x: Float, y: Float) = path.lineTo(x, y)
    override fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
        path.cubicTo(x1, y1, x2, y2, x, y)
    override fun close() = path.close()
}

@Composable
fun CustomQrCanvas(
    matrix: QrMatrix,
    style: QrStyleConfig,
    contentDescription: String,
    modifier: Modifier = Modifier,
    logo: ImageBitmap? = null,
) {
    val picture = remember(matrix, style) { QrPicture(matrix, style) }
    Canvas(
        modifier
            .aspectRatio(1f)
            .semantics {
                role = Role.Image
                this.contentDescription = contentDescription
            },
    ) {
        picture.draw(this, logo)
    }
}
