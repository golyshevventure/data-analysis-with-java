import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * ТОЧКА ВХОДА учебного приложения: читает CSV с грантами и превращает его в массив объектов {@link Grant}.
 *
 * <p>Алгоритм по шагам:</p>
 * <ol>
 *   <li>открывает ресурс {@code /Гранты.csv} из classpath (папка {@code src/main/resources});</li>
 *   <li>читает все строки данных (без заголовка) в список строк — внутри try-with-resources;</li>
 *   <li>считает, сколько записей КОРРЕКТНЫ (это будет размер массива);</li>
 *   <li>создаёт массив {@code Grant[]} нужного размера и заполняет его объектами;</li>
 *   <li>печатает каждый объект его собственным методом {@code print()} и выводит итог.</li>
 * </ol>
 *
 * <p>Обработка ошибок: поток чтения закрывается автоматически (try-with-resources),
 * ошибки ввода-вывода перехватываются ({@code catch IOException}), а битые/нечисловые
 * строки пропускаются через {@code try-catch NumberFormatException}, не «роняя» программу.</p>
 */
public class main {

    /** Путь к ресурсу в classpath. Начальный «/» — поиск от корня classpath. */
    private static final String RESOURCE = "/Гранты.csv";

    /**
     * Запускает программу.
     *
     * @param args аргументы командной строки (в этой версии не используются)
     */
    public static void main(String[] args) {

        // =====================================================================
        // ШАГ 1. Открываем файл-ресурс из classpath.
        // getResourceAsStream возвращает поток байтов или null, если ресурс не найден.
        // =====================================================================
        InputStream is = main.class.getResourceAsStream(RESOURCE);
        if (is == null) {
            System.out.println("Файл " + RESOURCE + " не найден в classpath.");
            return; // без входного потока продолжать нельзя
        }

        // =====================================================================
        // ШАГ 2. Читаем все строки данных в список строк.
        // ---------------------------------------------------------------------
        // • try-with-resources (скобки после try) автоматически ЗАКРОЕТ BufferedReader
        //   (а вместе с ним InputStreamReader и InputStream) при выходе из блока,
        //   даже если возникнет исключение. Это и есть требуемая «обработка ошибок»:
        //   ресурс не останется открытым.
        // • InputStreamReader(..., UTF_8) превращает байты в текст в кодировке UTF-8
        //   (иначе русские буквы могут «поехать»).
        // • br.readLine() читает файл построчно до null (конец файла).
        // • Первую строку (заголовок) намеренно читаем и НЕ сохраняем.
        // • Пустые строки пропускаем (isBlank()).
        // =====================================================================
        List<String> dataLines = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            br.readLine(); // заголовок
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank()) {
                    dataLines.add(line);
                }
            }
        } catch (IOException e) {
            // Ошибка ввода-вывода во время чтения — сообщаем и корректно завершаемся.
            System.out.println("Ошибка чтения файла: " + e.getMessage());
            return;
        }

        // =====================================================================
        // ШАГ 3. Считаем, сколько записей КОРРЕКТНЫ.
        // ---------------------------------------------------------------------
        // Битые строки уже отфильтровываются (обработка настроена): сначала пробегаем
        // по всем строкам и через isValidRecord() проверяем, годится ли запись.
        // Число «годных» записей = будущий размер массива, чтобы массив был заполнен
        // объектами полностью, без «пустых» (null) ячеек.
        // =====================================================================
        int validCount = 0;
        for (String line : dataLines) {
            if (isValidRecord(parseCsvLine(line))) {
                validCount++;
            }
        }

        // Массив для ВСЕХ объектов. Размер = количеству корректных записей файла.
        // (Нужен вариант «размер = все строки файла, а битые остаются null» —
        //  замените validCount на dataLines.size(); всё остальное продолжит работать.)
        Grant[] grants = new Grant[validCount];

        // =====================================================================
        // ШАГ 4. Заполняем массив объектами Grant.
        // ---------------------------------------------------------------------
        // Вместо «голых» переменных (String company, int year, ...) на каждую строку
        // создаём ОБЪЕКТ класса данных через конструктор (используем «конструктор для
        // обязательных полей», сгенерированный Lombok @AllArgsConstructor).
        // index — позиция записи в массиве; растёт только для корректных записей.
        // =====================================================================
        int index = 0;
        int skipped = 0;
        for (String line : dataLines) {
            List<String> fields = parseCsvLine(line);

            // Некорректную строку пропускаем (не создаём объект, не занимаем ячейку).
            if (!isValidRecord(fields)) {
                skipped++;
                System.out.println("Пропущена некорректная строка: " + line);
                continue;
            }

            try {
                // Создаём объект Grant. Порядок аргументов = порядок полей конструктора.
                // new BigDecimal(...) — из очищенной от «$» и запятых строки.
                Grant grant = new Grant(
                        fields.get(0),                                  // companyName
                        fields.get(1),                                  // streetName
                        new BigDecimal(cleanAmount(fields.get(2))),     // grantAmount
                        Integer.parseInt(fields.get(3).trim()),         // fiscalYear
                        fields.get(4),                                  // businessType
                        Integer.parseInt(fields.get(5).trim())          // jobsCount
                );
                grants[index] = grant;
                index++;
            } catch (NumberFormatException e) {
                // Защита «на всякий случай»: если число всё-таки не разобралось,
                // строку пропускаем, программу не роняем.
                skipped++;
                System.out.println("Ошибка преобразования числа, строка пропущена: " + line);
            }
        }

        // =====================================================================
        // ШАГ 5. Вывод результата.
        // ---------------------------------------------------------------------
        // Для каждой ячейки массива вызываем метод print() САМОГО объекта — так
        // программа «просит объект представиться», а не печатает поля снаружи.
        // =====================================================================
        for (Grant grant : grants) {
            grant.print();
        }
        System.out.println("Всего записей в массиве: " + grants.length
                + " (пропущено некорректных: " + skipped + ")");
    }

    /**
     * Проверяет, является ли запись (уже разбитая на поля) корректной.
     *
     * <p>Запись считается корректной, если:</p>
     * <ul>
     *   <li>полей ровно 6;</li>
     *   <li>не пусты сумма (индекс 2), год (индекс 3) и рабочие места (индекс 5);</li>
     *   <li>сумма, год и рабочие места реально преобразуются в числа.</li>
     * </ul>
     *
     * <p>Проверка числовой разбором (try-catch) гарантирует, что на этапе заполнения
     * массива {@code NumberFormatException} уже не возникнет — значит количество
     * «годных» записей, посчитанное на шаге 3, совпадёт с числом созданных объектов,
     * и в массиве не будет пустых ячеек.</p>
     *
     * @param fields поля одной записи
     * @return {@code true}, если запись можно превратить в объект Grant
     */
    private static boolean isValidRecord(List<String> fields) {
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
     * Очищает денежную строку до «чистого» числа: убирает символ валюты «$»,
     * разделители тысяч-запятые и пробелы по краям.
     *
     * <p>Пример: {@code "$85,000.00 "} → {@code "85000.00"}.</p>
     *
     * @param raw исходный текст суммы из CSV
     * @return строка, пригодная для {@code new BigDecimal(...)}
     */
    private static String cleanAmount(String raw) {
        return raw.replace("$", "").replace(",", "").trim();
    }

    /**
     * Разбивает одну строку CSV на список текстовых полей, корректно учитывая запятые внутри кавычек.
     *
     * <p>Обычный {@code line.split(",")} не подходит: в данных встречаются значения в кавычках
     * с запятыми, например {@code "Compass Coffee, LLC dba Compass Coffee"} или сумма
     * {@code "$85,000.00 "}. Поэтому запятая считается разделителем ТОЛЬКО вне кавычек.</p>
     *
     * <p>Алгоритм — посимвольный проход с флагом {@code insideQuotes}:</p>
     * <ol>
     *   <li>символ {@code "} переключает флаг «внутри кавычек» и сам в поле не пишется;</li>
     *   <li>запятая ВНЕ кавычек завершает текущее поле и добавляет его в результат;</li>
     *   <li>любой другой символ (и запятая внутри кавычек) добавляется к текущему полю.</li>
     * </ol>
     *
     * <p>Метод только делит текст на поля; превращение в числа — позже, в {@code main()}.</p>
     *
     * @param line одна строка CSV без завершающего перевода строки
     * @return список полей; все элементы — строки
     */
    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                // Кавычка — служебная: переключаем флаг и НЕ добавляем её в поле.
                insideQuotes = !insideQuotes;
            } else if (current == ',' && !insideQuotes) {
                // Запятая вне кавычек — конец текущего поля.
                fields.add(currentField.toString());
                currentField.setLength(0);
            } else {
                // Обычный символ (или запятая внутри кавычек) — часть текущего поля.
                currentField.append(current);
            }
        }
        // Последнее поле после цикла (после него нет запятой).
        fields.add(currentField.toString());
        return fields;
    }
}
