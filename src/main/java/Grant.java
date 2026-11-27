import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * КЛАСС ДАННЫХ "Grant" — описывает ОДНУ запись (одну строку) из файла Гранты.csv.
 *
 * <p>Если CSV-файл — это таблица, то объект класса {@code Grant} — это одна её строка.
 * Каждому столбцу таблицы соответствует одно приватное поле класса:</p>
 *
 * <ul>
 *   <li>{@code companyName} — название компании;</li>
 *   <li>{@code streetName}  — улица / адрес;</li>
 *   <li>{@code grantAmount} — сумма гранта (деньги);</li>
 *   <li>{@code fiscalYear}  — фискальный год;</li>
 *   <li>{@code businessType}— тип бизнеса;</li>
 *   <li>{@code jobsCount}   — количество рабочих мест.</li>
 * </ul>
 *
 * <p><b>Почему все поля {@code private}?</b> Инкапсуляция: снаружи нельзя изменить поле
 * напрямую (например, записать в сумму строку вместо числа). Доступ идёт через методы
 * get/set, где при необходимости можно добавить проверки. Это делает объект управляемым
 * и защищает данные от «случайной порчи».</p>
 *
 * <p><b>Как тут работает Lombok (кратко).</b> Мы НЕ пишем вручную методы get/set,
 * конструкторы и toString — их генерирует библиотека Lombok прямо во время компиляции
 * по аннотациям над классом:</p>
 *
 * <pre>
 *   @Data               → генерирует get-теры и set-теры для всех полей,
 *                         а также toString(), equals(), hashCode();
 *   @NoArgsConstructor  → генерирует конструктор без аргументов:  new Grant();
 *   @AllArgsConstructor → генерирует конструктор со всеми полями:
 *                         new Grant(companyName, streetName, grantAmount,
 *                                   fiscalYear, businessType, jobsCount);
 * </pre>
 *
 * <p>Исходный код остаётся коротким и читаемым, а в скомпилированный {@code .class}
 * попадают уже готовые методы (их можно увидеть командой {@code javap}). Подробная схема
 * «как это работает под капотом» — в файле {@code docs/lombok.md}.</p>
 *
 * <p><b>Важно:</b> Lombok — это «удобство на этапе компиляции». В рантайме (когда программа
 * уже запущена) его нет, поэтому скорость и поведение не страдают.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Grant {

    /**
     * Название компании, получившей грант.
     * Пример: {@code "Compass Coffee, LLC dba Compass Coffee"}.
     */
    private String companyName;

    /**
     * Название улицы / адрес, к которому относится грант.
     * Пример: {@code "7th St NW/Georgia Avenue NW"}.
     */
    private String streetName;

    /**
     * Денежная сумма гранта.
     *
     * <p>Почему {@link BigDecimal}, а не {@code double}? Для денег {@code double} опасен:
     * двоичная запись дробей даёт погрешность (например, 0.1+0.2 != 0.3). {@code BigDecimal}
     * хранит десятичное число точно, что критично для денежных сумм.</p>
     */
    private BigDecimal grantAmount;

    /**
     * Фискальный (финансовый) год, к которому относится грант.
     * Пример: {@code 2014}.
     */
    private int fiscalYear;

    /**
     * Вид деятельности компании.
     * Пример: {@code "Restaurant"}, {@code "Salon/Barbershop"}.
     */
    private String businessType;

    /**
     * Количество рабочих мест, указанное в записи.
     * Пример: {@code 48}. Тип {@code int} — целое число.
     */
    private int jobsCount;

    /**
     * Печатает данные объекта в консоль в виде одной читаемой строки.
     *
     * <p>Метод {@code System.out.println(this)} передаёт объект {@code this} (то есть
     * сам текущий объект) в {@code println}. {@code println} автоматически вызывает у
     * объекта метод {@code toString()}, а {@code toString()} у нас сгенерирован Lombok
     * (аннотация {@code @Data}) и выводит все поля в виде
     * {@code Grant(companyName=..., streetName=..., ...)}.</p>
     *
     * <p>Именно этот метод использует {@code main}, чтобы печатать каждый грант —
     * так программа «просит объект представиться», а не лезет в его поля снаружи.</p>
     */
    public void print() {
        System.out.println(this);
    }
}
