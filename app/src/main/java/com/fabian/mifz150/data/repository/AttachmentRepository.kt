package com.fabian.mifz150.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.fabian.mifz150.data.local.AttachmentEntity
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.MiFzDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlin.math.max

/** Fotos de papeles, facturas y tanqueadas, guardadas dentro de la app. */
class AttachmentRepository(
    private val context: Context,
    private val db: MiFzDatabase,
    private val clock: Clock,
) {
    private val dao = db.attachmentDao()

    val photosDir: File get() = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }

    fun file(fileName: String) = File(photosDir, fileName)

    fun observe(owner: AttachmentOwner, ownerId: Long): Flow<List<AttachmentEntity>> = dao.observe(owner, ownerId)

    suspend fun getFor(owner: AttachmentOwner, ownerId: Long) = dao.getFor(owner, ownerId)

    /** Copia la imagen escogida a la carpeta de la app, reducida a [MAX_SIDE] px y en JPEG. */
    suspend fun importImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = decode(uri)
        val name = "${UUID.randomUUID()}.jpg"
        file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        bitmap.recycle()
        name
    }

    /** Deja las fotos de un registro tal como quedaron en el formulario. */
    suspend fun sync(owner: AttachmentOwner, ownerId: Long, fileNames: List<String>) {
        val current = dao.getFor(owner, ownerId)
        current.filter { it.fileName !in fileNames }.forEach { delete(it) }
        val existing = current.map { it.fileName }.toSet()
        fileNames.filter { it !in existing }.forEach {
            dao.insert(AttachmentEntity(ownerType = owner, ownerId = ownerId, fileName = it, createdOn = LocalDate.now(clock)))
        }
    }

    suspend fun deleteAllFor(owner: AttachmentOwner, ownerId: Long) {
        dao.getFor(owner, ownerId).forEach { delete(it) }
    }

    private suspend fun delete(attachment: AttachmentEntity) {
        dao.delete(attachment)
        withContext(Dispatchers.IO) { file(attachment.fileName).delete() }
    }

    /** Borra fotos que quedaron sin registro (por ejemplo, de un formulario que se canceló). */
    suspend fun deleteOrphans() = withContext(Dispatchers.IO) {
        val used = dao.getAll().map { it.fileName }.toSet()
        photosDir.listFiles()?.filter { it.name !in used && it.lastModified() < System.currentTimeMillis() - ORPHAN_AGE_MS }
            ?.forEach { it.delete() }
    }

    private fun decode(uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return requireNotNull(context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }) {
            "No se pudo leer la imagen"
        }
    }

    companion object {
        const val PHOTOS_DIR = "photos"
        private const val MAX_SIDE = 2000
        private const val JPEG_QUALITY = 85
        private const val ORPHAN_AGE_MS = 24L * 60 * 60 * 1000
    }
}
