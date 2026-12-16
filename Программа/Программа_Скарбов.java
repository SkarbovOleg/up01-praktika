import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Лизинг станков «График» — платёж месяца.
 * Вся программа в одном файле: форма и строковый режим.
 *
 * Заготовка 20. Студент: Скарбов Олег.
 *
 * Запуск:
 *   javac -encoding UTF-8 Программа_Скарбов.java
 *   java Программа_Скарбов              — форма
 *   java Программа_Скарбов --console    — строки станок;стоимость;месяцы
 *
 * Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
 */
public class Программа_Скарбов {

    static final String TITLE = "Платёж месяца";   // подпись результата
    static final String REJECT = "Ввод не принят"; // ответ на испорченный ввод
    static final String HISTORY_EMPTY = "История пуста";
    static final String HISTORY_FILE_NAME = "история_Скарбов.txt";
    static final String LOG_FILE_NAME = "журнал_Скарбов.txt";

    /** Журнал работы: строки [INFO] и [ERROR] в файл рядом с программой. */
    private static final Logger LOG = createLogger();

    private static Logger createLogger() {
        Logger logger = Logger.getLogger("Программа_Скарбов");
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
    static final String TOTAL = "Итого";           // общий итог по всем заказам
    static final double RATE = 0.1;
    static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_TITLE = new Font("Georgia", Font.BOLD, 28);
    static final Font FONT_RESULT = new Font("Georgia", Font.BOLD, 24);
    static final Font FONT_HISTORY = new Font("Segoe UI", Font.PLAIN, 13);

    static final Color C_BG = new Color(0xF4F1EA);
    static final Color C_SURFACE = new Color(0xFFFFFF);
    static final Color C_HEADER = new Color(0xEDE7DC);
    static final Color C_TEXT = new Color(0x1F2529);
    static final Color C_MUTED = new Color(0x6D787D);
    static final Color C_ACCENT = new Color(0xB45B3B);
    static final Color C_ACCENT_HOVER = new Color(0x9E4F32);
    static final Color C_BORDER = new Color(0xE4DED3);
    static final Color C_BORDER_STRONG = new Color(0xCEC6B9);
    static final Color C_SCROLL_THUMB = new Color(0xB8AFA1);
    static final Color C_SCROLL_HOVER = new Color(0x9A9083);

    /** Панель-карточка со скруглёнными углами. */
    static class RoundedPanel extends JPanel {
        private final int radius;
        private final boolean outline;
        private final Color bg;

        RoundedPanel(int radius, boolean outline, Color bg) {
            this.radius = radius;
            this.outline = outline;
            this.bg = bg;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(bg);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (outline) {
                g.setColor(C_BORDER);
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Кнопка с закруглёнными углами: основная (акцент) или светлая. */
    static class RoundedButton extends JButton {
        private final boolean primary;

        RoundedButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(FONT_BUTTON);
            setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setForeground(primary ? Color.WHITE : C_TEXT);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(size.width, Math.max(38, size.height));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = primary ? C_ACCENT : C_SURFACE;
            if (getModel().isRollover()) {
                fill = primary ? C_ACCENT_HOVER : new Color(0xF2EDE4);
            }
            if (getModel().isPressed()) {
                fill = primary ? new Color(0x8B4329) : new Color(0xE8E1D5);
            }
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(primary ? fill : C_BORDER_STRONG);
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Текстовое поле со скруглённой рамкой и акцентом при фокусе. */
    static class RoundedTextField extends JTextField {
        private boolean focused;

        RoundedTextField() {
            super(26);
            setOpaque(false);
            setFont(FONT_BASE);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            setForeground(C_TEXT);
            setCaretColor(C_ACCENT);
            setSelectionColor(C_ACCENT);
            setSelectedTextColor(Color.WHITE);
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(C_SURFACE);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(focused ? C_ACCENT : C_BORDER_STRONG);
            g.setStroke(new BasicStroke(focused ? 1.6f : 1f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(size.width, Math.max(40, size.height));
        }
    }

    /** Логотип: скруглённый квадрат с градиентом и шестерёнкой. */
    static class LogoBadge extends JComponent {
        private final int size;

        LogoBadge(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, C_ACCENT, size, size, C_ACCENT_HOVER));
            g.fillRoundRect(0, 0, size, size, 12, 12);
            drawGear(g, size / 2f, size / 2f, size * 0.22f, Color.WHITE);
            g.dispose();
        }
    }

    /** Шестерёнка для логотипа (Java 2D). */
    static void drawGear(Graphics2D g, float cx, float cy, float r, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(r * 0.42f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            int x1 = Math.round((float) (cx + Math.cos(a) * r * 0.80));
            int y1 = Math.round((float) (cy + Math.sin(a) * r * 0.80));
            int x2 = Math.round((float) (cx + Math.cos(a) * r * 1.45));
            int y2 = Math.round((float) (cy + Math.sin(a) * r * 1.45));
            g.drawLine(x1, y1, x2, y2);
        }
        g.setStroke(new BasicStroke(1f));
        g.fillOval(Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
        g.setColor(C_ACCENT_HOVER);
        g.fillOval(Math.round(cx - r * 0.42f), Math.round(cy - r * 0.42f),
                Math.round(r * 0.84f), Math.round(r * 0.84f));
    }

    /** Тонкая полоса прокрутки без стрелок. */
    static class FlatScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            button.setBorder(BorderFactory.createEmptyBorder());
            button.setFocusable(false);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            graphics.setColor(C_SURFACE);
            graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (!component.isEnabled() || bounds.width <= 0 || bounds.height <= 0) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isThumbRollover() ? C_SCROLL_HOVER : C_SCROLL_THUMB);
            int width = Math.max(5, bounds.width - 7);
            g.fillRoundRect(bounds.x + (bounds.width - width) / 2, bounds.y + 2,
                    width, Math.max(14, bounds.height - 4), width, width);
            g.dispose();
        }
    }

    /** Подпись над полем в карточке. */
    static void addLabeledField(JPanel card, int y, String title, RoundedTextField field) {
        JLabel label = new JLabel(title);
        label.setFont(FONT_LABEL);
        label.setForeground(C_MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        c.gridy = y;
        c.insets = new Insets(y == 0 ? 0 : 10, 0, 2, 0);
        card.add(label, c);
        c.gridy = y + 1;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(field, c);
    }

    // ---------------------------------------------------------------- числа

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

    // ---------------------------------------------------------------- строковый режим

    /** Разобранная строка заказа. */
    static class Order {
        final String machine;
        final double cost;
        final int months;

        Order(String machine, double cost, int months) {
            this.machine = machine;
            this.cost = cost;
            this.months = months;
        }
    }

    /**
     * Разбирает строку заказа вида: станок;стоимость;месяцы.
     * Бросает IllegalArgumentException, если строка плохая.
     */
    static Order parseLine(String line) {
        String[] parts = line.split(";", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        if (parts.length != 3) {
            throw new IllegalArgumentException("нужно ровно три поля: станок;стоимость;месяцы");
        }

        String machine = parts[0];
        String costRaw = parts[1];
        String monthsRaw = parts[2];

        // поле «станок»
        if (machine.isEmpty()) {
            throw new IllegalArgumentException("пустое поле «станок»");
        }

        // поле «стоимость»: число больше нуля
        costRaw = costRaw.replace("\u00a0", "").replace(" ", "").replace(",", ".");
        if (costRaw.isEmpty()) {
            throw new IllegalArgumentException("пустое поле «стоимость»");
        }
        double cost;
        try {
            cost = Double.parseDouble(costRaw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("стоимость не число");
        }
        if (!Double.isFinite(cost) || cost <= 0) {
            throw new IllegalArgumentException("стоимость должна быть больше нуля");
        }

        // поле «месяцы»: целое число больше нуля
        if (monthsRaw.isEmpty()) {
            throw new IllegalArgumentException("пустое поле «месяцы»");
        }
        int months;
        try {
            months = Integer.parseInt(monthsRaw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("месяцы не целое число");
        }
        if (months <= 0) {
            throw new IllegalArgumentException("месяцы должны быть больше нуля");
        }

        return new Order(machine, cost, months);
    }

    /** Консольный режим: строки до пустой строки или конца ввода. */
    static void consoleMode() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        List<Double> charges = new ArrayList<>();

        while (true) {
            String line = reader.readLine();
            if (line == null) {
                break;
            }
            if (line.trim().isEmpty()) {
                break;
            }
            try {
                Order order = parseLine(line);
                double payment = monthlyPayment(order.cost, order.months);
                charges.add(payment);
                System.out.println(TITLE + ": " + money(payment));
            } catch (IllegalArgumentException e) {
                System.out.println(REJECT);
            }
        }

        if (charges.size() > 1) {
            double sum = 0;
            for (double charge : charges) {
                sum += charge;
            }
            System.out.println(TOTAL + ": " + money(sum));
        }
    }

    // ---------------------------------------------------------------- форма

    private final RoundedTextField machineField = new RoundedTextField();
    private final RoundedTextField costField = new RoundedTextField();
    private final RoundedTextField monthsField = new RoundedTextField();
    private final RoundedTextField employeeField = new RoundedTextField();
    private final JLabel resultLabel = new JLabel(" ");
    private final JTextArea historyArea = new JTextArea(8, 26);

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
            java.net.URL url = Программа_Скарбов.class.getProtectionDomain().getCodeSource().getLocation();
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

    public Программа_Скарбов() {
        JFrame frame = new JFrame(TITLE + " — Лизинг станков «График»");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(C_BG);

        // шапка: логотип, название, подпись
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setBackground(C_HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, C_BORDER),
                BorderFactory.createEmptyBorder(12, 24, 12, 24)));

        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerLeft.setOpaque(false);
        headerLeft.add(new LogoBadge(40));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        JLabel appTitle = new JLabel("Лизинг станков «График»");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        appTitle.setForeground(C_TEXT);
        JLabel appSub = new JLabel("УП.01 · платёж месяца");
        appSub.setFont(FONT_SMALL);
        appSub.setForeground(C_MUTED);
        appTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        appSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(appTitle);
        titles.add(Box.createVerticalStrut(1));
        titles.add(appSub);
        headerLeft.add(titles);
        header.add(headerLeft, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        // содержимое
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.LINE_START;

        // заголовок страницы
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel headingText = new JPanel();
        headingText.setOpaque(false);
        headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));
        JLabel pageTitle = new JLabel("Платёж месяца");
        pageTitle.setFont(FONT_TITLE);
        pageTitle.setForeground(C_TEXT);
        JLabel pageSub = new JLabel("Стоимость / месяцы + 10 % стоимости");
        pageSub.setFont(FONT_SMALL);
        pageSub.setForeground(C_MUTED);
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        headingText.add(pageTitle);
        headingText.add(Box.createVerticalStrut(2));
        headingText.add(pageSub);
        heading.add(headingText, BorderLayout.WEST);
                RoundedButton lineButton = new RoundedButton("Строка заказа…", false);
        lineButton.addActionListener(e -> new LineWindow());
        heading.add(lineButton, BorderLayout.EAST);
        gc.gridy = 0;
        content.add(heading, gc);

        // карточка с полями
        RoundedPanel card = new RoundedPanel(14, true, C_SURFACE);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        addLabeledField(card, 0, "СТАНОК", machineField);
        addLabeledField(card, 2, "СТОИМОСТЬ", costField);
        addLabeledField(card, 4, "МЕСЯЦЫ", monthsField);
        employeeField.setText(currentUserName());
        addLabeledField(card, 6, "СОТРУДНИК", employeeField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        RoundedButton button = new RoundedButton("Рассчитать", true);
        RoundedButton clearButton = new RoundedButton("Очистить", false);
        buttons.add(clearButton);
        buttons.add(button);
        GridBagConstraints bc = new GridBagConstraints();
        bc.gridx = 0;
        bc.gridy = 8;
        bc.weightx = 1;
        bc.fill = GridBagConstraints.HORIZONTAL;
        bc.insets = new Insets(12, 0, 0, 0);
        card.add(buttons, bc);

        gc.gridy = 1;
        gc.insets = new Insets(14, 0, 0, 0);
        content.add(card, gc);

        // результат
        resultLabel.setFont(FONT_RESULT);
        resultLabel.setForeground(C_TEXT);
        gc.gridy = 2;
        gc.insets = new Insets(16, 0, 0, 0);
        content.add(resultLabel, gc);

        // история
        JLabel histTitle = new JLabel("ИСТОРИЯ ЗАПРОСОВ");
        histTitle.setFont(FONT_LABEL);
        histTitle.setForeground(C_MUTED);
        gc.gridy = 3;
        gc.insets = new Insets(18, 0, 0, 0);
        content.add(histTitle, gc);

        gc.gridy = 4;
        gc.insets = new Insets(6, 0, 0, 0);
        content.add(buildHistoryPanel(), gc);

        root.add(content, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);

        button.addActionListener(e -> calculate());
        clearButton.addActionListener(e -> clearHistory());
        machineField.addActionListener(e -> calculate());
        costField.addActionListener(e -> calculate());
        monthsField.addActionListener(e -> calculate());
        employeeField.addActionListener(e -> calculate());

        frame.setVisible(true);
        machineField.requestFocusInWindow();
    }

    /** Рамка с историей и тонкой полосой прокрутки. */
    private RoundedPanel buildHistoryPanel() {
        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        historyArea.setFont(FONT_HISTORY);
        historyArea.setForeground(C_TEXT);
        historyArea.setBackground(C_SURFACE);
        historyArea.setCaretColor(C_ACCENT);
        historyArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 8));
        loadHistory();

        JScrollPane historyScroll = new JScrollPane(historyArea);
        historyScroll.setBorder(null);
        historyScroll.getViewport().setBackground(C_SURFACE);
        historyScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        historyScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        historyScroll.getVerticalScrollBar().setUnitIncrement(16);
        historyScroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        historyScroll.getVerticalScrollBar().setUI(new FlatScrollBarUI());

        RoundedPanel historyPanel = new RoundedPanel(14, true, C_SURFACE);
        historyPanel.setLayout(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        historyPanel.add(historyScroll, BorderLayout.CENTER);
        historyPanel.setPreferredSize(new Dimension(440, 170));
        return historyPanel;
    }

    /** Окно строкового режима: одна строка заказа за раз. */
    static class LineWindow extends JFrame {
        private final RoundedTextField lineField = new RoundedTextField();
        private final JTextArea output = new JTextArea(8, 30);
        private double sum = 0;

        LineWindow() {
            super("Строка заказа — Лизинг станков «График»");
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            setResizable(false);

            JPanel root = new JPanel(new GridBagLayout());
            root.setBackground(C_BG);
            root.setBorder(BorderFactory.createEmptyBorder(18, 22, 20, 22));
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.LINE_START;

            JLabel title = new JLabel("Строка заказа");
            title.setFont(new Font("Georgia", Font.BOLD, 24));
            title.setForeground(C_TEXT);
            c.gridy = 0;
            root.add(title, c);

            JLabel sub = new JLabel("станок;стоимость;месяцы");
            sub.setFont(FONT_SMALL);
            sub.setForeground(C_MUTED);
            c.gridy = 1;
            c.insets = new Insets(2, 0, 12, 0);
            root.add(sub, c);

            c.gridy = 2;
            c.insets = new Insets(0, 0, 0, 0);
            root.add(lineField, c);

            RoundedButton calcButton = new RoundedButton("Рассчитать", true);
            JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            buttonRow.setOpaque(false);
            buttonRow.add(calcButton);
            c.gridy = 3;
            c.insets = new Insets(10, 0, 0, 0);
            root.add(buttonRow, c);

            output.setEditable(false);
            output.setFont(FONT_HISTORY);
            output.setForeground(C_TEXT);
            output.setBackground(C_SURFACE);
            output.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 8));

            JScrollPane scroll = new JScrollPane(output);
            scroll.setBorder(null);
            scroll.getViewport().setBackground(C_SURFACE);
            scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
            scroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            scroll.getVerticalScrollBar().setUI(new FlatScrollBarUI());

            RoundedPanel outputPanel = new RoundedPanel(14, true, C_SURFACE);
            outputPanel.setLayout(new BorderLayout());
            outputPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            outputPanel.add(scroll, BorderLayout.CENTER);
            outputPanel.setPreferredSize(new Dimension(440, 160));
            c.gridy = 4;
            c.insets = new Insets(12, 0, 0, 0);
            root.add(outputPanel, c);

            setContentPane(root);
            pack();
            setLocationRelativeTo(null);

            calcButton.addActionListener(e -> calculate());
            lineField.addActionListener(e -> calculate());
            setVisible(true);
        }

        private void calculate() {
            String line = lineField.getText();
            if (line.trim().isEmpty()) {
                output.append(TOTAL + ": " + money(sum) + "\n");
                sum = 0;
            } else {
                try {
                    Order order = parseLine(line);
                    double payment = monthlyPayment(order.cost, order.months);
                    output.append(TITLE + ": " + money(payment) + "\n");
                    sum += payment;
                } catch (IllegalArgumentException e) {
                    output.append(REJECT + "\n");
                }
            }
            lineField.selectAll();
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && (args[0].equals("--console") || args[0].equals("-c"))) {
            consoleMode();
            return;
        }
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(Программа_Скарбов::new);
    }
}
