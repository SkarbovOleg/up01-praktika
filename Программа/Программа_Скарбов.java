import javax.swing.*;
import javax.swing.table.*;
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
    static final Color C_ACCENT_SOFT = new Color(0xF7E8E1);
    static final Color C_SURFACE_ALT = new Color(0xF9F6F0);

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
    private final CardLayout cardsLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardsLayout);
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"ВРЕМЯ", "СОТРУДНИК", "СТАНОК", "СТОИМОСТЬ", "МЕСЯЦЫ", "ПЛАТЁЖ"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private StatCard statCount;
    private StatCard statSum;
    private StatCard statAvg;
    private StatCard statMax;
    private BarChartPanel chartPanel;
    private SidebarButton navCalc;
    private SidebarButton navHistory;
    private SidebarButton navStats;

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

    /** Папка для истории: рабочий стол пользователя (если есть), иначе папка программы. */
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

    /** Файл истории: на рабочем столе (или рядом с программой, если рабочего стола нет). */
    static File historyFile() {
        return new File(historyDir(), HISTORY_FILE_NAME);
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

    /** Кусок строки про сотрудника: «Имя, »; если сотрудник не указан — ничего. */
    static String employeePrefix(String employee) {
        String name = employee == null ? "" : employee.trim();
        return name.isEmpty() ? "" : name + ", ";
    }

    /** Кусок строки про сотрудника: «, Имя»; если сотрудник не указан — ничего. */
    static String employeeSuffix(String employee) {
        String name = employee == null ? "" : employee.trim();
        return name.isEmpty() ? "" : ", " + name;
    }

    /** Дописать в историю строку: время, сотрудник, ввод и фраза (без пустого сотрудника). */
    void addHistory(Map<String, String> fields, String phrase) {
        String line = nowTime() + ", " + employeePrefix(employeeField.getText())
                + fields.get("machine") + ", " + fields.get("cost")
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
        refreshHistoryViews();
    }

    /** Кнопка «Очистить»: убрать строки истории с экрана и из файла истории; журнал не трогаем. */
    void clearHistory() {
        historyArea.setText(HISTORY_EMPTY);
        try {
            Files.write(historyFile().toPath(), new byte[0]);
        } catch (IOException e) {
            // экран очищен
        }
        LOG.info(nowTime() + employeeSuffix(employeeField.getText()) + " — История очищена");
        refreshHistoryViews();
        packFrame();
    }

    /** Записать в журнал строку [ERROR] об отказе. */
    void logReject(Map<String, String> fields) {
        LOG.severe(nowTime() + ", " + employeePrefix(employeeField.getText())
                + fields.get("machine") + ", " + fields.get("cost")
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
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildSidebar(), BorderLayout.WEST);

        cards.setOpaque(false);
        cards.add(buildCalcCard(), "calc");
        cards.add(buildHistoryCard(), "history");
        cards.add(buildStatsCard(), "stats");
        root.add(cards, BorderLayout.CENTER);

        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);

        refreshHistoryViews();
        showScreen("calc");

        frame.setVisible(true);
        machineField.requestFocusInWindow();
    }

    /** Шапка окна: логотип, название, подпись. */
    private JPanel buildHeader() {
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
        return header;
    }

    /** Боковая панель со сменой экранов. */
    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(C_HEADER);
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, C_BORDER),
                BorderFactory.createEmptyBorder(16, 14, 16, 14)));
        side.setPreferredSize(new Dimension(212, 0));

        JLabel caption = new JLabel("РАЗДЕЛЫ");
        caption.setFont(FONT_LABEL);
        caption.setForeground(C_MUTED);
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(caption);
        side.add(Box.createVerticalStrut(8));

        navCalc = new SidebarButton("Калькулятор");
        navHistory = new SidebarButton("История запросов");
        navStats = new SidebarButton("Статистика");
        for (SidebarButton b : new SidebarButton[]{navCalc, navHistory, navStats}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            side.add(b);
            side.add(Box.createVerticalStrut(6));
        }
        navCalc.addActionListener(e -> showScreen("calc"));
        navHistory.addActionListener(e -> showScreen("history"));
        navStats.addActionListener(e -> showScreen("stats"));
        side.add(Box.createVerticalGlue());

        JLabel hint = new JLabel("<html>История и журнал<br>хранятся в файлах<br>рядом с программой</html>");
        hint.setFont(FONT_SMALL);
        hint.setForeground(C_MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(hint);
        return side;
    }

    /** Переключить экран и подсветить пункт панели. */
    private void showScreen(String name) {
        cardsLayout.show(cards, name);
        navCalc.setActive("calc".equals(name));
        navHistory.setActive("history".equals(name));
        navStats.setActive("stats".equals(name));
    }

    /** Экран «Калькулятор»: форма, результат и последние запросы. */
    private JPanel buildCalcCard() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.LINE_START;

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

        resultLabel.setFont(FONT_RESULT);
        resultLabel.setForeground(C_TEXT);
        gc.gridy = 2;
        gc.insets = new Insets(16, 0, 0, 0);
        content.add(resultLabel, gc);

        JLabel histTitle = new JLabel("ПОСЛЕДНИЕ ЗАПРОСЫ");
        histTitle.setFont(FONT_LABEL);
        histTitle.setForeground(C_MUTED);
        gc.gridy = 3;
        gc.insets = new Insets(18, 0, 0, 0);
        content.add(histTitle, gc);

        gc.gridy = 4;
        gc.insets = new Insets(6, 0, 0, 0);
        content.add(buildHistoryPanel(), gc);

        button.addActionListener(e -> calculate());
        clearButton.addActionListener(e -> clearHistory());
        machineField.addActionListener(e -> calculate());
        costField.addActionListener(e -> calculate());
        monthsField.addActionListener(e -> calculate());
        employeeField.addActionListener(e -> calculate());
        return content;
    }

    /** Рамка с историей и тонкой полосой прокрутки (для экрана калькулятора). */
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
        historyPanel.setPreferredSize(new Dimension(440, 150));
        return historyPanel;
    }

    /** Экран «История запросов»: таблица сохранённых запросов. */
    private JPanel buildHistoryCard() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("История запросов");
        title.setFont(FONT_TITLE);
        title.setForeground(C_TEXT);
        JLabel sub = new JLabel("Принятые запросы из файла история_Скарбов.txt");
        sub.setFont(FONT_SMALL);
        sub.setForeground(C_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(2));
        head.add(sub);
        p.add(head, BorderLayout.NORTH);

        historyTable.setRowHeight(34);
        historyTable.setShowGrid(false);
        historyTable.setIntercellSpacing(new Dimension(0, 0));
        historyTable.setShowHorizontalLines(true);
        historyTable.setGridColor(C_BORDER);
        historyTable.setFont(FONT_BASE);
        historyTable.setForeground(C_TEXT);
        historyTable.setBackground(C_SURFACE);
        historyTable.setSelectionBackground(C_ACCENT_SOFT);
        historyTable.setSelectionForeground(C_TEXT);
        historyTable.setFillsViewportHeight(true);
        historyTable.getTableHeader().setFont(FONT_LABEL);
        historyTable.getTableHeader().setForeground(C_MUTED);
        historyTable.getTableHeader().setBackground(C_SURFACE);
        historyTable.getTableHeader().setReorderingAllowed(false);
        historyTable.setDefaultRenderer(Object.class, new HistoryCellRenderer());
        int[] columnWidths = {72, 130, 150, 110, 82, 180};
        for (int col = 0; col < columnWidths.length; col++) {
            historyTable.getColumnModel().getColumn(col).setPreferredWidth(columnWidths[col]);
        }

        JScrollPane scroll = new JScrollPane(historyTable);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(C_SURFACE);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        scroll.getVerticalScrollBar().setUI(new FlatScrollBarUI());

        RoundedPanel card = new RoundedPanel(14, true, C_SURFACE);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        card.add(scroll, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(560, 320));
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    /** Экран «Статистика»: карточки показателей и диаграмма. */
    private JPanel buildStatsCard() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Статистика");
        title.setFont(FONT_TITLE);
        title.setForeground(C_TEXT);
        JLabel sub = new JLabel("Сводка по истории запросов");
        sub.setFont(FONT_SMALL);
        sub.setForeground(C_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(2));
        head.add(sub);
        p.add(head, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 12, 0));
        cardsRow.setOpaque(false);
        statCount = new StatCard("ЗАПРОСОВ");
        statSum = new StatCard("СУММА ПЛАТЕЖЕЙ");
        statAvg = new StatCard("СРЕДНИЙ ПЛАТЁЖ");
        statMax = new StatCard("МАКСИМАЛЬНЫЙ ПЛАТЁЖ");
        cardsRow.add(statCount);
        cardsRow.add(statSum);
        cardsRow.add(statAvg);
        cardsRow.add(statMax);
        center.add(cardsRow, BorderLayout.NORTH);

        chartPanel = new BarChartPanel();
        chartPanel.setPreferredSize(new Dimension(560, 220));
        center.add(chartPanel, BorderLayout.CENTER);

        p.add(center, BorderLayout.CENTER);
        return p;
    }

    /** Пересчитать таблицу, статистику, диаграмму и подписи. */
    void refreshHistoryViews() {
        List<String[]> rows = historyRows();
        historyModel.setRowCount(0);
        for (String[] r : rows) {
            historyModel.addRow(r);
        }
        double sum = 0;
        double max = 0;
        for (String[] r : rows) {
            double v = parsePayment(r[5]);
            sum += v;
            max = Math.max(max, v);
        }
        if (statCount != null) {
            statCount.setValue(String.valueOf(rows.size()));
            statSum.setValue(money(sum));
            statAvg.setValue(rows.isEmpty() ? "0" : money(sum / rows.size()));
            statMax.setValue(money(max));
        }
        if (chartPanel != null) {
            chartPanel.setData(rows);
        }
        if (navHistory != null) {
            navHistory.setText(rows.isEmpty() ? "История запросов" : "История запросов · " + rows.size());
        }
    }

    /** Строки истории из файла, разобранные на поля. */
    List<String[]> historyRows() {
        List<String[]> rows = new ArrayList<>();
        File file = historyFile();
        if (!file.isFile()) {
            return rows;
        }
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    rows.add(splitHistoryLine(line));
                }
            }
        } catch (IOException e) {
            // пусто
        }
        return rows;
    }

    /** «время, сотрудник, станок, стоимость, месяцы — фраза» -> 6 полей.
     *  Если сотрудник не указан, строка короче: «время, станок, стоимость, месяцы — фраза». */
    static String[] splitHistoryLine(String line) {
        int dash = line.lastIndexOf(" — ");
        String left = dash >= 0 ? line.substring(0, dash) : line;
        String right = dash >= 0 ? line.substring(dash + 3) : "";
        String[] parts = left.split(", ", -1);
        if (parts.length >= 5) {
            StringBuilder machine = new StringBuilder();
            for (int i = 2; i < parts.length - 2; i++) {
                if (machine.length() > 0) {
                    machine.append(", ");
                }
                machine.append(parts[i]);
            }
            return new String[]{parts[0], parts[1], machine.toString(),
                    parts[parts.length - 2], parts[parts.length - 1], right};
        }
        if (parts.length == 4) {
            // сотрудник не указан — второго поля нет
            return new String[]{parts[0], "", parts[1], parts[2], parts[3], right};
        }
        return new String[]{"", "", left, "", "", right};
    }

    /** Сумма платежа из фразы «Платёж месяца: 340000». */
    static double parsePayment(String phrase) {
        int colon = phrase.lastIndexOf(": ");
        if (colon < 0) {
            return 0;
        }
        try {
            return toNumber(phrase.substring(colon + 2));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Пункт боковой панели. */
    static class SidebarButton extends JButton {
        private boolean active;

        SidebarButton(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setForeground(C_TEXT);
        }

        void setActive(boolean value) {
            active = value;
            setForeground(active ? C_ACCENT : C_TEXT);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(Math.max(180, size.width), Math.max(36, size.height));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = active ? C_ACCENT_SOFT : (getModel().isRollover() ? new Color(0xE3DCD0) : C_HEADER);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Карточка показателя: подпись и крупное значение. */
    static class StatCard extends RoundedPanel {
        private final JLabel valueLabel = new JLabel("0");

        StatCard(String title) {
            super(14, true, C_SURFACE);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(FONT_LABEL);
            titleLabel.setForeground(C_MUTED);
            valueLabel.setFont(new Font("Georgia", Font.BOLD, 24));
            valueLabel.setForeground(C_TEXT);
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(titleLabel);
            add(Box.createVerticalStrut(4));
            add(valueLabel);
        }

        void setValue(String text) {
            valueLabel.setText(text);
        }
    }

    /** Столбчатая диаграмма платежей по последним запросам. */
    static class BarChartPanel extends JComponent {
        private List<String[]> rows = new ArrayList<>();

        void setData(List<String[]> rows) {
            this.rows = rows;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setColor(C_SURFACE);
            g.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
            g.setColor(C_BORDER);
            g.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
            g.setFont(FONT_SMALL);
            g.setColor(C_MUTED);
            g.drawString("ПЛАТЕЖИ ПО ПОСЛЕДНИМ ЗАПРОСАМ", 16, 22);

            int n = Math.min(rows.size(), 12);
            if (n == 0) {
                g.drawString("Запросов пока нет", 16, h / 2);
                g.dispose();
                return;
            }
            double max = 0;
            double[] values = new double[n];
            for (int i = 0; i < n; i++) {
                values[i] = parsePayment(rows.get(rows.size() - n + i)[5]);
                max = Math.max(max, values[i]);
            }
            if (max <= 0) {
                max = 1;
            }
            int left = 18;
            int right = 18;
            int top = 34;
            int bottom = 16;
            int chartW = w - left - right;
            int chartH = h - top - bottom;
            int gap = 6;
            int bw = Math.max(8, (chartW - gap * (n - 1)) / n);
            for (int i = 0; i < n; i++) {
                int x = left + i * (bw + gap);
                int bh = (int) Math.round(chartH * values[i] / max);
                g.setColor(C_ACCENT);
                g.fillRoundRect(x, h - bottom - bh, bw, bh, 6, 6);
            }
            g.dispose();
        }
    }

    /** Строки таблицы истории: чередование фона и отступы. */
    static class HistoryCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (isSelected) {
                c.setBackground(C_ACCENT_SOFT);
                c.setForeground(C_TEXT);
            } else {
                c.setBackground(row % 2 == 0 ? C_SURFACE : C_SURFACE_ALT);
                c.setForeground(C_TEXT);
            }
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return c;
        }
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
