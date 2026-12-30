package dev.calarm.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test
    fun `semantic version comparator normalizes v prefix debug suffix and build metadata`() {
        assertTrue(AppVersionComparator.isNewer("v0.2.0", "0.1.0-debug"))
        assertTrue(AppVersionComparator.isNewer("0.1.1", "0.1.0-debug"))
        assertTrue(AppVersionComparator.isNewer("v1.0.0", "0.9.9"))
        assertTrue(AppVersionComparator.isNewer("0.2", "0.1.9"))

        assertFalse(AppVersionComparator.isNewer("v0.1.0", "0.1.0-debug"))
        assertFalse(AppVersionComparator.isNewer("0.1.0", "0.2.0"))
        assertFalse(AppVersionComparator.isNewer("not-a-version", "0.1.0"))
        assertFalse(AppVersionComparator.isNewer("v0.2.0+99", "0.2.0"))

        assertEquals("0.2.0", AppVersionComparator.normalize("v0.2.0+42"))
        assertEquals("0.1.0", AppVersionComparator.normalize("0.1.0-debug+17"))
        assertEquals("0.2.0-rc.1", AppVersionComparator.normalize("V0.2.0-rc.1-DEBUG"))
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
    fun `github release parser selects matching debug or release apk asset and parses sha256 digest`() {
        val digestHex = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"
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
                  "size": 18500000,
                  "digest": "sha256:$digestHex"
                },
                {
                  "name": "calarm-v0.2.0-debug.apk",
                  "browser_download_url": "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/calarm-v0.2.0-debug.apk",
                  "size": 24100000,
                  "digest": "sha256:not-valid-hex"
                }
              ]
            }
        """.trimIndent()

        val forDebug = GitHubReleaseParser.parseLatestRelease(payload, preferDebugApk = true)
        assertNotNull(forDebug)
        assertEquals("0.2.0", forDebug!!.versionName)
        assertEquals("calarm-v0.2.0-debug.apk", forDebug.apkAssetName)
        assertEquals(24100000L, forDebug.apkSizeBytes)
        assertNull(forDebug.apkSha256)

        val forRelease = GitHubReleaseParser.parseLatestRelease(payload, preferDebugApk = false)
        assertNotNull(forRelease)
        assertEquals("calarm-v0.2.0-release.apk", forRelease!!.apkAssetName)
        assertEquals(18500000L, forRelease.apkSizeBytes)
        assertEquals(digestHex, forRelease.apkSha256)
    }

    @Test
    fun `github release parser skips drafts and rejects insecure or untrusted download links`() {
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
                  {"name":"bad.apk","browser_download_url":"http://insecure.example.com/bad.apk","size":1000},
                  {"name":"evil.apk","browser_download_url":"https://evil.example.com/evil.apk","size":1000}
                ]
              }
            ]
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseReleaseList(listJson, preferDebugApk = false)
        assertNotNull(parsed)
        assertEquals("v0.2.1", parsed!!.tagName)
        assertNull("Insecure and non-GitHub APK URLs must be rejected", parsed.apkDownloadUrl)
    }

    @Test
    fun `update url policy allows trusted github https hosts and blocks downgrades or foreign redirects`() {
        assertTrue(UpdateUrlPolicy.isTrustedHttpsUrl("https://api.github.com/repos/LoLyeah/Calarm/releases/latest"))
        assertTrue(UpdateUrlPolicy.isTrustedHttpsUrl("https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/app.apk"))
        assertTrue(UpdateUrlPolicy.isTrustedHttpsUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertTrue(UpdateUrlPolicy.isTrustedHttpsUrl("https://release-assets.githubusercontent.com/asset.apk"))

        assertFalse(UpdateUrlPolicy.isTrustedHttpsUrl("http://github.com/LoLyeah/Calarm/releases/download/v0.2.0/app.apk"))
        assertFalse(UpdateUrlPolicy.isTrustedHttpsUrl("https://evilgithub.com/app.apk"))
        assertFalse(UpdateUrlPolicy.isTrustedHttpsUrl("https://example.com/github.com/app.apk"))

        val relative = UpdateUrlPolicy.resolveRedirectUrl(
            baseUrl = "https://github.com/LoLyeah/Calarm/releases/latest",
            location = "/LoLyeah/Calarm/releases/tag/v0.2.0"
        )
        assertEquals("https://github.com/LoLyeah/Calarm/releases/tag/v0.2.0", relative)

        val cdnRedirect = UpdateUrlPolicy.resolveRedirectUrl(
            baseUrl = "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/app.apk",
            location = "https://objects.githubusercontent.com/release/app.apk"
        )
        assertEquals("https://objects.githubusercontent.com/release/app.apk", cdnRedirect)

        val httpDowngrade = UpdateUrlPolicy.resolveRedirectUrl(
            baseUrl = "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/app.apk",
            location = "http://objects.githubusercontent.com/release/app.apk"
        )
        assertNull(httpDowngrade)

        val untrustedRedirect = UpdateUrlPolicy.resolveRedirectUrl(
            baseUrl = "https://github.com/LoLyeah/Calarm/releases/download/v0.2.0/app.apk",
            location = "https://attacker.example.net/fake.apk"
        )
        assertNull(untrustedRedirect)
    }

    @Test
    fun `release notes formatter parses headings bullets and strips inline markdown syntax`() {
        val raw = """
            ## What's New
            ---
            - **Expressive UI** with `MaterialExpressiveTheme`
            * Added [Release Docs](https://github.com/LoLyeah/Calarm)
            Plain summary line with __emphasis__
        """.trimIndent()

        val lines = ReleaseNotesFormatter.parse(raw)
        assertEquals(4, lines.size)
        assertEquals(ReleaseNoteLine.Heading("What's New"), lines[0])
        assertEquals(ReleaseNoteLine.Bullet("Expressive UI with MaterialExpressiveTheme"), lines[1])
        assertEquals(ReleaseNoteLine.Bullet("Added Release Docs"), lines[2])
        assertEquals(ReleaseNoteLine.Paragraph("Plain summary line with emphasis"), lines[3])
    }

    @Test
    fun `update error state optionally retains release metadata for one-tap retry`() {
        val release = AppReleaseInfo(
            tagName = "v0.3.0",
            versionName = "0.3.0",
            releaseName = "Calarm v0.3.0",
            releaseNotes = "",
            htmlUrl = "https://github.com/LoLyeah/Calarm/releases/tag/v0.3.0",
            publishedAt = "",
            apkDownloadUrl = "https://github.com/LoLyeah/Calarm/releases/download/v0.3.0/app.apk",
            apkAssetName = "app.apk",
            apkSizeBytes = 12_000_000L
        )
        val retryableError = AppUpdateState.Error(message = "Timed out", release = release)
        assertEquals(release, retryableError.release)

        val genericError = AppUpdateState.Error(message = "Offline")
        assertNull(genericError.release)
    }
}
