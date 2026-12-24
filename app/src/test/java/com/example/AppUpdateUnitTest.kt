package com.example

import com.example.update.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateUnitTest {

    @Test
    fun normalizeVersionStripsPrefixWhitespaceAndBuildMetadata() {
        assertEquals("1.2.3", AppUpdateManager.normalizeVersion("v1.2.3"))
        assertEquals("2.0", AppUpdateManager.normalizeVersion(" V2.0 "))
        assertEquals("1.0.1", AppUpdateManager.normalizeVersion("v1.0.1+build42"))
        assertEquals("1.3-beta", AppUpdateManager.normalizeVersion("v1.3-beta"))
    }

    @Test
    fun compareVersionsHandlesNumericSegmentsAndPreRelease() {
        assertTrue(AppUpdateManager.isNewerVersion("1.0", "v1.1"))
        assertTrue(AppUpdateManager.isNewerVersion("1.0", "v1.0.1"))
        assertTrue(AppUpdateManager.isNewerVersion("1.9", "v1.10"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0", "v1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0.0", "v1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.2", "v1.1.9"))
        assertTrue(AppUpdateManager.compareVersions("1.1", "1.1-beta") > 0)
        assertTrue(AppUpdateManager.isNewerVersion("1.1-beta", "v1.1"))
    }

    @Test
    fun parseLatestReleaseJsonSelectsApkAssetCorrectly() {
        val json = """
            {
              "tag_name": "v1.2.0",
              "name": "Kramat Inget 1.2.0",
              "body": "- Tambah fitur cek update otomatis\n- Perbaikan bug ringan",
              "draft": false,
              "published_at": "2026-12-24T10:15:00Z",
              "html_url": "https://github.com/ariana-art/Aplikasi_Kramat_Inget/releases/tag/v1.2.0",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 120,
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "size": 15728640,
                  "browser_download_url": "https://example.com/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateManager.parseLatestReleaseJson(json)
        assertNotNull(release)
        assertEquals("v1.2.0", release!!.tagName)
        assertEquals("1.2.0", release.versionName)
        assertEquals("Kramat Inget 1.2.0", release.title)
        assertEquals("app-debug.apk", release.apkFileName)
        assertEquals("https://example.com/app-debug.apk", release.apkDownloadUrl)
        assertEquals(15728640L, release.apkSizeBytes)
    }

    @Test
    fun parseLatestReleaseJsonPrefersReleaseApkAndIgnoresDrafts() {
        val json = """
            {
              "tag_name": "v2.0",
              "draft": false,
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 1000,
                  "browser_download_url": "https://example.com/app-debug.apk"
                },
                {
                  "name": "kramat-inget-release.apk",
                  "size": 2000,
                  "browser_download_url": "https://example.com/kramat-inget-release.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateManager.parseLatestReleaseJson(json)
        assertNotNull(release)
        assertEquals("kramat-inget-release.apk", release!!.apkFileName)

        val draftJson = """{"tag_name": "v9.9", "draft": true, "assets": []}"""
        assertNull(AppUpdateManager.parseLatestReleaseJson(draftJson))
        assertNull(AppUpdateManager.parseLatestReleaseJson("not json"))
    }

    @Test
    fun parseLatestReleaseJsonHandlesReleaseWithoutApkAsset() {
        val json = """
            {
              "tag_name": "v1.1",
              "name": "Release Notes Only",
              "draft": false,
              "assets": []
            }
        """.trimIndent()

        val release = AppUpdateManager.parseLatestReleaseJson(json)
        assertNotNull(release)
        assertNull(release!!.apkDownloadUrl)
        assertEquals("1.1", release.versionName)
    }

    @Test
    fun sanitizeApkFileNameRemovesUnsafeCharacters() {
        assertEquals(
            "app-debug.apk",
            AppUpdateManager.sanitizeApkFileName("../evil/app-debug.apk", "1.1")
        )
        assertEquals(
            "Aplikasi-Kramat-Inget-v1.1.apk",
            AppUpdateManager.sanitizeApkFileName(null, "1.1")
        )
    }

    @Test
    fun formatFileSizeFormatsMbKbAndBytes() {
        assertEquals("", AppUpdateManager.formatFileSize(0L))
        assertEquals("512 B", AppUpdateManager.formatFileSize(512L))
        assertTrue(AppUpdateManager.formatFileSize(1024L * 1024L).contains("MB"))
        assertTrue(AppUpdateManager.formatFileSize(2048L).contains("KB"))
    }
}
