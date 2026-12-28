package com.example

import com.example.ui.util.DriveImageCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCompatUnitTest {

    @Test
    fun extractDriveFileId_supportsThumbnailViewAndLh3Urls() {
        assertEquals(
            "abc123_XYZ-9",
            DriveImageCompat.extractDriveFileId("https://drive.google.com/thumbnail?id=abc123_XYZ-9&sz=w1600")
        )
        assertEquals(
            "abc123_XYZ-9",
            DriveImageCompat.extractDriveFileId("https://drive.google.com/file/d/abc123_XYZ-9/view?usp=sharing")
        )
        assertEquals(
            "abc123_XYZ-9",
            DriveImageCompat.extractDriveFileId("https://lh3.googleusercontent.com/d/abc123_XYZ-9=w1200")
        )
        assertEquals(
            "abc123_XYZ-9",
            DriveImageCompat.extractDriveFileId("https://drive.google.com/uc?export=view&id=abc123_XYZ-9")
        )
        assertNull(DriveImageCompat.extractDriveFileId("https://example.com/photo.jpg"))
        assertNull(DriveImageCompat.extractDriveFileId(""))
    }

    @Test
    fun candidateUrls_returnsOrderedFallbacksForDriveLinks() {
        val raw = "https://drive.google.com/file/d/FILE_ID_123/view"
        val candidates = DriveImageCompat.candidateUrls(raw, width = 1280)
        assertEquals(4, candidates.size)
        assertEquals("https://drive.google.com/thumbnail?id=FILE_ID_123&sz=w1280", candidates[0])
        assertEquals("https://lh3.googleusercontent.com/d/FILE_ID_123=w1280", candidates[1])
        assertEquals("https://drive.google.com/uc?export=view&id=FILE_ID_123", candidates[2])
        assertEquals(raw, candidates[3])
    }

    @Test
    fun externalViewUrl_convertsThumbnailToDriveFileView() {
        val thumb = "https://drive.google.com/thumbnail?id=FILE_999&sz=w1600"
        assertEquals(
            "https://drive.google.com/file/d/FILE_999/view",
            DriveImageCompat.externalViewUrl(thumb)
        )
        assertTrue(DriveImageCompat.candidateUrls("").isEmpty())
    }
}
