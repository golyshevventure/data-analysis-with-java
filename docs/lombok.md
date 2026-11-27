# Как работает Lombok (подробно, со схемами)

## 1. Что такое Lombok и зачем он нужен

В классе данных (`Grant`) много «механического» кода: на каждое поле нужен геттер и сеттер,
плюс `toString()`, `equals()`, `hashCode()`, конструкторы. Писать это руками — долго и скучно,
легко ошибиться.

**Lombok** — библиотека, которая генерирует этот код **за тебя** на этапе компиляции по
аннотациям над классом. Ты пишешь коротко:

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Grant {
    private String companyName;
    private BigDecimal grantAmount;
    // ... остальные поля, БЕЗ геттеров/сеттеров/конструкторов в исходнике
}
```

А получаешь полноценный класс, как будто всё это написано вручную.

## 2. Ключевая идея: Lombok работает на этапе КОМПИЛЯЦИИ, а не в рантайме

Lombok — это **annotation processor** (обработчик аннотаций). Он подключается к компилятору
`javac`, видит аннотации (`@Data`, ...) и **дописывает недостающие методы прямо в байткод**.
В исходном `.java` этих методов нет, но в готовом `.class` они уже есть.

### Схема «до/после» (ASCII)

```
 Grant.java  —  исходник, который пишешь ТЫ
 ┌─────────────────────────────────────────────────────────┐
 │  @Data  @NoArgsConstructor  @AllArgsConstructor         │
 │  public class Grant {                                   │
 │      private String companyName;                        │
 │      private BigDecimal grantAmount;                    │
 │      private int fiscalYear;  // ...                     │
 │      public void print() { System.out.println(this); }  │
 │  }                                                       │
 └─────────────────────────────────────────────────────────┘
                         │
                         │  javac  (компиляция)
                         │  + Lombok как ОБРАБОТЧИК АННОТАЦИЙ
                         ▼
 ┌─────────────────────────────────────────────────────────┐
 │  Lombok читает аннотации и ДОПИСЫВАЕТ в байткод:        │
 │    • getCompanyName() / setCompanyName(...) для полей   │
 │    • toString(), equals(), hashCode()                   │
 │    • Grant()  и  Grant(все 6 полей)                     │
 └─────────────────────────────────────────────────────────┘
                         │
                         ▼
 Grant.class  —  байткод УЖЕ содержит все методы           ← это и грузит JVM
                         │
                         ▼
 Запуск программы (java main):  Lombok больше НЕ нужен ────┘
```

### Та же схема как диаграмма (рендерится на GitHub)

```mermaid
flowchart TD
    A["Grant.java<br/>исходник + аннотации<br/>@Data / @NoArgsConstructor / @AllArgsConstructor"]
    B["Lombok (annotation processor)<br/>во время javac"]
    C["Grant.class<br/>байткод с get/set/toString/equals/hashCode<br/>+ конструкторы Grant() и Grant(...)"]
    D["java main — выполнение программы<br/>Lombok здесь уже НЕ участвует"]

    A -->|пишешь вручную| B
    B -->|дописывает методы в байткод| C
    C -->|JVM загружает класс| D

    style A fill:#eef,stroke:#445
    style B fill:#ffe,stroke:#885
    style C fill:#efe,stroke:#484
    style D fill:#fee,stroke:#844
```

## 3. Что генерирует каждая аннотация

| Аннотация | Что добавляет в класс |
|---|---|
| `@Data` | геттеры + сеттеры для всех полей, `toString()`, `equals()`, `hashCode()` |
| `@Getter` / `@Setter` | только геттеры / только сеттеры (для всех полей или для одного) |
| `@NoArgsConstructor` | конструктор **без аргументов**: `new Grant()` |
| `@AllArgsConstructor` | конструктор **со всеми полями**: `new Grant(name, street, amount, year, type, jobs)` |
| `@RequiredArgsConstructor` | конструктор только для обязательных (`final`/`@NonNull`) полей |
| `@ToString` | метод `toString()` |
| `@EqualsAndHashCode` | `equals()` и `hashCode()` |

**У нас используются три:** `@Data` + `@NoArgsConstructor` + `@AllArgsConstructor`.
Почему именно так:
- `@Data` даёт get/set/`toString` — избавляет от рутины и даёт метод `toString()`,
  который использует наш `print()`;
- `@NoArgsConstructor` — конструктор без аргументов (требование задания);
- `@AllArgsConstructor` — «конструктор для обязательных полей» (наш `main` создаёт объект
  сразу со всеми значениями).

## 4. Почему `scope = provided` в `pom.xml`

```xml
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <version>1.18.48</version>
    <scope>provided</scope>
</dependency>
```

`provided` = «нужен только для компиляции». Lombok отрабатывает во время `javac`, а когда
программа уже запущена — его классы не нужны (все методы уже внутри `Grant.class`). Поэтому
он не тянется в рантайм и не раздувает сборку.

## 5. Как это выглядит «до и после» компиляции (доказательство)

Команда `javap -p Grant` (просмотр байткода) показывает методы, которых **нет** в исходнике
`Grant.java`, но которые **есть** в `Grant.class` благодаря Lombok:

```
public void print();
public java.lang.String getCompanyName();
public java.math.BigDecimal getGrantAmount();
public int getFiscalYear();
public void setCompanyName(java.lang.String);
public void setGrantAmount(java.math.BigDecimal);
public int getJobsCount();
...
public boolean equals(java.lang.Object);
public int hashCode();
public java.lang.String toString();
public Grant();                                   ← конструктор без аргументов
public Grant(java.lang.String, java.lang.String, java.math.BigDecimal,
             int, java.lang.String, int);         ← конструктор всех полей
```

Если этих методов в списке нет — значит Lombok **не отработал** (см. раздел 6).

## 6. Требования и подводные камни (важно!)

1. **IDE: включить обработку аннотаций.** В IntelliJ:
   `Settings → Build, Execution, Deployment → Compiler → Annotation Processors →`
   галочка **Enable annotation processing**. Иначе IDE не сгенерирует методы и подсветит
   ошибки «cannot find symbol».
2. **IDE: плагин Lombok** должен быть установлен (`Settings → Plugins`).
3. **JDK 23+ и ручной `javac`: флаг `-proc:full` обязателен.** Начиная с JDK 23 обработка
   аннотаций по умолчанию отключена. Без `-proc:full` Lombok молча не сработает.
   В Maven это закрыто настройкой `maven-compiler-plugin` с `<proc>full</proc>` и
   `annotationProcessorPaths` (см. `pom.xml`).
4. **Версия Lombok должна поддерживать твой JDK.** У нас JDK 27 → Lombok 1.18.48
   (актуальная версия поддерживает новые JDK). Старый Lombok на новом JDK падает.
5. **Lombok не работает «в рантайме»** и не меняет поведение кода — он лишь экономит время
   на написании шаблонного кода.

## 7. Итог одной фразой

> Lombok — это генератор шаблонного кода на этапе компиляции: пишешь аннотации — получаешь
> готовые get/set/toString/конструкторы в `.class`, при этом исходник остаётся коротким,
> а в рантайме библиотека не нужна.
