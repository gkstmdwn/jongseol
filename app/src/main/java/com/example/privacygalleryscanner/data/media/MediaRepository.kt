package com.example.privacygalleryscanner.data.media

interface MediaRepository {
    suspend fun getImagesAddedAfter(lastMediaId: Long): List<GalleryImage>
}
