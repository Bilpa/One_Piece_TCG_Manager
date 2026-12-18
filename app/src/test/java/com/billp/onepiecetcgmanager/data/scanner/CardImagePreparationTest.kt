package com.billp.onepiecetcgmanager.data.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardImagePreparationTest {

    @Test
    fun theCardRegionIsTheCenteredFramePlusAMargin() {
        val region = cardRegion(width = 3000, height = 4000)

        // The frame is 2250 × 3143 px; a 10 % margin on each side makes 2700 × 3771 px.
        assertEquals(PixelRegion(left = 150, top = 114, width = 2700, height = 3771), region)
    }

    @Test
    fun theCardRegionStaysWithinAWidePhoto() {
        val region = cardRegion(width = 4000, height = 3000)

        assertEquals(0, region.top)
        assertEquals(3000, region.height)
        assertTrue(region.left > 0 && region.left + region.width <= 4000)
    }

    @Test
    fun uprightRegionsMapBackToTheDecodedImage() {
        // The decoded image is 400 × 300 px; turned upright by 90° or 270° it becomes 300 × 400 px.
        val upright = PixelRegion(left = 10, top = 20, width = 100, height = 200)

        assertEquals(upright, sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = 0))
        assertEquals(
            PixelRegion(left = 20, top = 190, width = 200, height = 100),
            sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = 90),
        )
        assertEquals(
            PixelRegion(left = 180, top = 10, width = 200, height = 100),
            sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = 270),
        )
        assertEquals(
            PixelRegion(left = 290, top = 80, width = 100, height = 200),
            sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = 180),
        )
        assertEquals(
            sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = 270),
            sourceRegion(upright, sourceWidth = 400, sourceHeight = 300, rotationDegrees = -90),
        )
    }

    @Test
    fun largeRegionsAreScaledDownAndSmallOnesAreKept() {
        assertEquals(0.5f, recognitionScale(width = 3000, height = 4096), 0f)
        assertEquals(1f, recognitionScale(width = 900, height = 1200), 0f)
    }

    @Test
    fun linesFromBothModelsAreMergedOnce() {
        val merged = mergeRecognizedLines(
            latin = listOf("Roronoa Zoro ", "OP01-025", " "),
            japanese = listOf("ロロノア・ゾロ", "OP01-025"),
        )

        assertEquals(listOf("Roronoa Zoro", "OP01-025", "ロロノア・ゾロ"), merged)
    }
}
