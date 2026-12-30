package com.matrice.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.matrice.core.qr.QrSvgExporter
import com.matrice.ui.canvas.QrPicture
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns designs into image files, and picked pictures into logos. */
class QrBitmapExporter(private val context: Context) {
    /** Returns `null` if the picture can't be opened. */
    suspend fun loadLogo(uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri.toUri())
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Hardware bitmaps can't be drawn into the exported image
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(max(1, max(info.size.width, info.size.height) / LOGO_SIDE))
            }.asImageBitmap()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /** Returns `false` if the file can't be written. */
    suspend fun save(uri: String, format: ExportFormat, design: QrDesign): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = encode(format, design)
            val output = context.contentResolver.openOutputStream(uri.toUri(), "wt") ?: return@withContext false
            output.use { it.write(bytes) }
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Returns the address of a PNG that other apps can be allowed to read, or `null` if it can't be written. */
    suspend fun createShareFile(design: QrDesign): String? = withContext(Dispatchers.IO) {
        try {
            // Always the same file, so that no old codes with passwords pile up
            val file = File(context.cacheDir, "shared/${ExportFormat.PNG.fileName}")
            file.parentFile?.mkdirs()
            file.writeBytes(encode(ExportFormat.PNG, design))
            FileProvider.getUriForFile(context, "${context.packageName}.files", file).toString()
        } catch (_: IOException) {
            null
        }
    }

    private fun encode(format: ExportFormat, design: QrDesign): ByteArray = when (format) {
        ExportFormat.PNG -> png(render(design))
        ExportFormat.SVG -> QrSvgExporter.export(design.matrix, design.style, design.logo?.let(::png)).toByteArray()
    }

    private fun render(design: QrDesign): ImageBitmap {
        val picture = QrPicture(design.matrix, design.style)
        // A whole number of pixels per module keeps the edges sharp
        val scale = ceil(MIN_SIDE / picture.width)
        val width = (picture.width * scale).toInt()
        val height = (picture.height * scale).toInt()
        val image = ImageBitmap(width, height)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
            picture.draw(this, design.logo)
        }
        return image
    }

    private fun png(image: ImageBitmap): ByteArray = ByteArrayOutputStream().use {
        image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        it.toByteArray()
    }

    private companion object {
        const val MIN_SIDE = 1536f
        const val LOGO_SIDE = 512
    }
}
