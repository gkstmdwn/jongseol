package com.example.privacygalleryscanner.data.media

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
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
}
