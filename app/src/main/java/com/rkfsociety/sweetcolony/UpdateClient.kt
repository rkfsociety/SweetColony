package com.rkfsociety.sweetcolony

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/** Сетевой доступ только для явно выбранного источника обновлений GitHub. */
internal class UpdateClient(private val context: Context) {
    private val packageManager = context.packageManager

    @Suppress("DEPRECATION")
    fun installedIdentity(): ApkIdentity =
        identity(packageManager.getPackageInfo(context.packageName, signatureFlags()))

    fun fetchRelease(): ReleaseMetadata =
        request(UPDATE_MANIFEST_URL, "application/json") { connection ->
            require(connection.contentLengthLong <= MAX_UPDATE_MANIFEST_BYTES) {
                "Описание обновления слишком большое."
            }
            val content = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    checkInterrupted()
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(out.size() + count <= MAX_UPDATE_MANIFEST_BYTES) {
                        "Описание обновления слишком большое."
                    }
                    out.write(buffer, 0, count)
                }
                out.toString(Charsets.UTF_8.name())
            }
            parseReleaseMetadata(content)
        }

    fun download(release: ReleaseMetadata, progress: (Long) -> Unit): File {
        require(isNewerRelease(release, installedIdentity())) { "Новая версия уже не требуется." }
        val directory = File(context.cacheDir, "updates")
        require(directory.isDirectory || directory.mkdirs()) {
            "Не удалось создать временную папку обновления."
        }
        val temporary = File(directory, "SweetColony-${release.version}.part.apk")
        val verified = File(directory, "SweetColony-${release.version}.apk")
        try {
            // Ранее проверенный файл можно использовать только после повторной
            // проверки и по явному нажатию кнопки скачивания.
            if (verified.isFile) {
                try {
                    verifyFile(release, verified)
                    progress(release.size)
                    return verified
                } catch (_: Exception) {
                    verified.delete()
                }
            }
            temporary.delete()
            request(release.apkUrl, "application/octet-stream") { connection ->
                val declaredLength = connection.contentLengthLong
                require(declaredLength < 0 || declaredLength == release.size) {
                    "Размер ответа не совпадает с релизом."
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                val deadline = System.nanoTime() + 10L * 60 * 1_000_000_000
                connection.inputStream.use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            checkInterrupted()
                            require(System.nanoTime() < deadline) { "Время скачивания истекло." }
                            val count = input.read(buffer)
                            if (count < 0) break
                            downloaded += count
                            require(downloaded <= release.size && downloaded <= MAX_UPDATE_APK_BYTES) {
                                "Размер скачиваемого файла превышает описанный."
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            progress(downloaded)
                        }
                        output.fd.sync()
                    }
                }
                verifyPayload(release, downloaded, digest.digest().hexString())
            }
            verifyArchive(release, temporary)
            require(!verified.exists() || verified.delete()) {
                "Не удалось заменить временное обновление."
            }
            require(temporary.renameTo(verified)) { "Не удалось сохранить обновление." }
            // Папка полностью принадлежит загрузчику; не трогаем другие кэши.
            directory.listFiles()?.filter { it != verified &&
                it.name.startsWith("SweetColony-") && it.name.endsWith(".apk")
            }?.forEach { it.delete() }
            return verified
        } finally {
            temporary.delete()
        }
    }

    /** Повторяем размер, хэш и подпись непосредственно перед установкой. */
    fun verifyFile(release: ReleaseMetadata, file: File) {
        require(file.isFile && file.length() == release.size) {
            "Файл обновления отсутствует или повреждён."
        }
        val digest = MessageDigest.getInstance("SHA-256")
        var countBytes = 0L
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                checkInterrupted()
                val count = input.read(buffer)
                if (count < 0) break
                countBytes += count
                require(countBytes <= release.size) { "Размер файла обновления изменился." }
                digest.update(buffer, 0, count)
            }
        }
        verifyPayload(release, countBytes, digest.digest().hexString())
        verifyArchive(release, file)
    }

    @Suppress("DEPRECATION")
    private fun verifyArchive(release: ReleaseMetadata, file: File) {
        val archive = packageManager.getPackageArchiveInfo(file.absolutePath, signatureFlags())
            ?: error("Скачанный файл не является корректным APK.")
        verifyApkIdentity(release, installedIdentity(), identity(archive))
    }

    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    private fun identity(info: PackageInfo): ApkIdentity {
        val currentSigners = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // История сертификатов не заменяет проверку действующих подписантов.
            info.signingInfo?.apkContentsSigners
        } else info.signatures
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else info.versionCode.toLong()
        return ApkIdentity(
            packageName = info.packageName,
            versionName = info.versionName.orEmpty(),
            versionCode = versionCode,
            signerDigests = currentSigners.orEmpty().map { it.toByteArray().sha256Hex() }.toSet(),
        )
    }

    private fun <T> request(
        url: String,
        accept: String,
        consume: (HttpsURLConnection) -> T,
    ): T {
        var address = requireUpdateUri(URI(url))
        for (redirect in 0..5) {
            checkInterrupted()
            val connection = address.toURL().openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.requestMethod = "GET"
                connection.connectTimeout = 12_000
                connection.readTimeout = 20_000
                connection.useCaches = false
                connection.setRequestProperty("Accept", accept)
                connection.setRequestProperty("Accept-Encoding", "identity")
                connection.setRequestProperty("User-Agent", "SweetColony-Updater")
                // Не передаём токены, cookies, идентификаторы пользователя
                // или телеметрию. Переходы проверяются вручную.
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> return consume(connection)
                    301, 302, 303, 307, 308 -> {
                        require(redirect < 5) { "Слишком много перенаправлений обновления." }
                        val location = connection.getHeaderField("Location")
                            ?: error("Отсутствует адрес перенаправления обновления.")
                        address = requireUpdateUri(address.resolve(location))
                    }
                    HttpURLConnection.HTTP_NOT_FOUND ->
                        throw IOException("Релиз пока не опубликован.")
                    else -> throw IOException("GitHub временно недоступен.")
                }
            } finally {
                connection.disconnect()
            }
        }
        error("Слишком много перенаправлений обновления.")
    }

    private fun checkInterrupted() {
        if (Thread.currentThread().isInterrupted) throw InterruptedException()
    }
}
