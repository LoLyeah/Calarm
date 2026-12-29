package dev.calarm.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test
    fun `semantic version comparator normalizes v prefix and debug suffix`() {
        assertTrue(AppVersionComparator.isNewer("v0.2.0", "0.1.0-debug"))
        assertTrue(AppVersionComparator.isNewer("0.1.1", "0.1.0-debug"))
        assertTrue(AppVersionComparator.isNewer("v1.0.0", "0.9.9"))
        assertTrue(AppVersionComparator.isNewer("0.2", "0.1.9"))

        assertFalse(AppVersionComparator.isNewer("v0.1.0", "0.1.0-debug"))
        assertFalse(AppVersionComparator.isNewer("0.1.0", "0.2.0"))
        assertFalse(AppVersionComparator.isNewer("not-a-version", "0.1.0"))
    }

    @Test
    fun `semantic version comparator orders prereleases below stable`() {
        assertTrue(AppVersionComparator.isNewer("0.2.0-beta.1", "0.1.0"))
        assertTrue(AppVersionComparator.isNewer("0.2.0-beta.2", "0.2.0-beta.1"))
        assertTrue(AppVersionComparator.isNewer("0.2.0-rc.1", "0.2.0-beta.2"))
        assertTrue(AppVersionComparator.isNewer("0.2.0", "0.2.0-rc.1"))
        assertFalse(AppVersionComparator.isNewer("0.2.0-rc.1", "0.2.0"))
    }

    @Test
    fun `github release parser selects matching debug or release apk asset`() {
        val payload = """
            {
              "tag_name": "v0.2.0",
              "name": "Calarm v0.2.0",
              "body": "- Variable vibration patterns\n- Built-in update checker",
              "html_url": "https://github.com/LoLyeah/Calarm/releases/tag/v0.2.0",
              "published_at": "2026-12-30T06:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/SHA256SUMS.txt",
                  "size": 128
                },
                {
                  "name": "calarm-v0.2.0-release.apk",
                  "browser_download_url": "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/calarm-v0.2.0-release.apk",
                  "size": 18500000
                },
                {
                  "name": "calarm-v0.2.0-debug.apk",
                  "browser_download_url": "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/calarm-v0.2.0-debug.apk",
                  "size": 24100000
                }
              ]
            }
        """.trimIndent()

        val forDebug = GitHubReleaseParser.parseLatestRelease(payload, preferDebugApk = true)
        assertNotNull(forDebug)
        assertEquals("0.2.0", forDebug!!.versionName)
        assertEquals("calarm-v0.2.0-debug.apk", forDebug.apkAssetName)
        assertEquals(24100000L, forDebug.apkSizeBytes)

        val forRelease = GitHubReleaseParser.parseLatestRelease(payload, preferDebugApk = false)
        assertNotNull(forRelease)
        assertEquals("calarm-v0.2.0-release.apk", forRelease!!.apkAssetName)
        assertEquals(18500000L, forRelease.apkSizeBytes)
    }

    @Test
    fun `github release parser skips drafts and rejects non-https download links`() {
        val draftJson = """{"tag_name":"v9.9.9","draft":true,"assets":[]}"""
        assertNull(GitHubReleaseParser.parseLatestRelease(draftJson, preferDebugApk = true))

        val listJson = """
            [
              {"tag_name":"v0.3.0-draft","draft":true,"prerelease":false,"assets":[]},
              {"tag_name":"v0.3.0-beta.1","draft":false,"prerelease":true,"assets":[]},
              {
                "tag_name":"v0.2.1",
                "draft":false,
                "prerelease":false,
                "html_url":"https://github.com/LoLyeah/Calarm/releases/tag/v0.2.1",
                "assets":[
                  {"name":"bad.apk","browser_download_url":"http://insecure.example.com/bad.apk","size":1000}
                ]
              }
            ]
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseReleaseList(listJson, preferDebugApk = false)
        assertNotNull(parsed)
        assertEquals("v0.2.1", parsed!!.tagName)
        assertNull("Insecure HTTP APK URL must be rejected", parsed.apkDownloadUrl)
    }
}
