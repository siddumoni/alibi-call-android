package com.siddumoni.fakecall

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream

/**
 * Saves a picture where CI can pull it from. The file is synced to storage and read back, because
 * the test process can end straight after the last picture and leave it half written.
 */
fun exportScreenshot(
    folder: String,
    fileName: String,
    image: Bitmap,
) {
    val png = ByteArrayOutputStream()
    check(image.compress(Bitmap.CompressFormat.PNG, 100, png)) { "Could not encode $fileName" }
    val bytes = png.toByteArray()

    val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
    val values =
        ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$folder")
        }
    val uri =
        resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore entry for $fileName")
    val descriptor = resolver.openFileDescriptor(uri, "w") ?: error("Could not open $fileName")
    ParcelFileDescriptor.AutoCloseOutputStream(descriptor).use { output ->
        output.write(bytes)
        output.flush()
        output.fd.sync()
    }
    val stored = resolver.openInputStream(uri)?.use { it.readBytes() }
    check(stored != null && stored.contentEquals(bytes)) { "$fileName was not stored completely" }
}
