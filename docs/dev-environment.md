# Среда разработки Sweet Colony

Конфигурации ниже привязаны к конкретным компьютерам. Не переносить пути и
выводы с одного ПК на другой без проверки. Секреты подписи в этот документ
не записывать.

## Домашний ПК

Проверено 2026-12-06 в рабочем окружении `D:\github\SweetColony`.

| Что | Проверенное состояние |
|---|---|
| JDK | Temurin 17.0.21.1: `D:\github\PROG\jdk-17.0.21.1+2` |
| `JAVA_HOME` / `PATH` | Пользовательские переменные настроены на JDK выше; его `bin` добавлен в пользовательский `PATH` |
| Gradle | `D:\github\PROG\gradle-9.6.0\bin\gradle.bat`, версия 9.6.0; исходный дистрибутив проверен по опубликованной Gradle SHA-256. Ранее установленный Gradle 9.9.3 оставлен на месте |
| Android SDK | `D:\github\PROG\android-sdk`; этот путь указан в локальном `local.properties` |
| Переменные Android SDK | Пользовательские `ANDROID_HOME` и `ANDROID_SDK_ROOT` указывают на SDK выше |
| SDK platform | `android-37.2` |
| Build-tools | `36.0.0` |
| ADB / Emulator | `platform-tools\adb.exe` и `emulator\emulator.exe` присутствуют |
| RuStore-подпись | Пользовательская `SWEETCOLONY_SIGNING_PROPERTIES` указывает на `F:\Gdisk\RuStore\Sweet Colony\keystore.properties`; настроенный release keystore найден. Содержимое и пароли не документируются |

В пользовательском `%USERPROFILE%\.gradle\gradle.properties` задано
`org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8`.
Настройка сделана локально для домашнего ПК: стандартный лимит Gradle 512 МБ
привёл к остановке daemon из-за частого сборщика мусора.

Проверенная команда release-сборки:
`D:\github\PROG\gradle-9.6.0\bin\gradle.bat :app:assembleRelease --no-daemon`.
Она завершилась успешно 2026-12-06; APK создан в
`app/build/outputs/apk/release/app-release.apk`. Были предупреждения компилятора
Kotlin в исходниках и предупреждение упаковки нативной библиотеки; сборку они не
остановили.

После изменения пользовательских переменных Windows уже открытые терминалы и
приложения могут не увидеть новые значения до перезапуска.

## Рабочий ПК

Это отдельное окружение. Его актуальные пути и состояние в этой сессии не
проверялись; сведения о домашнем ПК к нему не относятся.

## Ранее записанная конфигурация без подтверждённого компьютера

Снимок от 2026-07-22 содержал пути `C:\Android\sdk`, JDK
`C:\Program Files\Eclipse Adoptium\jdk-17.0.20.8-hotspot` и Gradle
`C:\github\Prog\gradle-9.6.0`. Компьютер, к которому относился этот снимок,
не установлен. Не считать его текущим состоянием ни домашнего, ни рабочего ПК
без повторной проверки.
