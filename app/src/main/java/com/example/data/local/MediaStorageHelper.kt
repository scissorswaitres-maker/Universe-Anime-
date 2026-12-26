package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Safely persists media selected from the zero-permission Android Photo/Video Picker.
 * Tries persistable URI permission first; if the provider does not allow persistence,
 * copies the stream into app-private storage using a random UUID filename confined
 * strictly to filesDir/admin_media.
 */
object MediaStorageHelper {
    private const val MEDIA_DIR_NAME = "admin_media"
    private const val MAX_POSTER_BYTES = 15L * 1024L * 1024L // 15 MB
    private const val MAX_VIDEO_BYTES = 500L * 1024L * 1024L // 500 MB

    suspend fun persistPickedMedia(
        context: Context,
        sourceUri: Uri,
        isVideo: Boolean,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // Prefer zero-copy persistable permission whenever supported by the provider
        val persisted = runCatching {
            resolver.takePersistableUriPermission(
                sourceUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)

        if (persisted) {
            return@withContext Result.success(sourceUri)
        }

        // Fallback: copy into confined app-private directory so playback survives restarts
        runCatching {
            val baseDir = File(context.filesDir, MEDIA_DIR_NAME).apply { mkdirs() }
            val ext = if (isVideo) {
                val mime = resolver.getType(sourceUri).orEmpty()
                when {
                    mime.contains("webm") -> "webm"
                    mime.contains("mkv") || mime.contains("matroska") -> "mkv"
                    else -> "mp4"
                }
            } else {
                val mime = resolver.getType(sourceUri).orEmpty()
                if (mime.contains("png")) "png" else "jpg"
            }

            val dest = File(baseDir, "${UUID.randomUUID()}.$ext")
            val baseCanonical = baseDir.canonicalPath + File.separator
            if (!dest.canonicalPath.startsWith(baseCanonical)) {
                throw SecurityException("Jalur penyimpanan tidak valid.")
            }

            val maxBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_POSTER_BYTES
            var copied = 0L

            resolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        copied += read
                        if (copied > maxBytes) {
                            dest.delete()
                            throw IllegalStateException(
                                if (isVideo) "Ukuran video melebihi batas 500 MB."
                                else "Ukuran poster melebihi batas 15 MB."
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: throw IllegalStateException("File media tidak dapat dibaca dari perangkat.")

            if (copied == 0L) {
                dest.delete()
                throw IllegalStateException("File media kosong.")
            }

            Uri.fromFile(dest)
        }
    }

    fun deleteIfInternalFile(context: Context, uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme != "file") return
            val path = uri.path ?: return
            val baseDir = File(context.filesDir, MEDIA_DIR_NAME)
            val baseCanonical = baseDir.canonicalPath + File.separator
            val target = File(path)
            if (target.canonicalPath.startsWith(baseCanonical) && target.exists()) {
                target.delete()
            }
        }
    }
}
