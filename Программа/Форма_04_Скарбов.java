import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Лизинг станков «График» — платёж месяца, форма ввода.
 *
 * Заготовка 20, пары 4–5. Студент: Скарбов Олег.
 *
 * Запуск:
 *   javac -encoding UTF-8 Форма_04_Скарбов.java
 *   java Форма_04_Скарбов
 *
 * Кнопка «Рассчитать» формул не содержит: она только вызывает функции по стрелкам
 * диаграммы компонентов (УП.01-20 13):
 *
 *     start → readFields → inputAccepted ──«нет»──→ showReject → stopReject
 *                                        └──«да»───→ monthPart → lineTotal → showResult → stop
 *
 * Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
 */
public class Форма_04_Скарбов {

    static final String TITLE = "Платёж месяца";   // подпись результата
    static final String REJECT = "Ввод не принят"; // ответ на испорченный ввод
    static final double RATE = 0.1;                // 10 % от стоимости — одна десятая

    private final JTextField machineField = new JTextField(26);
    private final JTextField costField = new JTextField(26);
    private final JTextField monthsField = new JTextField(26);
    private final JLabel resultLabel = new JLabel("");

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

    // ---------------------------------------------------------------- функции по стрелкам

    /** Пуск: начало работы формы — чистим прошлый результат. */
    void start() {
        resultLabel.setText("");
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

    /** Останов: конец ветки отказа. Дальше по этой ветке ничего не вызывается. */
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

    // ---------------------------------------------------------------- форма

    public Форма_04_Скарбов() {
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
        panel.add(new JLabel("Станок:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(machineField, c);

        // поле «Стоимость»
        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(new JLabel("Стоимость:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(costField, c);

        // поле «Месяцы»
        c.gridx = 0; c.gridy = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 0, 4, 0);
        panel.add(new JLabel("Месяцы:"), c);

        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 16, 4, 0);
        panel.add(monthsField, c);

        // кнопка «Рассчитать»
        JButton button = new JButton("Рассчитать");
        button.setPreferredSize(new Dimension(160, 30));
        c.gridx = 1; c.gridy = 3; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_END;
        c.insets = new Insets(14, 16, 0, 0);
        panel.add(button, c);

        // разделитель
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.CENTER;
        c.insets = new Insets(16, 0, 0, 0);
        panel.add(new JSeparator(), c);

        // строка результата
        resultLabel.setFont(resultLabel.getFont().deriveFont(Font.BOLD, 14f));
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(12, 0, 0, 0);
        panel.add(resultLabel, c);

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);

        button.addActionListener(e -> calculate());
        machineField.addActionListener(e -> calculate());
        costField.addActionListener(e -> calculate());
        monthsField.addActionListener(e -> calculate());

        frame.setVisible(true);
        machineField.requestFocusInWindow();
    }

    /** Кнопка: только вызовы функций по стрелкам, формул здесь нет. */
    private void calculate() {
        start();
        Map<String, String> fields = readFields();
        if (!inputAccepted(fields)) {
            showReject();
            stopReject();
            return;
        }
        double part = monthPart(fields);
        double total = lineTotal(part, fields);
        showResult(total);
        stop();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new Форма_04_Скарбов());
    }
}
