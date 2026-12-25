# Sweet Colony — правила проекта

Игра: разбор картин из сахарных пикселей колонией муравьёв (головоломка).
Гейм-дизайн: `docs/gdd.md` — **единственный источник правды по механикам**.
Среда разработки: `docs/dev-environment.md`.

## Технологии

- Kotlin + Jetpack Compose (Canvas), Android, пакет `com.rkfsociety.sweetcolony`.
- Никакого Godot. Сервера, сети, аналитики, рекламы и платежей в игре нет.
- Препятствия в уровнях — только сахар. Лимитов времени/ходов нет.

## Сборка

- JDK 17 (Adoptium; задан через `compileOptions` в `app/build.gradle.kts`);
  Android Gradle Plugin 9.5.3 — версия из `plugins`-блока
  корневого `build.gradle.kts`. Gradle внешний, без wrapper: его версия в
  репозитории не зафиксирована и должна быть не ниже требуемой AGP.
  На домашнем ПК инструменты лежат в
  `D:\github\PROG\jdk-17.0.21.1+2` и `D:\github\PROG\gradle-9.6.0`;
  SDK задаётся в локальном `local.properties` и в Git не попадает, а
  `compileSdk`/`targetSdk`/`minSdk` — в `app/build.gradle.kts`; version catalog
  (`libs.versions.toml`) не используется. Пути другого
  компьютера проверяй отдельно.
- **На устройства ставим только подписанный release.** В GitHub Actions release
  собирается и тестируется без ключа, затем отдельная задача подписывает APK/AAB
  ключом приложения и проверяет отпечаток сертификата. Debug не распространяется.
- Команда на домашнем ПК: `D:\github\PROG\gradle-9.6.0\bin\gradle.bat :app:assembleRelease --no-daemon`
  из корня проекта. APK: `app/build/outputs/apk/release/app-release.apk`.
- Файл `keystore.properties` лежит во внешнем приватном хранилище; путь к нему задаётся переменной
  `SWEETCOLONY_SIGNING_PROPERTIES` с fallback на `F:\Gdisk\RuStore\Sweet Colony\keystore.properties`
  (путь домашнего ПК).
  **Ключи и пароли не коммитить, не копировать в репозиторий и не выводить в чат/логи.**
- Установка на смартфон: `adb connect 192.168.63.68:38201`, затем
  `adb -s 192.168.63.68:38201 install -r app\build\outputs\apk\release\app-release.apk`
  (adb находится в `platform-tools` текущего Android SDK). Порт подключения может
  меняться — сверять с настройками «Отладка по Wi-Fi» на телефоне.
- Версии: базовые `versionName` и `versionCode` в `version.properties`; CI
  выбирает следующую patch-версию и монотонный код по `latest.json` текущего
  релиза; можно указать возрастающую X.Y.Z вручную. Только проверенный свежий релиз хранится в GitHub.
- GitHub Actions: `.github/workflows/android-release.yml`, запуск по изменениям
  Android в `main` и вручную. Секреты только в защищённом окружении
  `release-signing` (ветка `main`), не в исходниках и не в сборочном job.

## Соглашения кода

- Экраны Compose — отдельные файлы в `com.rkfsociety.sweetcolony`,
  навигация пока состоянием в `App.kt`.
- Палитра уровня общая для сахара и муравьёв: `Theme.kt → levelPalette`.
- Детерминизм: всё, что генерируется (картины, гнёзда, путь), выводится из
  seed'а, привязанного к номеру уровня. Перезапуск уровня не меняет картину.

## Публикация

- RuStore-паспорт: `C:\Users\USSR\Мой диск\RuStore\Sweet Colony\README.md`.
- Для RuStore собирается AAB upload-ключом; на модерацию не отправлять и не
  публиковать без явной команды владельца.
