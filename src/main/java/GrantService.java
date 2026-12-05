import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * КЛАСС БИЗНЕС-ЛОГИКИ программы: читает CSV-файл с грантами и заполняет массив объектов {@link Grant}.
 *
 * <p>Раньше вся эта работа лежала в {@code main}. Теперь она вынесена в отдельный класс,
 * и у каждого класса своя зона ответственности:</p>
 *
 * <pre>
 *   main          — «пульт»: создать сервис и попросить его напечатать результат;
 *   GrantService  — «мозг»: найти файл, прочитать строки, проверить их,
 *                   разобрать поля, создать объекты Grant и сложить их в массив;
 *   Grant         — «данные»: хранить поля одной записи и уметь себя печатать.
 * </pre>
 *
 * <p><b>Ключевая идея: чтение файла происходит в конструкторе.</b> Поэтому одна строка</p>
 *
 * <pre>
 *   GrantService service = new GrantService();
 * </pre>
 *
 * <p>уже означает «прочитай файл и заполни массив». Отдельный метод {@code read()} или
 * {@code load()} вызывать не нужно и нельзя забыть: объект не может существовать
 * в «полуготовом» виде — либо он создан вместе с данными, либо создание завершилось
 * исключением. Это называется «инициализация в конструкторе».</p>
 *
 * <p><b>Порядок работы конструктора:</b></p>
 * <ol>
 *   <li>запоминает путь к ресурсу (по умолчанию {@code /Гранты.csv});</li>
 *   <li>открывает ресурс из classpath и читает все непустые строки данных
 *       (первая строка-заголовок пропускается);</li>
 *   <li>считает, сколько строк корректны, — это будущий размер массива;</li>
 *   <li>создаёт {@code Grant[]} и заполняет его объектами, а некорректные строки
 *       складывает в список {@code skippedLines};</li>
 *   <li>сохраняет готовый массив в поле {@code grants}.</li>
 * </ol>
 *
 * <p><b>Обработка ошибок:</b> поток закрывается автоматически (try-with-resources),
 * ошибки ввода-вывода и отсутствие файла превращаются в {@link IllegalStateException}
 * с понятным сообщением — сервис не может «тихо» остаться без данных. Битые строки
 * (не тот размер, пустые или нечисловые сумма/год/места) не роняют программу:
 * они пропускаются и запоминаются для отчёта.</p>
 */
public class GrantService implements GrantAnalyzer {

    /** Путь по умолчанию: ресурс лежит в {@code src/main/resources}, в classpath — от корня. */
    public static final String DEFAULT_RESOURCE = "/Гранты.csv";

    /** Путь к читаемому ресурсу. Задаётся один раз при создании объекта. */
    private final String resourcePath;

    /**
     * Готовый массив грантов. Поле {@code final}: ссылку нельзя переприсвоить после
     * конструктора, поэтому массив всегда соответствует прочитанному файлу.
     */
    private final Grant[] grants;

    /** Строки, которые не удалось превратить в объект Grant (для отчёта). */
    private final List<String> skippedLines = new ArrayList<>();

    /** Сколько всего строк данных (без заголовка и пустых) было в файле. */
    private final int totalDataLines;

    /**
     * Создаёт сервис для стандартного файла {@value #DEFAULT_RESOURCE}.
     * Чтение файла начинается сразу — в этом конструкторе.
     */
    public GrantService() {
        this(DEFAULT_RESOURCE);
    }

    /**
     * Создаёт сервис для указанного ресурса и сразу читает его.
     *
     * <p>Именно здесь, в конструкторе, выполняются шаги 2–5 из описания класса:
     * чтение строк, подсчёт корректных записей, создание массива и его заполнение.
     * После возврата из конструктора объект полностью готов к работе.</p>
     *
     * @param resourcePath путь к CSV в classpath (начинается с «/»)
     * @throws IllegalStateException если ресурс не найден или произошла ошибка чтения
     */
    public GrantService(String resourcePath) {
        this.resourcePath = resourcePath;

        // Диагностическая строка: по ней в консоли видно, что чтение началось
        // в момент создания объекта, а не где-то позже.
        System.out.println("GrantService: объект создан, читаю " + resourcePath);

        // Шаг 2: читаем все строки данных в память.
        List<String> dataLines = readDataLines();
        this.totalDataLines = dataLines.size();

        // Шаги 3–5: считаем корректные записи, создаём и заполняем массив.
        this.grants = buildGrants(dataLines);

        System.out.println("GrantService: чтение завершено, массив заполнен ("
                + grants.length + " объектов, пропущено " + skippedLines.size() + ")");
    }

    /**
     * Открывает ресурс из classpath и читает его построчно.
     *
     * <p>Заголовок ({@code br.readLine()} до цикла) намеренно пропускается, пустые
     * строки не сохраняются. Кодировка — UTF-8, иначе русский текст «поедет».</p>
     *
     * @return строки данных без заголовка и пустых строк
     * @throws IllegalStateException если ресурс не найден или чтение не удалось
     */
    private List<String> readDataLines() {
        InputStream is = GrantService.class.getResourceAsStream(resourcePath);
        if (is == null) {
            throw new IllegalStateException("Файл " + resourcePath + " не найден в classpath.");
        }

        List<String> dataLines = new ArrayList<>();
        // try-with-resources сам закроет BufferedReader (и нижележащие потоки).
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            br.readLine(); // строка заголовка — пропускаем
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank()) {
                    dataLines.add(line);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Ошибка чтения файла " + resourcePath + ": " + e.getMessage(), e);
        }
        return dataLines;
    }

    /**
     * Превращает строки CSV в массив объектов {@link Grant}.
     *
     * <p>Сначала массив создаётся ровно по числу корректных записей (чтобы в нём не было
     * пустых ячеек), затем заполняется. Если при разборе числа всё же возникнет
     * {@code NumberFormatException}, строка пропускается, а массив в конце подрезается
     * через {@link Arrays#copyOf} — поэтому {@code null} в результате не остаётся.</p>
     *
     * @param dataLines строки данных из файла
     * @return массив только корректных грантов
     */
    private Grant[] buildGrants(List<String> dataLines) {
        // Первый проход: сколько записей годится.
        int validCount = 0;
        for (String line : dataLines) {
            if (isValidRecord(parseCsvLine(line))) {
                validCount++;
            }
        }

        Grant[] result = new Grant[validCount];
        int index = 0;

        // Второй проход: создаём объекты для корректных строк.
        for (String line : dataLines) {
            List<String> fields = parseCsvLine(line);

            if (!isValidRecord(fields)) {
                skippedLines.add(line);
                continue;
            }

            try {
                result[index] = new Grant(
                        fields.get(0),                                  // companyName
                        fields.get(1),                                  // streetName
                        new BigDecimal(cleanAmount(fields.get(2))),     // grantAmount
                        Integer.parseInt(fields.get(3).trim()),         // fiscalYear
                        fields.get(4),                                  // businessType
                        Integer.parseInt(fields.get(5).trim())          // jobsCount
                );
                index++;
            } catch (NumberFormatException e) {
                // Страховка: строка, которая прошла проверку, но всё-таки не разобралась.
                skippedLines.add(line);
            }
        }

        // Если что-то пропустили на втором проходе — убираем «хвост» массива.
        return Arrays.copyOf(result, index);
    }

    /**
     * Проверяет, можно ли из полей строки собрать объект {@link Grant}.
     *
     * <p>Запись корректна, если полей ровно 6, сумма/год/рабочие места не пусты и
     * действительно разбираются как числа. Проверка идёт «всерьёз» (через разбор),
     * поэтому число корректных строк, посчитанное заранее, совпадает с числом
     * созданных объектов.</p>
     *
     * @param fields поля одной строки
     * @return {@code true}, если строка годится для создания Grant
     */
    private boolean isValidRecord(List<String> fields) {
        if (fields.size() != 6) {
            return false;
        }
        if (fields.get(2).isBlank() || fields.get(3).isBlank() || fields.get(5).isBlank()) {
            return false;
        }
        try {
            new BigDecimal(cleanAmount(fields.get(2)));
            Integer.parseInt(fields.get(3).trim());
            Integer.parseInt(fields.get(5).trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Очищает денежную строку до «чистого» числа: убирает «$», запятые-разделители
     * тысяч и пробелы по краям.
     *
     * <p>Пример: {@code "$85,000.00 "} → {@code "85000.00"}.</p>
     *
     * @param raw исходный текст суммы
     * @return строка, пригодная для {@code new BigDecimal(...)}
     */
    private String cleanAmount(String raw) {
        return raw.replace("$", "").replace(",", "").trim();
    }

    /**
     * Разбивает строку CSV на поля, учитывая запятые внутри кавычек.
     *
     * <p>Обычный {@code split(",")} здесь не годится: в данных встречаются значения
     * вида {@code "Compass Coffee, LLC dba Compass Coffee"}. Поэтому запятая считается
     * разделителем только вне кавычек; сами кавычки в поле не попадают.</p>
     *
     * @param line одна строка CSV
     * @return список текстовых полей
     */
    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                insideQuotes = !insideQuotes;
            } else if (current == ',' && !insideQuotes) {
                fields.add(currentField.toString());
                currentField.setLength(0);
            } else {
                currentField.append(current);
            }
        }
        fields.add(currentField.toString());
        return fields;
    }

    /**
     * Возвращает копию массива грантов.
     *
     * <p>Копия защищает внутреннее состояние сервиса: вызывающий код может менять
     * свой массив, и это не повлияет на данные сервиса.</p>
     *
     * @return массив объектов Grant
     */
    public Grant[] getGrants() {
        return Arrays.copyOf(grants, grants.length);
    }

    /** @return количество грантов в массиве */
    public int size() {
        return grants.length;
    }

    /** @return количество строк, которые были пропущены как некорректные */
    public int getSkippedCount() {
        return skippedLines.size();
    }

    /** @return копия списка пропущенных строк (в исходном виде) */
    public List<String> getSkippedLines() {
        return List.copyOf(skippedLines);
    }

    /** @return сколько всего строк данных (без заголовка и пустых) было в файле */
    public int getTotalDataLines() {
        return totalDataLines;
    }

    /** @return путь к прочитанному ресурсу */
    public String getResourcePath() {
        return resourcePath;
    }

    /**
     * Печатает все гранты: для каждого объекта вызывается его собственный {@link Grant#print()}.
     */
    public void printAll() {
        for (Grant grant : grants) {
            grant.print();
        }
    }

    /**
     * Печатает строки, которые были пропущены при чтении, — по одной в строке.
     * Если пропусков не было, ничего не печатает.
     */
    public void printSkipped() {
        for (String line : skippedLines) {
            System.out.println("Пропущена некорректная строка: " + line);
        }
    }

    /**
     * РЕАЛИЗАЦИЯ ИНТЕРФЕЙСА {@link GrantAnalyzer}: ищет компанию с самым большим грантом
     * среди записей указанного типа бизнеса.
     *
     * <p>Алгоритм — один проход по уже загруженному массиву {@code grants} (файл повторно
     * не читается):</p>
     * <ol>
     *   <li>тип бизнеса нормализуется ({@code trim()}) и сравнивается без учёта регистра,
     *       поэтому {@code "restaurant"} найдёт {@code "Restaurant"};</li>
     *   <li>запоминается лучшая на данный момент запись {@code best};</li>
     *   <li>новая запись становится лучшей, только если её сумма <b>строго больше</b> —
     *       значит, при равных суммах остаётся первая встреченная в файле запись;</li>
     *   <li>сравнение денег идёт через {@link BigDecimal#compareTo}, а не {@code ==}:
     *       {@code BigDecimal} — объект, и {@code ==} сравнил бы ссылки, а не значения.</li>
     * </ol>
     *
     * @param businessType тип бизнеса; {@code null} и пустая строка дают {@code null}
     * @return название компании с максимальным грантом или {@code null}, если подходящих
     *         записей нет
     */
    @Override
    public String findCompanyWithMaxGrant(String businessType) {
        if (businessType == null) {
            return null;
        }
        String wanted = businessType.trim();
        if (wanted.isEmpty()) {
            return null;
        }

        Grant best = null;
        for (Grant grant : grants) {
            // Пропускаем записи другого типа. null-проверка — страховка на случай
            // пустого поля businessType в данных.
            if (grant.getBusinessType() == null
                    || !grant.getBusinessType().trim().equalsIgnoreCase(wanted)) {
                continue;
            }
            // Строго больше: при равенстве сумм лучшей остаётся первая по порядку запись.
            if (best == null || grant.getGrantAmount().compareTo(best.getGrantAmount()) > 0) {
                best = grant;
            }
        }
        return best == null ? null : best.getCompanyName();
    }
}
