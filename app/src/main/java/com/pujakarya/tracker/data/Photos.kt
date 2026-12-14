package com.pujakarya.tracker.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Profile photos. They live in the owner's Drive; the phone keeps a copy of each one it has shown,
 * named by its Drive ID, so a photo is downloaded once and a new photo simply gets a new ID.
 */
object Photos {
    private lateinit var backend: Backend
    private lateinit var dir: File
    private val locks = mutableMapOf<String, Mutex>()

    fun init(backend: Backend, cacheDir: File) {
        this.backend = backend
        dir = File(cacheDir, "avatars").apply { mkdirs() }
    }

    /** The photo as a local file, downloading it the first time. Null when there is no photo or it can't be fetched. */
    suspend fun file(id: String): File? {
        if (id.isBlank() || !::dir.isInitialized) return null
        val f = File(dir, id.filter { it.isLetterOrDigit() || it == '-' || it == '_' } + ".jpg")
        if (f.length() > 0) return f
        val lock = synchronized(locks) { locks.getOrPut(id) { Mutex() } }
        return lock.withLock {
            if (f.length() > 0) return@withLock f
            runCatching {
                val bytes = backend.photo(id)
                withContext(Dispatchers.IO) { f.writeBytes(bytes) }
                f
            }.getOrNull()
        }
    }

    /** Keeps the bytes just uploaded, so the new photo shows at once. */
    fun remember(id: String, jpeg: ByteArray) {
        if (id.isNotBlank() && ::dir.isInitialized) runCatching { File(dir, "$id.jpg").writeBytes(jpeg) }
    }

    /** Reads a picked image, crops the middle square and makes a small JPEG (about 30 KB) for upload. */
    suspend fun prepare(resolver: ContentResolver, uri: Uri, size: Int = 320): ByteArray = withContext(Dispatchers.IO) {
        val src: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val s = info.size
                val scale = (size * 2f / minOf(s.width, s.height)).coerceAtMost(1f)
                d.setTargetSize((s.width * scale).toInt().coerceAtLeast(1), (s.height * scale).toInt().coerceAtLeast(1))
            }
        } else {
            @Suppress("DEPRECATION")
            resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) } ?: error("Could not read the image.")
        }
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, size, size, true)
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }
}
