package com.billp.onepiecetcgmanager.data.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billp.onepiecetcgmanager.domain.model.CardNumberParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the bundled ML Kit models on drawn card text. */
@RunWith(AndroidJUnit4::class)
class MlKitCardTextRecognizerTest {

    private val recognizer = MlKitCardTextRecognizer(Dispatchers.Default)

    @Test
    fun readsEnglishCardText() = runTest {
        val text = recognizer.recognize(photoOf("Roronoa Zoro", "OP01-025"))

        assertTrue(text.lines.toString(), text.lines.any { it.contains("Roronoa Zoro") })
        assertEquals(listOf("OP01-025"), CardNumberParser.parse(text))
    }

    @Test
    fun readsJapaneseCardText() = runTest {
        val text = recognizer.recognize(photoOf("ロロノア・ゾロ", "OP01-025"))

        assertTrue(text.lines.toString(), text.hasJapaneseScript)
        assertEquals(listOf("OP01-025"), CardNumberParser.parse(text))
    }

    @Test
    fun turnsARotatedPhotoUpright() = runTest {
        val upright = drawCard("Roronoa Zoro", "OP01-025")
        // The sensor image as a phone held upright delivers it: needing 90° clockwise to be upright.
        val sideways = Bitmap.createBitmap(
            upright, 0, 0, upright.width, upright.height, Matrix().apply { postRotate(-90f) }, true,
        )

        val text = recognizer.recognize(TestPhoto(sideways, rotationDegrees = 90))

        assertEquals(listOf("OP01-025"), CardNumberParser.parse(text))
    }

    @Test
    fun aBlankPhotoHasNoText() = runTest {
        val text = recognizer.recognize(photoOf())

        assertTrue(text.lines.toString(), text.lines.isEmpty())
    }

    private fun photoOf(vararg lines: String) = TestPhoto(drawCard(*lines), rotationDegrees = 0)

    /** An upright 3:4 photo with [lines] drawn inside the card frame. */
    private fun drawCard(vararg lines: String): Bitmap {
        val bitmap = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 56f
        }
        lines.forEachIndexed { index, line -> canvas.drawText(line, 200f, 400f + index * 160f, paint) }
        return bitmap
    }

    private class TestPhoto(private val bitmap: Bitmap, override val rotationDegrees: Int) : CapturedPhoto {
        override fun decode(): Bitmap = bitmap
    }
}
