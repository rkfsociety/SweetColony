import java.util.Properties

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
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file(File(signingDir, signingProp("releaseStoreFile")))
            storePassword = signingProp("releaseStorePassword")
            keyAlias = signingProp("releaseKeyAlias")
            keyPassword = signingProp("releaseKeyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
        // Debug-вариант не используется и не подписывается: на устройства
        // ставится только release, подписанный ключом приложения.
        debug {
            signingConfig = signingConfigs.getByName("release")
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
