# Архитектура Sweet Colony

Назначение: фиксирует фактическую модульную структуру приложения.
Дополняет `docs/gdd.md` (гейм-дизайн — единственный источник правды по механикам)
и корневой `AGENTS.md` (правила проекта: стек, сборка, соглашения).

## Стек

- Kotlin + Jetpack Compose (Canvas), Android.
- Пакет: `com.rkfsociety.sweetcolony`, исходники в `app/src/main/java/com/rkfsociety/sweetcolony/`.
- Сервера, сети, аналитики, рекламы и платежей в игре нет.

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
- **SettingsScreen.kt** — настройки (звук).
  Все экраны — отдельные файлы по соглашению AGENTS.md.
- **Game.kt** — логика уровня: класс `Game` держит сетку картины, буфер гнёзд
  (`columns`), панель, муравьёв; буфер — список колонок гнёзд (`Nest`) с
  связками (`linkId`); `setupLinks()` со 2-го уровня создаёт связки без
  дедлоков через проверку `isBufferSolvable()` (имитация разбора буфера);
  раскладка гнёзд детерминирована: `Random(levelNumber * 31L + 7)`
  (Game.kt, setupNests).
- **Picture.kt** — object `Pictures`: процедурная генерация картины уровня.
  Детерминирована по номеру уровня: `Random(levelNumber * 1_000_003L)`
  (Picture.kt, generate); сетка 100×124 (`W`/`H`); выбор цветов уровня —
  `levelPalette.indices.shuffled(rnd)`; мотив выбирается из 11 функций
  (сердце, звезда, гриб, цветок, дом, рыба, дерево, смайлик, ромб,
  яблоко, кот),
  раскраска слоями по расстоянию до контура (1–3 слоя по номеру уровня).
- **Theme.kt** — палитры: `levelPalette` (12 цветов, общая для сахара
  и муравьёв) и `SweetPalette` / `sweetColors()` для UI (MaterialTheme).
- **SoundEngine.kt** — процедурный звук: фоновая музыка и SFX, синтезируемые
  в PCM без внешних аудиофайлов; создание/освобождение привязаны к lifecycle
  в `App.kt`.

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

## Связанные документы

- [docs/gdd.md](gdd.md) — гейм-дизайн, источник правды по механикам.
- [AGENTS.md](../AGENTS.md) — правила проекта и сборка.

Документ актуализирован по состоянию текущего worktree (сверено с
исходниками `app/src/main/java/com/rkfsociety/sweetcolony/`).