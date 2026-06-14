package com.example.privacygalleryscanner.domain

import android.graphics.Bitmap
import android.net.Uri
import com.example.privacygalleryscanner.data.media.MediaRepository

class SaveMaskedImageUseCase(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(sourceUri: Uri, bitmap: Bitmap): Uri {
        return mediaRepository.saveMaskedImage(sourceUri, bitmap)
    }
}
