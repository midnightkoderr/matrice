package com.matrice.ui.scanner

import android.content.ContentResolver
import android.graphics.ImageDecoder
import androidx.core.net.toUri
import java.io.IOException
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds a code in a picture on the device. */
class QrImageReader(private val resolver: ContentResolver) {
    /** Returns `null` if the image can't be opened or holds no readable code. */
    suspend fun read(uri: String): ScannedCode? = withContext(Dispatchers.Default) {
        try {
            val source = ImageDecoder.createSource(resolver, uri.toUri())
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                // Hardware bitmaps can't be read pixel by pixel
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(max(1, max(info.size.width, info.size.height) / MAX_SIDE))
            }
            codeReader().read(bitmap).firstCode()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private companion object {
        const val MAX_SIDE = 2000
    }
}
