package com.rkfsociety.sweetcolony

import java.net.URI
import org.junit.Assert.*
import org.junit.Test

class UpdateProtocolTest {
    private val digest = "a".repeat(64)
    private val cert = "b".repeat(64)
    private val commit = "c".repeat(40)
    private val json = """{
        "version": "0.2.0", "version_code": 2, "size": 123,
        "digest": "sha256:$digest", "source_commit": "$commit"
    }"""
    private val installed = ApkIdentity("com.rkfsociety.sweetcolony", "0.1.0", 1, setOf(cert))
    private fun rejects(block: () -> Unit) = assertTrue(runCatching(block).isFailure)

    @Test
    fun metadataIsStrictAndDerivesItsOwnFixedApkUrl() {
        val release = parseReleaseMetadata(json)
        assertEquals("0.2.0", release.version)
        assertEquals(2L, release.versionCode)
        assertEquals(123L, release.size)
        assertEquals(digest, release.sha256)
        assertEquals(commit, release.sourceCommit)
        assertEquals(
            "https://github.com/rkfsociety/SweetColony/releases/download/sweetcolony-v0.2.0/SweetColony.apk",
            release.apkUrl,
        )
        assertTrue(isNewerRelease(release, installed))
        val withCert = parseReleaseMetadata(json.replace("}", """, "certificate_sha256": "$cert"}"""))
        assertEquals(cert, withCert.certificateSha256)
        rejects { parseReleaseMetadata(json.replace("0.2.0", "v0.2.0")) }
        rejects { parseReleaseMetadata(json.replace("0.2.0", "00.2.0")) }
        rejects { parseReleaseMetadata(json.replace("0.2.0", "../0.2.0")) }
        rejects { parseReleaseMetadata(json.replace("\"version_code\": 2", "\"version_code\": \"2\"")) }
        rejects { parseReleaseMetadata(json.replace("version_code\": 2", "version_code\": 0")) }
        rejects { parseReleaseMetadata(json.replace("size\": 123", "size\": 999999999999")) }
        rejects { parseReleaseMetadata(json.replace("sha256:$digest", "sha256:bad")) }
        rejects { parseReleaseMetadata(json.replace(commit, "not-a-commit")) }
        rejects { parseReleaseMetadata(json.replace("}", """, "apk_url": "https://bad.example/x.apk"}""")) }
        rejects { parseReleaseMetadata(json.replace("}", """, "version_code": 3}""")) }
        rejects { parseReleaseMetadata(json.replace("}", """, "certificate_sha256": "bad"}""")) }
        rejects { parseReleaseMetadata("{}") }
        rejects { parseReleaseMetadata(json.replace("\"version_code\": 2", "\"version_code\": true")) }
        rejects { parseReleaseMetadata(json.replace("\"sha256:$digest\"", "null")) }
        rejects { parseReleaseMetadata(json.replace("\"size\": 123", "\"size\": 1.5")) }
        rejects { parseReleaseMetadata(json.replace("\"size\": 123", "\"size\": -1")) }
        rejects { parseReleaseMetadata(json.replace("\"version_code\": 2", "\"version_code\": 02")) }
        rejects { parseReleaseMetadata(json + ";") }
        val upperDigestRelease = parseReleaseMetadata(json.replace(digest, digest.uppercase()))
        assertEquals(digest, upperDigestRelease.sha256)
        verifyPayload(upperDigestRelease, upperDigestRelease.size, digest.uppercase())
    }

    @Test
    fun payloadAndInstalledIdentityMustBothMatchBeforeInstall() {
        val release = parseReleaseMetadata(json)
        verifyPayload(release, release.size, release.sha256)
        rejects { verifyPayload(release, release.size - 1, release.sha256) }
        rejects { verifyPayload(release, release.size, "d".repeat(64)) }
        val candidate = installed.copy(versionName = release.version, versionCode = release.versionCode)
        verifyApkIdentity(release, installed, candidate)
        rejects { verifyApkIdentity(release, installed, candidate.copy(packageName = "other.package")) }
        rejects { verifyApkIdentity(release, installed, candidate.copy(versionName = "0.3.0")) }
        rejects { verifyApkIdentity(release, installed, candidate.copy(versionCode = 3)) }
        rejects { verifyApkIdentity(release, installed, candidate.copy(signerDigests = setOf("d".repeat(64)))) }
        rejects { verifyApkIdentity(release, installed, candidate.copy(signerDigests = emptySet())) }
        rejects { verifyApkIdentity(release, installed, candidate.copy(signerDigests = setOf(cert, digest))) }
        rejects { verifyApkIdentity(release.copy(certificateSha256 = digest), installed, candidate) }
        assertFalse(isNewerRelease(release, installed.copy(versionName = release.version, versionCode = 2)))
        rejects { isNewerRelease(release, installed.copy(versionName = "0.3.0")) }
        rejects { verifyApkIdentity(release, installed.copy(versionCode = 3), candidate) }
    }

    @Test
    fun onlyFixedHttpsHostsAndRepositoryPathsCanBeFollowed() {
        requireUpdateUri(URI(UPDATE_MANIFEST_URL))
        requireUpdateUri(URI("https://release-assets.githubusercontent.com/asset?signature=temporary"))
        requireUpdateUri(URI("https://objects.githubusercontent.com/asset"))
        for (invalid in listOf(
            "http://github.com/rkfsociety/SweetColony/releases/latest/download/latest.json",
            "https://github.com.evil.example/rkfsociety/SweetColony/releases/x",
            "https://evil.example/asset",
            "https://token@github.com/rkfsociety/SweetColony/releases/x",
            "https://github.com:8443/rkfsociety/SweetColony/releases/x",
            "https://github.com/other/project/releases/x",
            "https://github.com/rkfsociety/SweetColony/releases/../other",
            "https://github.com/rkfsociety/SweetColony/releases/x#fragment",
        )) rejects { requireUpdateUri(URI(invalid)) }
    }

    @Test
    fun unparsableInstalledVersionIsSimplyNotNewer() {
        val release = parseReleaseMetadata(json)
        // Установленная версия «beta» не парсится как X.Y.Z: штатно возвращаем
        // false без исключения, даже если манифест новее по versionCode.
        assertFalse(isNewerRelease(release, installed.copy(versionName = "beta")))
        assertFalse(isNewerRelease(release, installed.copy(versionName = "")))
        assertFalse(isNewerRelease(release, installed.copy(versionName = "0.2")))
        // Валидная старая версия по-прежнему проходит через ветку сравнения и даёт true.
        assertTrue(isNewerRelease(release, installed.copy(versionName = "0.1.0")))
        // Валидная более новая установленная версия по-прежнему запрещена требованием.
        rejects { isNewerRelease(release, installed.copy(versionName = "0.3.0")) }
    }
}
