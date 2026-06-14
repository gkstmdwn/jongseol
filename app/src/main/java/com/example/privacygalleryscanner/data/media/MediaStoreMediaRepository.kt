package com.example.privacygalleryscanner.data.media

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreMediaRepository(
    context: Context,
) : MediaRepository {
    private val appContext = context.applicationContext

    override suspend fun getImagesAddedAfter(lastMediaId: Long): List<GalleryImage> = withContext(Dispatchers.IO) {
        val images = mutableListOf<GalleryImage>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Images.Media._ID} > ?"
        val selectionArgs = arrayOf(lastMediaId.toString())
        val sortOrder = "${MediaStore.Images.Media._ID} ASC"

        appContext.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val mediaId = cursor.getLong(idColumn)
                images += GalleryImage(
                    mediaId = mediaId,
                    uri = ContentUris.withAppendedId(collection, mediaId),
                    dateAdded = cursor.getLong(dateAddedColumn),
                )
            }
        }

        images
    }

    override suspend fun saveMaskedImage(sourceUri: Uri, bitmap: Bitmap): Uri = withContext(Dispatchers.IO) {
        val sourceMetadata = readSourceMetadata(sourceUri)
        val outputFormat = sourceMetadata.mimeType.toOutputFormat()
        val outputMimeType = outputFormat.mimeType
        val outputName = sourceMetadata.displayName.toMaskedDisplayName(outputFormat.extension)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, outputName)
            put(MediaStore.Images.Media.MIME_TYPE, outputMimeType)
            put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
            put(MediaStore.Images.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/PrivacyGalleryScanner",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = appContext.contentResolver
        val outputUri = resolver.insert(collection, values)
            ?: throw IOException("Unable to create MediaStore entry.")

        runCatching {
            resolver.openOutputStream(outputUri).use { outputStream ->
                if (outputStream == null) throw IOException("Unable to open image output stream.")
                val saved = bitmap.compress(outputFormat.compressFormat, outputFormat.quality, outputStream)
                if (!saved) throw IOException("Unable to encode masked image.")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completeValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(outputUri, completeValues, null, null)
            }
        }.onFailure {
            resolver.delete(outputUri, null, null)
        }.getOrThrow()

        outputUri
    }

    private fun readSourceMetadata(sourceUri: Uri): SourceImageMetadata {
        val projection = arrayOf(
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
        )

        appContext.contentResolver.query(
            sourceUri,
            projection,
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val displayNameColumn = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeTypeColumn = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                return SourceImageMetadata(
                    displayName = cursor.getStringOrNull(displayNameColumn),
                    mimeType = cursor.getStringOrNull(mimeTypeColumn),
                )
            }
        }

        return SourceImageMetadata(
            displayName = sourceUri.lastPathSegment,
            mimeType = appContext.contentResolver.getType(sourceUri),
        )
    }

    private fun String?.toMaskedDisplayName(extension: String): String {
        val fallbackName = "image"
        val safeName = this
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: fallbackName
        val baseName = safeName.substringBeforeLast('.', safeName)
        return "${baseName}_MASKED.$extension"
    }

    private fun String?.toOutputFormat(): OutputFormat {
        return when (this?.lowercase()) {
            "image/png" -> OutputFormat.Png
            else -> OutputFormat.Jpeg
        }
    }

    private fun android.database.Cursor.getStringOrNull(columnIndex: Int): String? {
        return if (columnIndex >= 0 && !isNull(columnIndex)) getString(columnIndex) else null
    }

    private data class SourceImageMetadata(
        val displayName: String?,
        val mimeType: String?,
    )

    private sealed class OutputFormat(
        val compressFormat: Bitmap.CompressFormat,
        val mimeType: String,
        val extension: String,
        val quality: Int,
    ) {
        data object Jpeg : OutputFormat(
            compressFormat = Bitmap.CompressFormat.JPEG,
            mimeType = "image/jpeg",
            extension = "jpg",
            quality = JPEG_QUALITY,
        )

        data object Png : OutputFormat(
            compressFormat = Bitmap.CompressFormat.PNG,
            mimeType = "image/png",
            extension = "png",
            quality = PNG_QUALITY,
        )
    }

    private companion object {
        const val JPEG_QUALITY = 95
        const val PNG_QUALITY = 100
    }
}
