package com.billp.onepiecetcgmanager.data.scanner

import android.graphics.Bitmap
import com.billp.onepiecetcgmanager.domain.model.RecognizedText

/** A photo taken by the scanner. It is decoded only when recognition runs, off the main thread. */
interface CapturedPhoto {

    /** The clockwise rotation, in degrees, that turns the decoded image upright. */
    val rotationDegrees: Int

    fun decode(): Bitmap
}

/** Reads the text on a photographed card. */
interface CardTextRecognizer {

    /**
     * Returns the text lines inside the card frame of [photo], in reading order. The text is
     * uncertain evidence, not a card identity. Throws when recognition fails.
     */
    suspend fun recognize(photo: CapturedPhoto): RecognizedText
}
