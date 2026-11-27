import java.math.BigDecimal;

/**
 * Описывает один грант, то есть одну корректную строку данных из файла {@code Гранты.csv}.
 *
 * <p>Если CSV-файл представляет таблицу, то класс {@code Grant} описывает структуру одной
 * строки этой таблицы. Каждый столбец имеет соответствующее поле класса:</p>
 *
 * <ul>
 *     <li>{@code companyName} — название компании;</li>
 *     <li>{@code streetName} — название улицы или адрес;</li>
 *     <li>{@code grantAmount} — денежная сумма гранта;</li>
 *     <li>{@code fiscalYear} — фискальный год;</li>
 *     <li>{@code businessType} — тип бизнеса;</li>
 *     <li>{@code jobsCount} — количество рабочих мест.</li>
 * </ul>
 *
 * <p>Объект создаётся после того, как строка CSV уже разделена на отдельные значения,
 * а числовые значения преобразованы из текста в {@code int} или {@code BigDecimal}.
 * Таким образом, этот класс не читает файл и не разбирает CSV: его задача — хранить
 * данные одного гранта и предоставлять их текстовое представление.</p>
 */
public class Grant {

    /**
     * Название компании, получившей грант.
     *
     * <p>Модификатор {@code private} запрещает обращаться к полю напрямую из других
     * классов. Значение записывается через конструктор при создании объекта.</p>
     */
    private String companyName;

    /** Название улицы или адрес, связанный с грантом. */
    private String streetName;

    /**
     * Денежная сумма гранта.
     *
     * <p>Для денег выбран {@link BigDecimal}, а не {@code double}: он точно представляет
     * конечные десятичные значения и позволяет избежать характерных для двоичных чисел
     * с плавающей точкой погрешностей представления. Например, значение {@code 85000.00}
     * будет сохранено именно как десятичная сумма, а не как приближённое двоичное число.</p>
     */
    private BigDecimal grantAmount;

    /** Фискальный год, к которому относится грант. */
    private int fiscalYear;

    /** Вид деятельности компании, например ресторан, магазин или спортивный зал. */
    private String businessType;

    /** Количество рабочих мест, указанное в исходной записи. */
    private int jobsCount;

    /**
     * Создаёт новый объект гранта и заполняет все его поля.
     *
     * <p>Конструктор автоматически вызывается выражением {@code new Grant(...)}.
     * Значения аргументов должны передаваться в том же порядке, в котором перечислены
     * параметры ниже.</p>
     *
     * <p>В присваиваниях вида {@code this.companyName = companyName} правая переменная
     * является параметром конструктора, а запись {@code this.companyName} обозначает поле
     * создаваемого объекта. Ключевое слово {@code this} означает «текущий объект» и
     * позволяет различать поле и параметр, несмотря на одинаковые имена.</p>
     *
     * @param companyName название компании
     * @param streetName название улицы или адрес
     * @param grantAmount сумма гранта, уже очищенная от символов валюты и разделителей тысяч
     * @param fiscalYear фискальный год
     * @param businessType тип бизнеса
     * @param jobsCount количество рабочих мест
     */
    public Grant(
            String companyName,
            String streetName,
            BigDecimal grantAmount,
            int fiscalYear,
            String businessType,
            int jobsCount
    ) {
        // Каждый полученный параметр сохраняется в соответствующем поле нового объекта.
        this.companyName = companyName;
        this.streetName = streetName;
        this.grantAmount = grantAmount;
        this.fiscalYear = fiscalYear;
        this.businessType = businessType;
        this.jobsCount = jobsCount;
    }

    /**
     * Возвращает текстовое представление объекта со значениями всех его полей.
     *
     * <p>Метод {@code toString()} объявлен в классе {@link Object}, поэтому аннотация
     * {@code @Override} показывает, что здесь мы переопределяем стандартную реализацию.
     * Без переопределения при выводе объекта можно было бы получить техническую строку
     * вида {@code Grant@7ad041f3}, не содержащую значений полей.</p>
     *
     * <p>Метод автоматически используется, например, при вызове
     * {@code System.out.println(grant)}. Оператор {@code +} последовательно соединяет
     * текстовые фрагменты и значения полей в одну итоговую строку.</p>
     *
     * @return строка вида {@code Grant{companyName=..., streetName=..., ...}}
     */
    @Override
    public String toString() {
        return "Grant{" +
                "companyName=" + companyName +
                ", streetName=" + streetName +
                ", grantAmount=" + grantAmount +
                ", fiscalYear=" + fiscalYear +
                ", businessType=" + businessType +
                ", jobsCount=" + jobsCount +
                '}';
    }
}
