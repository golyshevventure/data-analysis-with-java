# TODO — Настройка контроля версий и публикация на GitHub

- **Проект:** Grants (учебный, Java for Data Science / Netology)
- **Файл создан:** 2026-11-27 15:38 (UTC+12)
- **Цель:** настроить Git, убрать токен из-под контроля версий, создать репозиторий на GitHub и сделать первый пуш (далее — регулярные пуши).

## Легенда статусов
- ⬜ не начато
- 🟨 в работе
- ✅ готово
- ⚠️ риск / нужен твой ответ

---

## 0. Что обнаружено при осмотре (исходные данные)

- Проект Maven, `groupId ru.netology.ngolyshev`, `artifactId Grants`, `pom.xml` настроен на Java 27, кодировка UTF-8.
- Git **не инициализирован** (`fatal: not a git repository`).
- `.gitignore` уже есть (сгенерирован IDEA/Netology), но записи про `.env` в нём **нет**.
- В корне лежат **два лишних файла с токеном**: `.env.env` и `.env.txt` (оба по 53 байта, **идентичны**, содержимое = `GITHUB_TOKEN=ghp_...`, без перевода строки в конце). Правильного `.env` пока нет.
- Инструменты в PATH:
  - `git` — установлен (2.53.0) ✅
  - `gh` (GitHub CLI) — **не установлен** ❌ → репозиторий создадим через GitHub REST API токеном.
  - `mvn` — **не установлен** ❌ (для сборки IDEA использует свой JDK `axiomjdk-27`; для версионирования не критично).
  - `java` в PATH — Java 8 (старая; на сборку через IDEA не влияет).
- Глобальные `git user.name` / `user.email` **не заданы** → настроим локально для этого репозитория.

## ✅ Решения приняты (пользователь)

1. **Имя репозитория:** `data-analysis-with-java` (из «Data analys with Java»; пробелы и опечатка поправлены — GitHub не допускает пробелы в имени).
2. **Видимость:** **Public.**
3. **Служебные папки:** игнорируем `.aiforopenide/`, полностью `.idea/`, а также `target/`, `*.iml` — в репозиторий только код программы.

---

## 1. Создать TODO.md (этот файл)
- [x] ✅ Файл `TODO.md` создан с планом и чек-листом.

## 2. Привести в порядок секреты и `.gitignore`
- [x] ✅ Сведён токен в единый `.env` (взято содержимое `.env.env`, оба файла идентичны).
- [x] ✅ Удалены дубли `.env.env` и `.env.txt`.
- [x] ✅ В `.gitignore` добавлены `.env` и `.env.*`.
- [x] ✅ В `.gitignore` добавлены `.aiforopenide/` и `.idea/`.
- [x] ✅ Проверено: `git check-ignore -v .env` → правило в `.gitignore` (строка 42), файл игнорируется.

## 3. Инициализация локального репозитория
- [x] ✅ `git init -b main`.
- [x] ✅ Локальный автор коммитов: `user.name = Nikita`, `user.email = golyshevventure@gmail.com` (аккаунт `golyshevventure`).
- [x] ✅ `git add -A`; в индекс попали `.gitignore, TODO.md, pom.xml, src/...`; `.env` в индекс НЕ попал (проверено).
- [x] ✅ Первый коммит: `7054545 Initial commit: Grants CSV parser (Java)`.

## 4. Создать репозиторий на GitHub
- [x] ✅ Токен (заменённый) проверен: `GET /user` → `200 OK`, аккаунт `golyshevventure`, scope `repo` есть.
- [x] ✅ Создан публичный репозиторий `golyshevventure/data-analysis-with-java` (`POST /user/repos` → `201 Created`).
- [x] ✅ Remote `origin` = `https://github.com/golyshevventure/data-analysis-with-java.git` (чистый, без токена).

## 5. Первый пуш
- [x] ✅ Токен передан без записи в `.git/config`/историю: одноразовый URL + `credential.helper=` + `GIT_TERMINAL_PROMPT=0`; временный cred-файл удалён.
- [x] ✅ `git push main -> main` → `* [new branch] main -> main`, exit 0.
- [x] ✅ На GitHub НЕТ `.env`/служебных папок (см. Этап 6).

## 6. Проверка и завершение
- [x] ✅ `git remote -v` — URL чистый, без токена.
- [x] ✅ `git log --oneline` — `7054545 Initial commit...`.
- [x] ✅ API: root = `.gitignore, TODO.md, pom.xml, src`; `GET /contents/.env` → **404** (отсутствует); дерево содержит `src/main/java/Grant.java`, `main.java`, `src/main/resources/Гранты.csv`.
- [x] ✅ Upstream: `git status -sb` = `## main...origin/main` (без ahead/behind).
- [x] ✅ Отметки внесены в этот `TODO.md`.

---

## Журнал выполнения

| Дата/время | Этап | Что сделано | Статус |
|---|---|---|---|
| 2026-11-27 15:38 | 1 | Создан TODO.md с планом | ✅ |
| 2026-11-27 15:44 | 2 | Создан `.env`, удалены дубли `.env.env`/`.env.txt`, дополнен `.gitignore`; `git check-ignore` подтвердил | ✅ |
| 2026-11-27 15:45 | 3 | `git init -b main` | ✅ |
| 2026-11-27 15:46 | 4 | Токен v1 → **HTTP 401 Bad credentials** (недействителен) | ❌ |
| 2026-11-27 15:56 | 3 | Новый токен OK (200, `golyshevventure`); config, add, commit `7054545` | ✅ |
| 2026-11-27 15:56 | 4 | Репозиторий `data-analysis-with-java` создан (201, public) | ✅ |
| 2026-11-27 15:56 | 5 | Push `main -> main` успешно, exit 0 | ✅ |
| 2026-11-27 15:56 | 6 | Проверки: `.env`=404, upstream `origin/main`, файлы на месте | ✅ |

## Примечания / риски
- **Безопасность:** `.env` в `.gitignore`; проверено до первого коммита и после пуша (на GitHub `GET /contents/.env` → 404). В историю токен не попал.
- **Как пушить дальше:** `git add -A && git commit -m "..." && git push`. Токен хранится только в `.env` (не в `.git/config`); скажешь — настрою удобный постоянный способ (credential helper, читающий `.env`), чтобы не подставлять его каждый раз.
- `mvn` не установлен: локально из терминала проект не собрать, но IDEA собирает своим JDK 27. Для версионирования/пуша не мешает.
- Папка проекта синкается в OneDrive, а `.env` с токеном лежит внутри неё → секрет уезжает в облако. По-хорошему вынести `.env` за пределы OneDrive; скажешь — сделаю.
- **Старый (первый) токен** был недействителен — если он реальный, стоит отозвать на GitHub.
