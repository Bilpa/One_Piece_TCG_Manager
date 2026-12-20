package com.billp.onepiecetcgmanager.data.scanner

import com.billp.onepiecetcgmanager.core.common.di.DefaultDispatcher
import com.billp.onepiecetcgmanager.domain.model.RecognizedText
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Reads card text with the on-device ML Kit models bundled in the app, so scanning works offline.
 * The Latin and Japanese models both read the photo and their lines are merged. The clients live as
 * long as the app, so the models load once.
 */
@Singleton
class MlKitCardTextRecognizer @Inject constructor(
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : CardTextRecognizer {

    private val latinRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val japaneseRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
    }

    override suspend fun recognize(photo: CapturedPhoto): RecognizedText {
        val image = withContext(defaultDispatcher) {
            InputImage.fromBitmap(prepareForRecognition(photo.decode(), photo.rotationDegrees), 0)
        }
        return coroutineScope {
            val latin = async { latinRecognizer.process(image).await() }
            val japanese = async { japaneseRecognizer.process(image).await() }
            RecognizedText(mergeRecognizedLines(latin.await().lines(), japanese.await().lines()))
        }
    }
}

/**
 * The [latin] lines, then the [japanese] lines that the Latin model did not already read. Blank lines
 * are dropped and the rest are trimmed.
 */
internal fun mergeRecognizedLines(latin: List<String>, japanese: List<String>): List<String> =
    (latin + japanese).map(String::trim).filter(String::isNotEmpty).distinct()

private fun Text.lines(): List<String> = textBlocks.flatMap { block -> block.lines.map { it.text } }

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    addOnCanceledListener { continuation.cancel() }
}
