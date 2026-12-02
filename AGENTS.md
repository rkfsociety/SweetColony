# Sweet Colony — правила проекта

Игра: разбор картин из сахарных пикселей колонией муравьёв (головоломка).
Гейм-дизайн: `docs/gdd.md` — **единственный источник правды по механикам**.
Среда разработки: `docs/dev-environment.md`.

## Технологии

- Kotlin + Jetpack Compose (Canvas), Android, пакет `com.rkfsociety.sweetcolony`.
- Никакого Godot. Сервера, сети, аналитики, рекламы и платежей в игре нет.
- Препятствия в уровнях — только сахар. Лимитов времени/ходов нет.

## Сборка

- JDK 17 (Adoptium), Gradle 9.6.0 локально: `C:\github\Prog\gradle-9.6.0\bin\gradle.bat`,
  SDK: `C:\Android\sdk` (путь к SDK задаётся в `local.properties`, в Git не попадает).
- **Собираем только release** — он подписан ключом приложения. Debug-вариант
  на устройства не ставится никогда.
- Команда: `C:\github\Prog\gradle-9.6.0\bin\gradle.bat :app:assembleRelease --no-daemon`
  из корня проекта. APK: `app/build/outputs/apk/release/app-release.apk`.
- Ключи подписи лежат в приватном хранилище на Google Drive:
  `%USERPROFILE%\Мой диск\Sweet Colony — ключи подписи` (путь читается из
  `keystore.properties`; можно переопределить переменной `SWEETCOLONY_SIGNING_PROPERTIES`).
  **Ключи и пароли не коммитить, не копировать в репозиторий и не выводить в чат/логи.**
- Установка на смартфон: `adb connect 192.168.63.68:38201`, затем
  `adb -s 192.168.63.68:38201 install -r app\build\outputs\apk\release\app-release.apk`
  (adb: `C:\Android\sdk\platform-tools\adb.exe`). Порт подключения может
  меняться — сверять с настройками «Отладка по Wi-Fi» на телефоне.
- Версии: `versionName` по схеме `0.x.0`/`0.x.y`, `versionCode` только растёт.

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
