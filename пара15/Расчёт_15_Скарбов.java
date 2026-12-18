import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Лизинг станков «График» — файл расчёта.
 *
 * Заготовка 20, пара 15. Студент: Скарбов Олег.
 * Здесь цены (ставка) и фраза с результатом, запись в историю и строку в журнал.
 * Файл формы (Форма_15_Скарбов.java) ставок не знает.
 *
 * Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
 */
public class Расчёт_15_Скарбов {

    static final String TITLE = "Платёж месяца";
    static final String REJECT = "Ввод не принят";
    static final double RATE = 0.1;                   // 10 % от стоимости — одна десятая
    static final String HISTORY_FILE_NAME = "история_Скарбов.txt";
    static final String LOG_FILE_NAME = "журнал_Скарбов.txt";

    /** Журнал работы: строки [INFO] и [ERROR] в файл рядом с программой. */
    private static final Logger LOG = createLogger();

    private static Logger createLogger() {
        Logger logger = Logger.getLogger("Расчёт_15_Скарбов");
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        try {
            FileHandler handler = new FileHandler(new File(appDir(), LOG_FILE_NAME).getPath(), true);
            handler.setEncoding("UTF-8");
            handler.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord record) {
                    String level = record.getLevel().getName();
                    if ("SEVERE".equals(level)) {
                        level = "ERROR";
                    }
                    return "[" + level + "] " + record.getMessage() + System.lineSeparator();
                }
            });
            logger.addHandler(handler);
        } catch (IOException e) {
            // журнал недоступен — расчёт всё равно работает
        }
        return logger;
    }

    /** Папка программы: рядом с ней лежит журнал. */
    static File appDir() {
        try {
            java.net.URL url = Расчёт_15_Скарбов.class.getProtectionDomain().getCodeSource().getLocation();
            File location = new File(url.toURI());
            return location.isFile() ? location.getParentFile() : location;
        } catch (Exception e) {
            return new File(".");
        }
    }

    /** Папка истории: рабочий стол пользователя (если есть), иначе папка программы. */
    static File historyDir() {
        String home = System.getProperty("user.home");
        if (home != null && !home.isEmpty()) {
            File desktop = new File(home, "Desktop");
            if (desktop.isDirectory()) {
                return desktop;
            }
        }
        return appDir();
    }

    static File historyFile() {
        return new File(historyDir(), HISTORY_FILE_NAME);
    }

    // ---------------------------------------------------------------- числа и фраза

    /** Число так, как его показывает программа: 340000, а с копейками — 433.33. */
    static String money(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }

    /** Число из поля формы: пробелы внутри и запятая допускаются. */
    static double toNumber(String text) {
        return Double.parseDouble(text.replace("\u00a0", "").replace(" ", "").replace(",", "."));
    }

    /** Целое число месяцев из поля формы. */
    static int toMonths(String text) {
        return Integer.parseInt(text.trim());
    }

    /** Платёж месяца = стоимость / число месяцев + одна десятая стоимости. */
    static double monthlyPayment(double cost, int months) {
        return cost / months + cost * RATE;
    }

    /** Фраза с результатом: «Платёж месяца: 340000». */
    public static String phrase(double total) {
        return TITLE + ": " + money(total);
    }

    /** Время записи в виде часы:минуты. */
    static String nowTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    /** Кусок строки про сотрудника: «Имя, »; если сотрудник не указан — ничего. */
    static String employeePrefix(String employee) {
        String name = employee == null ? "" : employee.trim();
        return name.isEmpty() ? "" : name + ", ";
    }

    /** Ввод годен: поля заполнены, числа положительные. */
    public static boolean inputAccepted(String machine, String costRaw, String monthsRaw) {
        if (machine == null || machine.trim().isEmpty()) {
            return false;
        }
        try {
            double cost = toNumber(costRaw);
            int months = toMonths(monthsRaw);
            return Double.isFinite(cost) && cost > 0 && months > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- расчёт

    /**
     * Главная точка файла расчёта: считает фразу, добавляет запись в историю
     * и пишет строку в журнал. Возвращает фразу или «Ввод не принят».
     */
    public static String finish(String machine, String employee, String costRaw, String monthsRaw) {
        String machineText = machine == null ? "" : machine.trim();
        String employeeText = employee == null ? "" : employee.trim();
        String costText = costRaw == null ? "" : costRaw.trim();
        String monthsText = monthsRaw == null ? "" : monthsRaw.trim();

        if (!inputAccepted(machineText, costText, monthsText)) {
            LOG.severe(nowTime() + ", " + employeePrefix(employeeText) + machineText + ", "
                    + costText + ", " + monthsText + " — " + REJECT);
            return REJECT;
        }

        double total = monthlyPayment(toNumber(costText), toMonths(monthsText));
        String phrase = phrase(total);
        String line = nowTime() + ", " + employeePrefix(employeeText) + machineText + ", "
                + costText + ", " + monthsText + " — " + phrase;
        saveHistoryLine(line);
        LOG.info(line);
        return phrase;
    }

    /** Строки истории из файла (пустая строка, если истории нет). */
    public static String historyText() {
        File file = historyFile();
        if (!file.isFile()) {
            return "";
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    sb.append(line).append("\n");
                }
            }
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    static void saveHistoryLine(String line) {
        try {
            Files.write(historyFile().toPath(),
                    (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // строка останется только на экране
        }
    }

    /** Кнопка «Очистить»: историю очищаем, журнал не трогаем. */
    public static void clearAll(String employee) {
        try {
            Files.write(historyFile().toPath(), new byte[0]);
        } catch (IOException e) {
            // экран всё равно очищен
        }
        String name = employee == null ? "" : employee.trim();
        LOG.info(nowTime() + (name.isEmpty() ? "" : ", " + name) + " — История очищена");
    }
}
