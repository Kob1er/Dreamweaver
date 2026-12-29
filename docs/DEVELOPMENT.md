# Разработка

Minecraft 1.20.1, Fabric. Для разработки нужна JDK 21, для игры Java 17+.

## Первая загрузка (GitHub Desktop)

1. Создайте на GitHub пустой репозиторий с веткой `main` и клонируйте его.
2. Распакуйте стартовый архив прямо в папку репозитория (включая `.github`).
3. Commit → Push. Сборка начнётся во вкладке **Actions**.

## Обновления

1. Откройте папку `updates` на GitHub → **Add file → Upload files**.
2. Загрузите `update-NNN.zip` (не распаковывая) и сделайте commit в `main`.
3. Workflow `apply-update` распакует архив и соберёт мод.
4. Если вы работаете локально, после этого сделайте **Pull**.

Архив повторяет структуру репозитория без лишней внешней папки.
Удаляемые файлы перечисляются в `DELETE.txt` в корне архива.
Изменения в `.github/` через архив не применяются, их коммитят напрямую.

## Где взять jar

Actions → нужный запуск → Artifacts → `dreamweaver-jar`.

## Проверка

Сервер:
- [ ] шаги Build и Smoke test зелёные;
- [ ] на своём сервере с Fabric Loader, Fabric API и GeckoLib 4.8 в логе есть `Dreamweaver initialized`.

Клиент:
- [ ] `./gradlew runClient` или jar вместе с Fabric API и GeckoLib 4.8 (Fabric 1.20.1) в `mods/`;
- [ ] в логе есть `Dreamweaver client initialized`, игра доходит до меню.
