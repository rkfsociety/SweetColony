# Архитектура Sweet Colony

Назначение: фиксирует фактическую модульную структуру приложения.
Дополняет `docs/gdd.md` (гейм-дизайн — единственный источник правды по механикам)
и корневой `AGENTS.md` (правила проекта: стек, сборка, соглашения).

## Стек

- Kotlin + Jetpack Compose (Canvas), Android.
- Пакет: `com.rkfsociety.sweetcolony`, исходники в `app/src/main/java/com/rkfsociety/sweetcolony/`.
- Сервера, аналитики, рекламы и платежей в игре нет; сеть используется только для получения GitHub-обновлений.

## Модули

- **MainActivity.kt** — точка входа: `ComponentActivity`, edge-to-edge,
  `setContent { SweetColonyApp() }`.
- **App.kt** — навигация состоянием: `sealed interface Screen`
  (Menu / Map / Settings / Level(levelNumber)) и composable `SweetColonyApp()`
  с `when`-выбором экрана; хранит прогресс (`unlocked` в SharedPreferences)
  и создаёт `SoundEngine` с привязкой к lifecycle.
- **LevelScreen.kt** — экран уровня: Canvas-рендер и ввод, связывает
  состояние `Game` с интерфейсом (панель, буфер гнёзд, победа/поражение).
- **MapScreen.kt** — карта уровней: выбор уровня из открытой ветки прогресса.
- **MenuScreen.kt** — главное меню (Играть / Настройки).
- **SettingsScreen.kt** — настройки (звук, проверка обновления).
  Все экраны — отдельные файлы по соглашению AGENTS.md.
- **Game.kt** — логика уровня: класс `Game` держит сетку картины, буфер гнёзд
  (`columns`), панель, муравьёв; буфер — список колонок гнёзд (`Nest`) с
  связками (`linkId`); `setupLinks()` со 2-го уровня создаёт связки без
  дедлоков через проверку `isBufferSolvable()` (имитация разбора буфера);
  раскладка гнёзд детерминирована: `Random(levelNumber * 31L + 7)`
  (Game.kt, setupNests).
- **Picture.kt** — object `Pictures`: процедурная генерация картины уровня.
  Детерминирована по номеру уровня (Picture.kt, generate); сетка 100×124 (`W`/`H`).
  Seed `Random(levelNumber * 1_000_003L)` используется только для шифла палитры —
  `levelPalette.indices.shuffled(rnd)`; мотив выбирается НЕ случайно из seed'а,
  а детерминированной индексацией `(levelNumber - 1) % motifs.size`
  (Picture.kt:49): функций 14 (сердце, звезда, гриб, цветок, дом, рыба, дерево,
  смайлик, ромб, яблоко, кот, леденец, бабочка, подкова),
  раскраска слоями по расстоянию до контура (1–3 слоя по номеру уровня).
- **Theme.kt** — палитры: `levelPalette` (12 цветов, общая для сахара
  и муравьёв) и `SweetPalette` / `sweetColors()` для UI (MaterialTheme).
- **SoundEngine.kt** — процедурный звук: фоновая музыка и SFX, синтезируемые
  в PCM без внешних аудиофайлов; создание/освобождение привязаны к lifecycle
  в `App.kt`.
- **SugarResult.kt** — чистая модель итога уровня по собранному сахару:
  `total`/`collected`, доля `fraction = collected / total`; строится через
  `SugarResult.of(totalSugar, sugarLeft)` с зажимом в `[0, total]` и
  защитой `total >= 1`; без зависимостей от Android и Compose, покрыта
  юнит-тестами (данные для карточек победы/поражения).
- **Канал обновлений GitHub Releases** (сеть только здесь):
  - **UpdateClient.kt** — сетевой доступ строго к явно выбранному источнику
    обновлений: запрос манифеста `latest.json` (`UPDATE_MANIFEST_URL`),
    скачивание APK в папку `updates` каталога cache с ограничением размера,
    посчётом SHA-256 на лету и ручным разбором редиректов; повторная проверка
    файла (`verifyFile`) перед установкой.
  - **UpdateProtocol.kt** — протокол канала: типы `ReleaseMetadata` и
    `ApkIdentity`, строгий ограниченный JSON-парсер манифеста
    (`FlatReleaseJson`: без дубликатов полей, вложений и escape-последовательностей),
    проверки `isNewerRelease()` (versionCode и версия), `verifyPayload()`
    (размер + SHA-256), `verifyApkIdentity()` (пакет, точная версия, набор
    подписантов) и allow-list HTTPS-хостов GitHub в `requireUpdateUri()`.
  - **UpdateController.kt** — один контроллер на foreground-активность:
    состояния `UpdateState` (Idle / Checking / Current / Available / Downloading /
    Ready / Verifying / Failed), сетевые операции в single-thread executor,
    установка открывается системным установщиком только по явному нажатию
    кнопки (`install()`); ошибки показываются безопасными сообщениями без URL
    и внутренних деталей (`publicError`).
  - **UpdateSettingsCard.kt** — Compose-карточка «Обновления»: установленная
    версия, кнопка проверки, индикаторы прогресса поиска/скачивания/проверки и
    кнопка «Установить» в состоянии Ready.

## Детерминизм

Всё, что генерируется, выводится из seed'а, привязанного к номеру уровня;
перезапуск уровня не меняет картину (правило AGENTS.md):

- Картина: `Random(levelNumber * 1_000_003L)` — Picture.kt, `Pictures.generate()`.
- Порядок и состав гнёзд в буфере: `Random(levelNumber * 31L + 7)` —
  Game.kt, `Game.setupNests()` (тот же rnd далее используется для связок
  в `setupLinks()`).

Разные множители исключают корреляцию между картиной и раскладой гнёзд.

## Сборка и ограничения

См. корневой `AGENTS.md`, раздел «Сборка» (кратко: только release-сборка,
JDK 17, внешний Gradle без wrapper). Подробные команды и требования —
в AGENTS.md; здесь они не дублируются.

## Релизы и обновления

GitHub Actions собирает и тестирует release без доступа к ключам. Отдельная задача
подписывает APK и AAB, проверяет сертификат, версию и загрузку релизных файлов.
Публикуется `sweetcolony-vX.Y.Z`: `SweetColony.apk`, `SweetColony.aab`, `latest.json`.
После проверки нового релиза старые релизы этого проекта удаляются. APK обновляется
через публичный GitHub Releases с проверкой SHA-256, пакета, версии и сертификата;
установка всегда подтверждается системным установщиком Android. Нет сервера,
телеметрии, автоматической публикации в магазинах или сетевого доступа к игровой логике.

## Связанные документы

- [docs/gdd.md](gdd.md) — гейм-дизайн, источник правды по механикам.
- [AGENTS.md](../AGENTS.md) — правила проекта и сборка.

Документ актуализирован по состоянию текущего worktree (сверено с
исходниками `app/src/main/java/com/rkfsociety/sweetcolony/`).