import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Лизинг станков «График» — платёж месяца, форма ввода.
 *
 * Заготовка 20, пара 11. Студент: Скарбов Олег.
 *
 * Запуск:
 *   javac -encoding UTF-8 Форма_11_Скарбов.java
 *   java Форма_11_Скарбов
 *
 * Форма из пары 3–5 плюс поле «Сотрудник», история запросов и кнопка «Очистить»;
 * история хранится в файле рядом с программой и читается при запуске (пара 9);
 * журнал работы — отдельный файл рядом с программой (пара 11).
 * Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
 */
public class Форма_11_Скарбов {

    static final String TITLE = "Платёж месяца";   // подпись результата
    static final String REJECT = "Ввод не принят"; // ответ на испорченный ввод
    static final String HISTORY_EMPTY = "История пуста";
    static final String HISTORY_FILE_NAME = "история_Скарбов.txt";
    static final String LOG_FILE_NAME = "журнал_Скарбов.txt";

    /** Журнал работы: строки [INFO] и [ERROR] в файл рядом с программой. */
    private static final Logger LOG = createLogger();

    private static Logger createLogger() {
        Logger logger = Logger.getLogger("Форма_11_Скарбов");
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
            // журнал недоступен — форма всё равно работает
        }
        return logger;
    }
    static final double RATE = 0.1;
    static final Font FONT_MAIN = new Font("Segoe UI", Font.PLAIN, 16);
    static final Font FONT_RESULT = new Font("Segoe UI", Font.BOLD, 20);
    static final Font FONT_HISTORY = new Font("Segoe UI", Font.PLAIN, 14);                // 10 % от стоимости — одна десятая

    private final JTextField machineField = new JTextField(26);
    private final JTextField costField = new JTextField(26);
    private final JTextField monthsField = new JTextField(26);
    private final JTextField employeeField = new JTextField(26);
    private final JLabel resultLabel = label(" ");
    private final JTextArea historyArea = new JTextArea(8, 26);

    /** Подпись с крупным шрифтом. */
    static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(FONT_MAIN);
        return l;
    }

    // ---------------------------------------------------------------- числа

    /** Число так, как его показывает форма: 340000, а с копейками — 433.33. */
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

    /** Имя текущего пользователя Windows; если не пришло — пустая строка. */
    static String currentUserName() {
        try {
            String name = System.getProperty("user.name");
            return name == null ? "" : name.trim();
        } catch (Exception e) {
            return "";
        }
    }

    /** Время запроса в виде часы:минуты. */
    static String nowTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // ---------------------------------------------------------------- функции по стрелкам

    /** Пуск: начало работы формы — чистим прошлый результат. */
    void start() {
        resultLabel.setText(" ");
    }

    /** Ввод: прочитать поля «Станок», «Стоимость», «Месяцы». */
    Map<String, String> readFields() {
        Map<String, String> fields = new HashMap<>();
        fields.put("machine", machineField.getText().trim());
        fields.put("cost", costField.getText().trim());
        fields.put("months", monthsField.getText().trim());
        return fields;
    }

    /** Решение: ввод годен? Числа на месте, значения есть в ставках. */
    boolean inputAccepted(Map<String, String> fields) {
        if (fields.get("machine").isEmpty()) {
            return false;
        }
        try {
            double cost = toNumber(fields.get("cost"));
            int months = toMonths(fields.get("months"));
            return Double.isFinite(cost) && cost > 0 && months > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Вывод: нет — показать «Ввод не принят» без числа. */
    String showReject() {
        resultLabel.setText(REJECT);
        return REJECT;
    }

    /** Останов: конец ветки отказа. */
    void stopReject() {
    }

    /** Процесс: стоимость разделить на число месяцев. */
    double monthPart(Map<String, String> fields) {
        return toNumber(fields.get("cost")) / toMonths(fields.get("months"));
    }

    /** Процесс: прибавить одну десятую стоимости. Здесь стоит умножение. */
    double lineTotal(double part, Map<String, String> fields) {
        return part + toNumber(fields.get("cost")) * RATE;
    }

    /** Вывод: показать «Платёж месяца: » и число. */
    String showResult(double total) {
        String text = TITLE + ": " + money(total);
        resultLabel.setText(text);
        return text;
    }

    /** Останов: конец ветки «да». */
    void stop() {
    }

    /** Папка программы (рядом с ней лежат файлы истории и журнала). */
    static File appDir() {
        try {
            java.net.URL url = Форма_11_Скарбов.class.getProtectionDomain().getCodeSource().getLocation();
            File location = new File(url.toURI());
            return location.isFile() ? location.getParentFile() : location;
        } catch (Exception e) {
            return new File(".");
        }
    }

    /** Файл истории рядом с программой. */
    static File historyFile() {
        return new File(appDir(), HISTORY_FILE_NAME);
    }

    /** Прочитать историю из файла при запуске. */
    void loadHistory() {
        File file = historyFile();
        if (!file.isFile()) {
            historyArea.setText(HISTORY_EMPTY);
            return;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            StringBuilder sb = new StringBuilder();
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    sb.append(line).append("\n");
                }
            }
            historyArea.setText(sb.length() == 0 ? HISTORY_EMPTY : sb.toString());
            historyArea.setCaretPosition(historyArea.getDocument().getLength());
        } catch (IOException e) {
            historyArea.setText(HISTORY_EMPTY);
        }
    }

    /** Дописать строку истории в файл. */
    void saveHistoryLine(String line) {
        try {
            Files.write(historyFile().toPath(),
                    (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // история всё равно остаётся на экране
        }
    }

    /** Дописать в историю строку: время, сотрудник, ввод и фраза. */
    void addHistory(Map<String, String> fields, String phrase) {
        String line = nowTime() + ", " + employeeField.getText().trim()
                + ", " + fields.get("machine") + ", " + fields.get("cost")
                + ", " + fields.get("months") + " — " + phrase;
        if (historyArea.getText().equals(HISTORY_EMPTY)) {
            historyArea.setText("");
        }
        if (historyArea.getText().length() > 0 && !historyArea.getText().endsWith("\n")) {
            historyArea.append("\n");
        }
        historyArea.append(line + "\n");
        historyArea.setCaretPosition(historyArea.getDocument().getLength());
        saveHistoryLine(line);
        LOG.info(line);
    }

    /** Кнопка «Очистить»: убрать строки истории с экрана и из файла истории; журнал не трогаем. */
    void clearHistory() {
        historyArea.setText(HISTORY_EMPTY);
        try {
            Files.write(historyFile().toPath(), new byte[0]);
        } catch (IOException e) {
            // экран очищен
        }
        LOG.info(nowTime() + ", " + employeeField.getText().trim() + " — История очищена");
        packFrame();
    }

    /** Записать в журнал строку [ERROR] об отказе. */
    void logReject(Map<String, String> fields) {
        LOG.severe(nowTime() + ", " + employeeField.getText().trim()
                + ", " + fields.get("machine") + ", " + fields.get("cost")
                + ", " + fields.get("months") + " — " + REJECT);
    }

    /** Пересчитать размер окна под содержимое (результат, история). */
    void packFrame() {
        java.awt.Window w = SwingUtilities.getWindowAncestor(historyArea);
        if (w != null) {
            w.pack();
        }
    }

    /** Кнопка: только вызовы функций по стрелкам, формул здесь нет. */
    private void calculate() {
        start();
        Map<String, String> fields = readFields();
        if (!inputAccepted(fields)) {
            logReject(fields);
            showReject();
            stopReject();
            packFrame();
            return;
        }
        double part = monthPart(fields);
        double total = lineTotal(part, fields);
        String phrase = showResult(total);
        addHistory(fields, phrase);
        stop();
        packFrame();
    }

    public Форма_11_Скарбов() {
        JFrame frame = new JFrame(TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        GridBagConstraints c = new GridBagConstraints();

        // поле «Станок»
        c.gridx = 0; c.gridy = 0;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(label("Станок:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(machineField, c);

        // поле «Стоимость»
        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(label("Стоимость:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(costField, c);

        // поле «Месяцы»
        c.gridx = 0; c.gridy = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(label("Месяцы:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(monthsField, c);

        // поле «Сотрудник»: при запуске — имя пользователя Windows
        c.gridx = 0; c.gridy = 3; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(label("Сотрудник:"), c);

        employeeField.setText(currentUserName());
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(employeeField, c);

        // кнопки «Рассчитать» и «Очистить»
        machineField.setFont(FONT_MAIN);
        costField.setFont(FONT_MAIN);
        monthsField.setFont(FONT_MAIN);
        employeeField.setFont(FONT_MAIN);
        JButton button = new JButton("Рассчитать");
        JButton clearButton = new JButton("Очистить");
        button.setFont(FONT_MAIN);
        clearButton.setFont(FONT_MAIN);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(button);
        buttons.add(clearButton);
        c.gridx = 1; c.gridy = 4; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_END;
        c.insets = new Insets(14, 16, 0, 0);
        panel.add(buttons, c);

        // разделитель
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.CENTER;
        c.insets = new Insets(16, 0, 0, 0);
        panel.add(new JSeparator(), c);

        // строка результата
        resultLabel.setFont(FONT_RESULT);
        c.gridx = 0; c.gridy = 6; c.gridwidth = 2; c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(12, 0, 0, 0);
        panel.add(resultLabel, c);

        // история: под формой, в прокручиваемой рамке фиксированной высоты
        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        loadHistory();
        historyArea.setFont(FONT_HISTORY);
        historyArea.setBorder(null);
        JScrollPane historyScroll = new JScrollPane(historyArea);
        historyScroll.setPreferredSize(new Dimension(440, 170));
        historyScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        historyScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        historyScroll.setBorder(BorderFactory.createLineBorder(new Color(150, 150, 150)));
        c.gridx = 0; c.gridy = 7; c.gridwidth = 2; c.anchor = GridBagConstraints.LINE_START;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(12, 0, 0, 0);
        panel.add(historyScroll, c);

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);

        button.addActionListener(e -> calculate());
        clearButton.addActionListener(e -> clearHistory());
        machineField.addActionListener(e -> calculate());
        costField.addActionListener(e -> calculate());
        monthsField.addActionListener(e -> calculate());

        frame.setVisible(true);
        machineField.requestFocusInWindow();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(Форма_11_Скарбов::new);
    }
}

