import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * КЛАСС БИЗНЕС-ЛОГИКИ программы: читает CSV-файл с грантами и заполняет коллекцию объектов {@link Grant}.
 *
 * <p>Раньше вся эта работа лежала в {@code main}. Теперь она вынесена в отдельный класс,
 * и у каждого класса своя зона ответственности:</p>
 *
 * <pre>
 *   main          — «пульт»: создать сервис и попросить его напечатать результат;
 *   GrantService  — «мозг»: найти файл, прочитать строки, проверить их,
 *                   разобрать поля, создать объекты Grant и сложить их в ArrayList;
 *   Grant         — «данные»: хранить поля одной записи и уметь себя печатать.
 * </pre>
 *
 * <p><b>Ключевая идея: чтение файла происходит в конструкторе.</b> Поэтому одна строка</p>
 *
 * <pre>
 *   GrantService service = new GrantService();
 * </pre>
 *
 * <p>уже означает «прочитай файл и заполни список». Отдельный метод {@code read()} или
 * {@code load()} вызывать не нужно и нельзя забыть: объект не может существовать
 * в «полуготовом» виде — либо он создан вместе с данными, либо создание завершилось
 * исключением. Это называется «инициализация в конструкторе».</p>
 *
 * <p><b>Порядок работы конструктора:</b></p>
 * <ol>
 *   <li>запоминает путь к ресурсу (по умолчанию {@code /Гранты.csv});</li>
 *   <li>открывает ресурс из classpath и читает все непустые строки данных
 *       (первая строка-заголовок пропускается);</li>
 *   <li>создаёт {@code ArrayList<Grant>} и добавляет в него объект для каждой корректной
 *       строки, а некорректные строки складывает в список {@code skippedLines};</li>
 *   <li>сохраняет готовый список в поле {@code grants}.</li>
 * </ol>
 *
 * <p><b>Почему {@code ArrayList}, а не массив.</b> Массив требует заранее знать точный
 * размер: пришлось бы сначала считать корректные строки, а потом создавать массив.
 * {@code ArrayList} растёт сам при каждом {@code add()}, поэтому достаточно одного прохода
 * по строкам, и в списке не бывает пустых ({@code null}) ячеек.</p>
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
     * Готовый список грантов. Выбран {@code ArrayList}: размер не нужно знать заранее,
     * список растёт по мере добавления. Поле {@code final}: саму коллекцию нельзя
     * заменить другой после конструктора, поэтому она всегда соответствует файлу.
     */
    private final List<Grant> grants;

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
     * <p>Именно здесь, в конструкторе, выполняются шаги 2–4 из описания класса:
     * чтение строк, создание списка и его заполнение.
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

        // Шаги 3–4: создаём список и добавляем в него объекты Grant.
        this.grants = buildGrants(dataLines);

        System.out.println("GrantService: чтение завершено, список заполнен ("
                + grants.size() + " объектов, пропущено " + skippedLines.size() + ")");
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
     * Превращает строки CSV в список объектов {@link Grant}.
     *
     * <p>{@code ArrayList} растёт сам, поэтому достаточно одного прохода: каждая корректная
     * строка сразу превращается в объект и добавляется через {@code add()}. Если при
     * разборе числа всё же возникнет {@code NumberFormatException}, строка пропускается
     * и попадает в {@code skippedLines} — пустых элементов в списке не бывает.</p>
     *
     * @param dataLines строки данных из файла
     * @return список только корректных грантов
     */
    private List<Grant> buildGrants(List<String> dataLines) {
        List<Grant> result = new ArrayList<>();

        for (String line : dataLines) {
            List<String> fields = parseCsvLine(line);

            if (!isValidRecord(fields)) {
                skippedLines.add(line);
                continue;
            }

            try {
                result.add(new Grant(
                        fields.get(0),                                  // companyName
                        fields.get(1),                                  // streetName
                        new BigDecimal(cleanAmount(fields.get(2))),     // grantAmount
                        Integer.parseInt(fields.get(3).trim()),         // fiscalYear
                        fields.get(4),                                  // businessType
                        Integer.parseInt(fields.get(5).trim())          // jobsCount
                ));
            } catch (NumberFormatException e) {
                // Страховка: строка, которая прошла проверку, но всё-таки не разобралась.
                skippedLines.add(line);
            }
        }
        return result;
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
     * Возвращает неизменяемую копию списка грантов.
     *
     * <p>{@link List#copyOf} защищает внутреннее состояние сервиса: вызывающий код не может
     * изменить список (например, удалить элемент), и данные сервиса остаются целыми.</p>
     *
     * @return список объектов Grant только для чтения
     */
    public List<Grant> getGrants() {
        return List.copyOf(grants);
    }

    /** @return количество грантов в списке */
    public int size() {
        return grants.size();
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
     * <p>Алгоритм — один проход по уже загруженному списку {@code grants} (файл повторно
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

    /**
     * РЕАЛИЗАЦИЯ ВТОРОГО ПРАВИЛА {@link GrantAnalyzer}: сумма рабочих мест по типам бизнеса
     * за указанный фискальный год.
     *
     * <p>Алгоритм — один проход по списку {@code grants}:</p>
     * <ol>
     *   <li>записи другого года пропускаются ({@code fiscalYear != year});</li>
     *   <li>для каждой подходящей записи к сумме её типа прибавляется {@code jobsCount};</li>
     *   <li>тип, встретившийся впервые, добавляется в {@link LinkedHashMap}, поэтому порядок
     *       в результате совпадает с порядком появления типов в файле;</li>
     *   <li>{@code merge(..., Integer::sum)} заменяет «взять, прибавить, положить обратно»
     *       одной операцией и корректно работает, когда ключа ещё нет.</li>
     * </ol>
     *
     * <p>Пример: для 2014 года результат содержит 37 типов, а сумма всех значений — 825
     * рабочих мест.</p>
     *
     * @param fiscalYear фискальный год (например, 2014)
     * @return отображение «тип бизнеса → суммарное количество рабочих мест»; пустая карта,
     *         если записей за такой год нет
     */
    @Override
    public Map<String, Integer> sumJobsByBusinessType(int fiscalYear) {
        Map<String, Integer> jobsByType = new LinkedHashMap<>();

        for (Grant grant : grants) {
            if (grant.getFiscalYear() != fiscalYear) {
                continue;
            }
            // Пустой тип пропускаем: группировать записи без названия деятельности некуда.
            String businessType = grant.getBusinessType() == null
                    ? ""
                    : grant.getBusinessType().trim();
            if (businessType.isEmpty()) {
                continue;
            }
            jobsByType.merge(businessType, grant.getJobsCount(), Integer::sum);
        }
        return jobsByType;
    }
}
