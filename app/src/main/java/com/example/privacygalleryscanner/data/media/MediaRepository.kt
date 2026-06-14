package com.example.privacygalleryscanner.data.media

import android.graphics.Bitmap
import android.net.Uri

interface MediaRepository {
    suspend fun getImagesAddedAfter(lastMediaId: Long): List<GalleryImage>
    suspend fun saveMaskedImage(sourceUri: Uri, bitmap: Bitmap): Uri
}
