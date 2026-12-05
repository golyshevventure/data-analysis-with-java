# Grants — учебный проект по Java (Java for Data Science)

Программа читает CSV-файл с грантами, отбрасывает некорректные строки, превращает каждую
корректную запись в объект класса `Grant`, складывает объекты в **массив** и печатает их.

## Структура проекта

```
Grants/
├─ pom.xml                         Maven: Java 27, зависимость Lombok
├─ src/main/java/
│  ├─ Grant.java                   класс данных (+ Lombok, метод print())
│  ├─ GrantAnalyzer.java           интерфейс: компания с максимальным грантом по типу
│  ├─ GrantService.java            бизнес-логика: чтение CSV, массив, реализация интерфейса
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
  │                               создаёт Grant[] — всё в КОНСТРУКТОРЕ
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
6. Складывает объекты в **массив `Grant[]`**, размер которого = числу корректных записей.

Дальше `main` только выводит результат:

7. Печатает пропущенные строки, затем каждый объект его собственным методом **`print()`**,
   и итог.

**Ожидаемый результат запуска:** 2 диагностические строки сервиса + 218 строк-грантов +
2 сообщения о пропущенных строках + итоговая строка
`Всего записей в массиве: 218 (пропущено некорректных: 2)`.

## Интерфейс `GrantAnalyzer`

Один метод — одно бизнес-правило:

```java
@FunctionalInterface
public interface GrantAnalyzer {
    String findCompanyWithMaxGrant(String businessType);
}
```

`GrantService implements GrantAnalyzer`: метод проходит по уже загруженному массиву
(файл повторно не читается), сравнивает `businessType` без учёта регистра и крайних
пробелов, а суммы — через `BigDecimal.compareTo`. При равных суммах возвращается первая
запись в файле. Если записей такого типа нет (или передан `null`/пустая строка) — `null`.

Пример (проверено на реальных данных):

| Аргумент | Результат |
|---|---|
| `"Restaurant"` | `Ivy & Coney` |
| `"restaurant"` | `Ivy & Coney` (регистр не важен) |
| `"Hair Salon"` | `Magic Fingers Hair Salon` |
| `"Gym"` | `Fit Physique, Inc. dba City Fitness Gym` |
| `"Retail"` | `Le Bustiere Boutique, LLC` |
| `"Нет такого"` | `null` |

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
      src/main/java/Grant.java src/main/java/GrantService.java src/main/java/main.java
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
