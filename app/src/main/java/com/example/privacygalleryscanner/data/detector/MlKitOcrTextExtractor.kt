package com.example.privacygalleryscanner.data.detector

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.tasks.await

class MlKitOcrTextExtractor(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val recognizer = TextRecognition.getClient(
        KoreanTextRecognizerOptions.Builder().build(),
    )

    suspend fun extractText(uri: Uri): String {
        val image = InputImage.fromFilePath(appContext, uri)
        return recognizer.process(image).await().text.orEmpty()
    }
}
