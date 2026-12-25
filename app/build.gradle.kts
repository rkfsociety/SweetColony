import java.util.Properties
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Подпись: приватное хранилище ключей на F:\Gdisk\RuStore (см. docs/dev-environment.md
// и README в папке RuStore). Путь переопределяется переменной окружения
// SWEETCOLONY_SIGNING_PROPERTIES.
val signingPropsFile = file(
    System.getenv("SWEETCOLONY_SIGNING_PROPERTIES")
        ?: "F:\\Gdisk\\RuStore\\Sweet Colony\\keystore.properties"
)
val signingProps = Properties().apply {
    if (signingPropsFile.exists()) signingPropsFile.inputStream().use { load(it) }
}
val signingDir = signingPropsFile.parentFile

// В CI release собирается без ключа, подпись выполняется отдельной задачей.
val ciUnsigned = providers.gradleProperty("ciUnsigned").orNull == "true"
val releaseVersion = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
val ciVersionName = providers.gradleProperty("ciVersionName").orNull
val ciVersionCode = providers.gradleProperty("ciVersionCode").orNull
require((ciVersionName == null) == (ciVersionCode == null)) { "Укажите обе части версии CI" }
val effectiveVersionName = ciVersionName ?: releaseVersion.getProperty("versionName")
val effectiveVersionCode = (ciVersionCode ?: releaseVersion.getProperty("versionCode")).toInt()
require(effectiveVersionName.matches(Regex("[0-9]+\\.[0-9]+\\.[0-9]+")) && effectiveVersionCode in 1..2100000000) {
    "Некорректная версия релиза"
}

fun signingProp(key: String): String =
    signingProps.getProperty(key) ?: throw GradleException(
        "Не найден '$key' в ${signingPropsFile.path} — release-сборка без ключей невозможна."
    )

android {
    namespace = "com.rkfsociety.sweetcolony"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.rkfsociety.sweetcolony"
        minSdk = 26
        targetSdk = 36
        versionCode = effectiveVersionCode
        versionName = effectiveVersionName
    }

    signingConfigs {
        if (!ciUnsigned) create("release") {
            storeFile = file(File(signingDir, signingProp("releaseStoreFile")))
            storePassword = signingProp("releaseStorePassword")
            keyAlias = signingProp("releaseKeyAlias")
            keyPassword = signingProp("releaseKeyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!ciUnsigned) signingConfig = signingConfigs.getByName("release")
        }
        // Debug-вариант не используется и не подписывается: на устройства
        // ставится только release, подписанный ключом приложения.
        debug {
            if (!ciUnsigned) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-text")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    testImplementation("junit:junit:4.13.2")
}

// Полный стек JVM-тестов в CI, чтобы не скрывать ошибки совместимости.
tasks.withType<Test>().configureEach {
    testLogging {
        events("failed", "skipped")
        exceptionFormat = TestExceptionFormat.FULL
    }
}