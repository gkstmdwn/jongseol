package com.example.privacygalleryscanner.data.media

import android.net.Uri

data class GalleryImage(
    val mediaId: Long,
    val uri: Uri,
    val dateAdded: Long,
)
