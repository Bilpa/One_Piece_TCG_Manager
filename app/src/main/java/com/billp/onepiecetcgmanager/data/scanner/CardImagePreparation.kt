package com.billp.onepiecetcgmanager.data.scanner

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The aspect ratio of the scanner's preview and photos, width over height when upright. */
const val SCANNER_PHOTO_ASPECT_RATIO = 3f / 4f

/** The card frame's width as a share of the upright photo's width; the preview draws the same frame. */
const val CARD_FRAME_WIDTH_FRACTION = 0.75f

/** A card's height over its width (63 × 88 mm). */
const val CARD_HEIGHT_TO_WIDTH = 88f / 63f

/** Extra room around the card frame, as a share of the frame's size, so a loosely held card is kept. */
private const val CROP_MARGIN_FRACTION = 0.1f

/** The longest side of the image passed to text recognition, in pixels. */
internal const val MAX_RECOGNITION_SIDE = 2048

/** A rectangle within an image, in pixels. */
internal data class PixelRegion(val left: Int, val top: Int, val width: Int, val height: Int)

/** The size of the card frame, centered in its image. */
data class CardFrameSize(val width: Float, val height: Float)

/**
 * The card frame in an upright image of [width] × [height]: [CARD_FRAME_WIDTH_FRACTION] of the width,
 * shaped like a card, and no taller than the image. The preview draws this frame and the photo is
 * cropped around it, so both must use this function.
 */
fun cardFrameSize(width: Float, height: Float): CardFrameSize {
    val frameWidth = width * CARD_FRAME_WIDTH_FRACTION
    val frameHeight = frameWidth * CARD_HEIGHT_TO_WIDTH
    return if (frameHeight <= height) {
        CardFrameSize(frameWidth, frameHeight)
    } else {
        CardFrameSize(height / CARD_HEIGHT_TO_WIDTH, height)
    }
}

/**
 * The region of an upright photo of [width] × [height] pixels to read: the centered card frame plus a
 * margin, kept within the photo.
 */
internal fun cardRegion(width: Int, height: Int): PixelRegion {
    val frame = cardFrameSize(width.toFloat(), height.toFloat())
    val regionWidth = min(width, (frame.width * (1 + 2 * CROP_MARGIN_FRACTION)).roundToInt())
    val regionHeight = min(height, (frame.height * (1 + 2 * CROP_MARGIN_FRACTION)).roundToInt())
    return PixelRegion(
        left = (width - regionWidth) / 2,
        top = (height - regionHeight) / 2,
        width = regionWidth,
        height = regionHeight,
    )
}

/**
 * Maps [upright], a region of the photo turned upright, back to the decoded image of
 * [sourceWidth] × [sourceHeight] pixels that needs [rotationDegrees] clockwise to be upright.
 */
internal fun sourceRegion(
    upright: PixelRegion,
    sourceWidth: Int,
    sourceHeight: Int,
    rotationDegrees: Int,
): PixelRegion = when (normalizedRotation(rotationDegrees)) {
    90 -> PixelRegion(
        left = upright.top,
        top = sourceHeight - upright.left - upright.width,
        width = upright.height,
        height = upright.width,
    )
    180 -> PixelRegion(
        left = sourceWidth - upright.left - upright.width,
        top = sourceHeight - upright.top - upright.height,
        width = upright.width,
        height = upright.height,
    )
    270 -> PixelRegion(
        left = sourceWidth - upright.top - upright.height,
        top = upright.left,
        width = upright.height,
        height = upright.width,
    )
    else -> upright
}

/** The scale that fits a region of [width] × [height] within [MAX_RECOGNITION_SIDE]; never enlarges. */
internal fun recognitionScale(width: Int, height: Int): Float =
    min(1f, MAX_RECOGNITION_SIDE.toFloat() / max(width, height))

/** Turns [photo] upright, crops it to the card frame and scales it down in one step. */
internal fun prepareForRecognition(photo: Bitmap, rotationDegrees: Int): Bitmap {
    val rotation = normalizedRotation(rotationDegrees)
    val turned = rotation == 90 || rotation == 270
    val upright = cardRegion(
        width = if (turned) photo.height else photo.width,
        height = if (turned) photo.width else photo.height,
    )
    val source = sourceRegion(upright, photo.width, photo.height, rotation)
    val scale = recognitionScale(upright.width, upright.height)
    val matrix = Matrix().apply {
        postRotate(rotation.toFloat())
        postScale(scale, scale)
    }
    return Bitmap.createBitmap(photo, source.left, source.top, source.width, source.height, matrix, true)
}

private fun normalizedRotation(degrees: Int): Int = ((degrees % 360) + 360) % 360
