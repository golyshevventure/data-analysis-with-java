/**
 * ТОЧКА ВХОДА программы.
 *
 * <p>Вся работа с файлом и данными вынесена в {@link GrantService}: именно его конструктор
 * читает {@code /Гранты.csv} из classpath и заполняет Map объектов {@link Grant}.
 * Задача {@code main} — создать сервис и показать результат.</p>
 *
 * <p><b>Обратите внимание на строку {@code new GrantService()}:</b> создание объекта
 * и есть чтение файла. Отдельного вызова {@code read()} нет — данные появляются
 * в момент создания сервиса (см. конструктор {@link GrantService#GrantService()}).</p>
 *
 * <pre>
 *   main
 *     │  new GrantService()
 *     ▼
 *   GrantService()  ── конструктор ──► читает /Гранты.csv
 *     │                                разбирает строки
 *     │                                создаёт Map&lt;Integer, Grant&gt; (id → грант)
 *     ▼
 *   service.printSkipped()   — сообщения о битых строках
 *   service.printAll()       — по одному print() на каждый Grant
 *   итог: size() и getSkippedCount()
 * </pre>
 */
public class main {

    /**
     * Запускает программу.
     *
     * @param args аргументы командной строки (не используются)
     */
    public static void main(String[] args) {

        GrantService service;
        try {
            // СОЗДАНИЕ ОБЪЕКТА = ЧТЕНИЕ ФАЙЛА.
            // Конструктор открывает ресурс, читает строки, проверяет их и заполняет карту.
            service = new GrantService();
        } catch (IllegalStateException e) {
            // Файл не найден или произошла ошибка ввода-вывода — сервис создать нельзя.
            System.out.println(e.getMessage());
            return;
        }

        // Сначала сообщаем о строках, которые не прошли проверку.
        service.printSkipped();

        // Затем просим каждый объект Grant представиться собственным методом print().
        service.printAll();

        // Итоговая строка: размер хранилища и число пропусков.
        System.out.println("Всего записей в хранилище: " + service.size()
                + " (пропущено некорректных: " + service.getSkippedCount() + ")");
    }
}
