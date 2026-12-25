package com.rkfsociety.sweetcolony

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.Executors

internal sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object Current : UpdateState
    data class Available(val release: ReleaseMetadata) : UpdateState
    data class Downloading(val release: ReleaseMetadata, val received: Long) : UpdateState
    data class Ready(val release: ReleaseMetadata, val file: File, val message: String? = null) : UpdateState
    data class Verifying(val release: ReleaseMetadata) : UpdateState
    data class Failed(val message: String, val release: ReleaseMetadata? = null) : UpdateState
}

internal fun UpdateState.availableVersion(): String? = when (this) {
    is UpdateState.Available -> release.version
    is UpdateState.Downloading -> release.version
    is UpdateState.Ready -> release.version
    is UpdateState.Verifying -> release.version
    is UpdateState.Failed -> release?.version
    else -> null
}

/** Один контроллер на foreground-активность. Работа с сетью не блокирует игру. */
internal class UpdateController(private val appContext: Context) {
    private val client = UpdateClient(appContext)
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var closed = false
    private var automaticCheckStarted = false

    val versionName: String =
        runCatching { client.installedIdentity().versionName }.getOrDefault("—").ifBlank { "—" }

    var state: UpdateState by mutableStateOf(UpdateState.Idle)
        private set

    fun checkAutomatically() {
        if (automaticCheckStarted) return
        automaticCheckStarted = true
        check()
    }

    fun check() {
        if (closed || busy()) return
        automaticCheckStarted = true
        state = UpdateState.Checking
        executor.execute {
            try {
                val release = client.fetchRelease()
                val isNewer = isNewerRelease(release, client.installedIdentity())
                post { state = if (isNewer) UpdateState.Available(release) else UpdateState.Current }
            } catch (failure: Exception) {
                post { state = UpdateState.Failed(publicError(failure)) }
            }
        }
    }

    fun download() {
        if (closed || busy()) return
        val release = when (val current = state) {
            is UpdateState.Available -> current.release
            is UpdateState.Failed -> current.release
            else -> null
        } ?: return
        state = UpdateState.Downloading(release, 0)
        executor.execute {
            try {
                var lastPercent = -1L
                val file = client.download(release) { received ->
                    val percent = received * 100 / release.size
                    if (percent != lastPercent) {
                        lastPercent = percent
                        post { state = UpdateState.Downloading(release, received) }
                    }
                }
                post { state = UpdateState.Ready(release, file) }
            } catch (failure: Exception) {
                post { state = UpdateState.Failed(publicError(failure), release) }
            }
        }
    }

    /** Только явная кнопка пользователя; ни разрешение, ни установка не запускаются автоматически. */
    fun install(context: Context) {
        if (closed || busy()) return
        val ready = state as? UpdateState.Ready ?: return
        state = UpdateState.Verifying(ready.release)
        executor.execute {
            try {
                client.verifyFile(ready.release, ready.file)
                post { openInstaller(context, ready) }
            } catch (failure: Exception) {
                ready.file.delete()
                post { state = UpdateState.Failed(publicError(failure), ready.release) }
            }
        }
    }

    private fun openInstaller(context: Context, ready: UpdateState.Ready) {
        try {
            if (!appContext.packageManager.canRequestPackageInstalls()) {
                state = ready.copy(message = "Разрешите установку из этого источника и снова нажмите «Установить».")
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${appContext.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return
            }
            val uri = FileProvider.getUriForFile(
                context, "${appContext.packageName}.updates", ready.file
            )
            state = ready.copy(message = "Подтвердите обновление в системном установщике.")
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.clipData = ClipData.newRawUri("Sweet Colony update", uri)
            context.startActivity(intent)
        } catch (_: Exception) {
            state = ready.copy(message = "Не удалось открыть системный установщик. Проверьте разрешение установки.")
        }
    }

    private fun busy(): Boolean = state == UpdateState.Checking ||
        state is UpdateState.Downloading || state is UpdateState.Verifying

    private fun post(action: () -> Unit) {
        if (!closed) main.post { if (!closed) action() }
    }

    fun close() {
        closed = true
        executor.shutdownNow()
        main.removeCallbacksAndMessages(null)
    }
}

/** Не выводим URL перенаправления, подписанные параметры, пути или внутренние исключения. */
private fun publicError(failure: Exception): String = when (failure) {
    is UnknownHostException, is SocketTimeoutException ->
        "Нет соединения с GitHub. Проверьте интернет и повторите."
    is IOException -> when (failure.message) {
        "Релиз пока не опубликован." -> "Релиз пока не опубликован."
        else -> "Не удалось получить обновление. Проверьте интернет и повторите."
    }
    else -> when (failure.message) {
        "Подпись APK не совпадает с установленным приложением." ->
            "Подпись APK не совпадает с установленным приложением. Установка заблокирована."
        "Контрольная сумма скачанного файла не совпадает с релизом." ->
            "Файл обновления повреждён. Установка заблокирована."
        "Пакет или версия APK не совпадает с релизом." ->
            "Пакет или версия APK не совпадает с релизом. Установка заблокирована."
        else -> "Обновление не прошло проверку. Попробуйте повторить позже."
    }
}
