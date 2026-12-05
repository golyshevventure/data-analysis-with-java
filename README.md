# Grants — учебный проект по Java (Java for Data Science)

Программа читает CSV-файл с грантами, отбрасывает некорректные строки, превращает каждую
корректную запись в объект класса `Grant`, складывает объекты в **Map** (id → грант) и печатает их.

## Структура проекта

```
Grants/
├─ pom.xml                         Maven: Java 27, зависимость Lombok
├─ src/main/java/
│  ├─ Grant.java                   класс данных (+ Lombok, метод print())
│  ├─ GrantAnalyzer.java           интерфейс: два бизнес-правила (макс. грант, места по годам)
│  ├─ GrantService.java            бизнес-логика: чтение CSV, Map, add/update/remove
│  └─ main.java                    точка входа: создать сервис и напечатать результат
├─ src/main/resources/
│  └─ Гранты.csv                   данные: 221 строка = 1 заголовок + 220 записей
├─ docs/
│  └─ lombok.md                    ПОДРОБНО: как работает Lombok (со схемами)
├─ TODO.md                         план и журнал работ
└─ README.md                       этот файл
```

## Как устроено: три класса и одна обязанность у каждого

```
main                 «пульт»      создать GrantService и попросить напечатать
  │  new GrantService()
  ▼
GrantService         «мозг»       читает файл, проверяет строки,
  │                               создаёт Map&lt;Integer, Grant&gt; — всё в КОНСТРУКТОРЕ
  │  new Grant(...)
  ▼
Grant                «данные»    хранит поля одной записи, печатает себя print()
```

**Создание объекта = чтение файла.** В `main` нет вызова `read()`: строка
`GrantService service = new GrantService();` сама запускает чтение CSV, потому что вся
загрузка выполняется в конструкторе сервиса. Диагностические строки в начале вывода
(`GrantService: объект создан, читаю /Гранты.csv` и `... чтение завершено`) это подтверждают.

## Что делает программа (по шагам)

Работа с файлом (шаги 1–6) — в конструкторе `GrantService`:

1. Открывает `src/main/resources/Гранты.csv` из classpath в кодировке UTF-8.
2. Читает все строки данных (без строки заголовка). Поток закрывается автоматически —
   используется **try-with-resources**.
3. Разбирает каждую строку на 6 полей, корректно учитывая запятые внутри кавычек.
4. Проверяет запись: если полей не 6, или пусты сумма/год/рабочие места, или числа не
   разбираются — строка **пропускается** (обработка ошибок через `try-catch`).
5. Для каждой корректной строки создаёт **объект `Grant`** (через конструктор всех полей).
6. Кладёт объект в **`Map<Integer, Grant>`** под очередной идентификатор (1, 2, 3, ...);
   `LinkedHashMap` сохраняет порядок файла.

Дальше `main` только выводит результат:

7. Печатает пропущенные строки, затем каждый объект его собственным методом **`print()`**,
   и итог.

**Ожидаемый результат запуска:** 2 диагностические строки сервиса + 218 строк-грантов +
2 сообщения о пропущенных строках + итоговая строка
`Всего записей в хранилище: 218 (пропущено некорректных: 2)`.

## Хранилище и операции над записями

Гранты хранятся в `Map<Integer, Grant>`: ключ — идентификатор записи (после загрузки
файла это 1…218), значение — объект `Grant`. Доступ по ключу не требует перебора.

| Операция | Метод | Что возвращает |
|---|---|---|
| вставка | `int addGrant(Grant grant)` | новый id (219, 220, ...); `null`-объект запрещён |
| чтение | `Grant getGrant(int id)` | объект или `null` |
| изменение | `Grant updateGrant(int id, Grant grant)` | прежний объект или `null`, если id нет |
| удаление | `Grant removeGrant(int id)` | удалённый объект или `null`, если id нет |
| снимок | `Map<Integer, Grant> getGrants()` | неизменяемая копия карты |

`updateGrant` использует `Map.replace`: несуществующий id не добавляется в карту.
Удалённые идентификаторы не переиспользуются — новая запись всегда получает следующий номер.

Проверено на реальных данных: загрузка → 218 записей (id 1…218); `addGrant` → id 219,
размер 219; `updateGrant(219, ...)` → вернул старый объект, год изменился на 2021;
`removeGrant(219)` → размер снова 218; `removeGrant/updateGrant(9999)` → `null`.
Удаление записи id 2 (Compass Coffee, 2014, 24 места) уменьшило итог 2014 года
с 825 до 801 места и убрало `Coffee Shop` из результата — аналитика считает по живому
хранилищу.

## Интерфейс `GrantAnalyzer`

Два бизнес-правила — два метода. Аннотации `@FunctionalInterface` здесь больше нет:
она допустима только при одном абстрактном методе.

```java
public interface GrantAnalyzer {
    String findCompanyWithMaxGrant(String businessType);
    Map<String, Integer> sumJobsByBusinessType(int fiscalYear);
}
```

`GrantService implements GrantAnalyzer`; оба метода проходят по уже загруженному
`ArrayList` (файл повторно не читается).

### `findCompanyWithMaxGrant(String businessType)`

Сравнивает `businessType` без учёта регистра и крайних пробелов, суммы — через
`BigDecimal.compareTo`. При равных суммах возвращается первая запись в файле.
Если записей такого типа нет (или передан `null`/пустая строка) — `null`.

| Аргумент | Результат |
|---|---|
| `"Restaurant"` | `Ivy & Coney` |
| `"restaurant"` | `Ivy & Coney` (регистр не важен) |
| `"Hair Salon"` | `Magic Fingers Hair Salon` |
| `"Gym"` | `Fit Physique, Inc. dba City Fitness Gym` |
| `"Retail"` | `Le Bustiere Boutique, LLC` |
| `"Нет такого"` | `null` |

### `sumJobsByBusinessType(int fiscalYear)`

Возвращает `Map<String, Integer>`: ключ — тип бизнеса, значение — сумма `jobsCount`
всех записей этого типа за указанный год. `LinkedHashMap` сохраняет порядок появления
типов в файле. Если записей за год нет — пустая карта.

Проверено на реальных данных:

| Год | Типов | Всего рабочих мест | Примеры |
|---|---|---|---|
| 2012 | 13 | 100 | `Clothing Store` → 12, `Bicycle Store` → 14 |
| 2013 | 17 | 153 | `Child Development Center` → 12, `Grocery Store` → 10 |
| 2014 | 37 | 825 | `Salon/Barbershop` → 112, `Restaurant` → 48, `Coffee Shop` → 24 |
| 2015 | 17 | 678 | `Restaurant/Eatery` → 163, `Digital Marketing` → 137 |
| 2016 | 57 | 1863 | `Restaurant` → 565, `Creative Production Agency` → 69 |
| 1999 | 0 | 0 | пустая карта |

## Поля класса `Grant` (все приватные)

| Поле | Тип | Что хранит |
|---|---|---|
| `companyName`  | `String`     | Название компании |
| `streetName`   | `String`     | Улица / адрес |
| `grantAmount`  | `BigDecimal` | Сумма гранта (деньги — точный тип) |
| `fiscalYear`   | `int`        | Фискальный год |
| `businessType` | `String`     | Тип бизнеса |
| `jobsCount`    | `int`        | Количество рабочих мест |

Геттеры, сеттеры, `toString()`, `equals()`, `hashCode()` и конструкторы генерируются
библиотекой **Lombok** по аннотациям `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`.

## Сборка и запуск

### Вариант 1. В IntelliJ IDEA (рекомендуется)
1. Включить обработку аннотаций (иначе Lombok не сгенерирует методы):
   `Settings → Build, Execution, Deployment → Compiler → Annotation Processors →`
   поставить галочку **Enable annotation processing**.
2. Убедиться, что установлен плагин **Lombok** (`Settings → Plugins`).
3. Запустить класс `main` (зелёная кнопка Run).

### Вариант 2. Из командной строки (JDK 27 + jar Lombok)
```bash
javac -proc:full -encoding UTF-8 -cp lombok-1.18.48.jar -d out \
      src/main/java/*.java
java -cp "out:src/main/resources" main        # Linux/macOS
java -cp "out;src/main/resources" main        # Windows
```
> Флаг `-proc:full` **обязателен** на JDK 23+: там обработка аннотаций по умолчанию
> отключена, и без флага Lombok не сгенерирует get/set/конструкторы (будет ошибка
> «cannot find symbol: method getX()»).

### Кодировка консоли
Если при запуске из терминала/в файл русский текст «поехал» (`System.out` берёт кодировку
консоли Windows), запускайте с явной UTF-8:
```bash
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp "out;src/main/resources" main
```
В консоли IntelliJ обычно и так UTF-8 — там дополнительных флагов не нужно.

## Lombok — кратко
Lombok — это «удобство на этапе компиляции»: он читает аннотации и **дописывает за тебя**
методы (get/set/toString/конструкторы) прямо в байткод. В рантайме его нет.
Подробное объяснение со схемами — в [`docs/lombok.md`](docs/lombok.md).
