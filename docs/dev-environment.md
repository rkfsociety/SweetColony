# Среда разработки Sweet Colony (Windows)

Где что лежит на этой машине. Проверено 2026-07-22 (обход каталогов).

## Android SDK
| Что | Путь |
|---|---|
| SDK (главный) | `C:\Android\sdk` |
| Platforms | android-34, android-35, android-36, android-37.0 |
| Build-tools | 34.0.0, 35.0.0, 36.0.0, 37.0.0 |
| Platform-tools (adb 37.0.1) | `C:\Android\sdk\platform-tools\adb.exe` |
| cmdline-tools | `C:\Android\cmdline-tools\extract`, `C:\Android\sdk\cmdline-tools\latest` (sdkmanager, avdmanager и др.) |
| System-images | android-35 / google_apis (для эмулятора) |
| Emulator | **НЕ установлен** в SDK (папки `emulator` нет) |
| Лицензии | `C:\Android\sdk\licenses` — приняты |

## Java / JDK
- **JAVA_HOME задан:** `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot` (JDK 17)
- Java от Adoptium — единственная найденная, других JDK в `Program Files\Java` нет.

## Gradle (локальные дистрибутивы)
- `C:\github\Prog\gradle-8.7`
- `C:\github\Prog\gradle-9.6.0` — проверен, рабочий (`gradle.bat --version` → 9.6.0)
- Проект будет использовать gradle wrapper; дистрибутивы выше — как локальный источник.

## Эмулятор / AVD
- Папка AVD: `C:\github\Prog\android-avd`
  - `KlipperAPP_API_35` (target android-35)
  - `KlipperAPP_RuStorePrep.avd`
- `.ini` указывает `path=C:\github\Prog\android-avd\...` — значит AVD_HOME сюда и смотрит.
- Сам эмулятор (binary) в SDK не найден — при необходимости поставить через sdkmanager.

## Прочие инструменты в C:\github\Prog
| Что | Путь |
|---|---|
| GitHub CLI 2.95.0 (рабочий) | `C:\github\Prog\gh\bin\gh.exe` |
| Node.js 22 (только установщик, сам node не установлен) | `C:\github\Prog\nodejs\node-v22.22.1-x64.msi` |
| Прочие установщики | gradle 8.7/9.6 zip, gh zip, python 3.12.9, node 22 msi |
| Не относится к Android-разработке | AudioTools, CrystalMystery_UI_*, GitHubWallpaper, CodeViperCLI, plink.exe, install-barrier |

## Переменные окружения (в bash-сессии)
- `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot\` ✅
- `ANDROID_HOME` = **не задан** → при сборке Gradle указывать
  `sdk.dir=C:\\Android\\sdk` в `local.properties` проекта.

## Выводы для Sweet Colony
- Сборка APK возможна без Android Studio: JDK 17 + Gradle + SDK
  (platform android-35 + build-tools 35.0.0 — хороший целевой набор).
- Эмулятор не установлен; тестировать на устройстве через adb или
  доустановить emulator через `C:\Android\sdk\cmdline-tools\latest\bin\sdkmanager`.
