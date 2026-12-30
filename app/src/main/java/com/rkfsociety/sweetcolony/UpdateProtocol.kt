package com.rkfsociety.sweetcolony

import java.net.URI
import java.security.MessageDigest
import java.util.Locale

internal const val MAX_UPDATE_MANIFEST_BYTES = 16 * 1024
internal const val MAX_UPDATE_APK_BYTES = 256L * 1024 * 1024
internal const val UPDATE_MANIFEST_URL =
    "https://github.com/rkfsociety/SweetColony/releases/latest/download/latest.json"

internal data class ReleaseMetadata(
    val version: String,
    val versionCode: Long,
    val size: Long,
    val sha256: String,
    val sourceCommit: String,
    val certificateSha256: String? = null,
) {
    val apkUrl: String get() =
        "https://github.com/rkfsociety/SweetColony/releases/download/sweetcolony-v$version/SweetColony.apk"
}

internal data class ApkIdentity(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val signerDigests: Set<String>,
)

private val releaseVersion = Regex("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)")
private val sha256Text = Regex("[0-9a-fA-F]{64}")
private val commitText = Regex("[0-9a-fA-F]{40}")

private fun versionParts(value: String): List<Long> {
    require(value.length <= 64 && releaseVersion.matches(value)) { "Некорректная версия релиза." }
    return value.split('.').map { it.toLongOrNull() ?: error("Некорректная версия релиза.") }
}

/** Формат релиза — маленький плоский JSON с точными типами, без произвольных URL. */
internal fun parseReleaseMetadata(json: String): ReleaseMetadata {
    require(json.length <= MAX_UPDATE_MANIFEST_BYTES) { "Описание обновления слишком большое." }
    val raw = FlatReleaseJson(json).parse()
    val required = setOf("version", "version_code", "size", "digest", "source_commit")
    require(raw.keys.containsAll(required) && raw.keys.all { it in required || it == "certificate_sha256" }) {
        "Некорректные поля описания обновления."
    }
    val version = raw["version"] as? String ?: error("Некорректная версия релиза.")
    versionParts(version)
    val versionCode = raw["version_code"] as? Long ?: error("Некорректный код версии.")
    require(versionCode > 0) { "Некорректный код версии." }
    val size = raw["size"] as? Long ?: error("Некорректный размер обновления.")
    require(size in 1..MAX_UPDATE_APK_BYTES) { "Размер обновления вне допустимого диапазона." }
    val digest = raw["digest"] as? String ?: error("Некорректная контрольная сумма.")
    require(digest.startsWith("sha256:") && sha256Text.matches(digest.removePrefix("sha256:"))) {
        "Некорректная контрольная сумма."
    }
    val source = raw["source_commit"] as? String ?: error("Некорректная ревизия релиза.")
    require(commitText.matches(source)) { "Некорректная ревизия релиза." }
    val certificate = raw["certificate_sha256"]?.let {
        require(it is String && sha256Text.matches(it)) { "Некорректный отпечаток сертификата." }
        it.lowercase(Locale.ROOT)
    }
    return ReleaseMetadata(
        version, versionCode, size,
        digest.removePrefix("sha256:").lowercase(Locale.ROOT),
        source.lowercase(Locale.ROOT), certificate,
    )
}

/**
 * Строгий ограниченный декодер именно формата манифеста: строки ASCII без
 * escape-последовательностей и целые неотрицательные числа. CI генерирует
 * этот канонический поднабор JSON. Дубликаты полей, вложения, дроби и
 * преобразование строки в число запрещены.
 */
private class FlatReleaseJson(private val input: String) {
    private var cursor = 0

    fun parse(): Map<String, Any> {
        val fields = linkedMapOf<String, Any>()
        consume('{')
        whitespace()
        if (peek() != '}') {
            while (true) {
                val key = string()
                consume(':')
                whitespace()
                val value: Any = if (peek() == '"') string() else number()
                require(fields.put(key, value) == null) { "Повтор поля описания обновления." }
                whitespace()
                if (peek() == '}') break
                consume(',')
            }
        }
        consume('}')
        whitespace()
        require(cursor == input.length) { "Некорректное описание обновления." }
        return fields
    }

    private fun whitespace() {
        while (peek()?.let { it == ' ' || it == '\t' || it == '\r' || it == '\n' } == true) cursor++
    }

    private fun peek(): Char? = input.getOrNull(cursor)

    private fun consume(expected: Char) {
        whitespace()
        require(peek() == expected) { "Некорректное описание обновления." }
        cursor++
    }

    private fun string(): String {
        consume('"')
        val start = cursor
        while (true) {
            val char = peek() ?: error("Незавершённая строка описания обновления.")
            if (char == '"') break
            require(char in ' '..'~' && char != '\\') { "Некорректная строка описания обновления." }
            cursor++
        }
        val value = input.substring(start, cursor)
        cursor++
        return value
    }

    private fun number(): Long {
        val start = cursor
        while (peek()?.let { it in '0'..'9' } == true) cursor++
        val value = input.substring(start, cursor)
        require(value.isNotEmpty() && (value.length == 1 || value[0] != '0')) {
            "Некорректное число описания обновления."
        }
        return value.toLongOrNull() ?: error("Некорректное число описания обновления.")
    }
}

internal fun isNewerRelease(release: ReleaseMetadata, installed: ApkIdentity): Boolean {
    if (release.versionCode <= installed.versionCode) return false
    val newer = versionParts(release.version)
    // Если установленная версия не парсится как X.Y.Z, без исключения считаем
    // её несравнимой и возвращаем false: достоверно утверждать «кандидат новее»
    // нельзя. Это штатная ситуация (например, версия из BuildConfig), а не ошибка.
    val older = runCatching { versionParts(installed.versionName) }.getOrNull() ?: return false
    val comparison = newer.zip(older).firstOrNull { (left, right) -> left != right }
    require(comparison != null && comparison.first > comparison.second) {
        "Версия в описании обновления не новее установленной."
    }
    return true
}

internal fun verifyPayload(
    release: ReleaseMetadata,
    actualSize: Long,
    actualSha256: String,
) {
    require(actualSize == release.size && actualSize in 1..MAX_UPDATE_APK_BYTES) {
        "Размер скачанного файла не совпадает с релизом."
    }
    require(actualSha256.equals(release.sha256, ignoreCase = true)) {
        "Контрольная сумма скачанного файла не совпадает с релизом."
    }
}

/** Только тот же пакет, точная версия и тот же набор действующих подписантов. */
internal fun verifyApkIdentity(
    release: ReleaseMetadata,
    installed: ApkIdentity,
    candidate: ApkIdentity,
) {
    require(isNewerRelease(release, installed)) { "Установка старой версии запрещена." }
    require(candidate.packageName == installed.packageName &&
        candidate.versionName == release.version &&
        candidate.versionCode == release.versionCode) {
        "Пакет или версия APK не совпадает с релизом."
    }
    require(installed.signerDigests.isNotEmpty() &&
        candidate.signerDigests == installed.signerDigests &&
        (release.certificateSha256 == null || release.certificateSha256 in candidate.signerDigests)) {
        "Подпись APK не совпадает с установленным приложением."
    }
}

private val updateHosts = setOf(
    "github.com",
    "release-assets.githubusercontent.com",
    "objects.githubusercontent.com",
    "github-releases.githubusercontent.com",
)

/** На каждом переходе разрешены только известные HTTPS-хосты GitHub. */
internal fun requireUpdateUri(uri: URI): URI {
    val host = uri.host?.lowercase(Locale.ROOT)
    require(uri.scheme.equals("https", ignoreCase = true) && host in updateHosts &&
        uri.rawUserInfo == null && uri.rawFragment == null && (uri.port == -1 || uri.port == 443)) {
        "Недопустимый адрес обновления."
    }
    if (host == "github.com") {
        val path = uri.path ?: ""
        require(path.startsWith("/rkfsociety/SweetColony/releases/") &&
            path.split('/').none { it == "." || it == ".." } && '\\' !in path) {
            "Недопустимый путь обновления."
        }
    }
    return uri
}

internal fun ByteArray.sha256Hex(): String = MessageDigest.getInstance("SHA-256")
    .digest(this).hexString()

internal fun ByteArray.hexString(): String =
    joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
