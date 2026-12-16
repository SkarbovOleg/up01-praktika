import javax.swing.*;
import java.awt.*;
import java.util.Locale;

/**
 * Лизинг станков «График» — платёж месяца, форма ввода.
 *
 * Заготовка 20, пара 3. Студент: Скарбов Олег.
 *
 * Запуск:
 *   javac -encoding UTF-8 Форма_03_Скарбов.java
 *   java Форма_03_Скарбов
 *
 * Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
 * Форма: три поля «Станок», «Стоимость», «Месяцы» и кнопка «Рассчитать».
 */
public class Форма_03_Скарбов {

    static final String TITLE = "Платёж месяца";   // подпись результата
    static final String REJECT = "Ввод не принят"; // ответ на испорченный ввод
    static final double RATE = 0.1;                // 10 % от стоимости — одна десятая

    private final JTextField machineField = new JTextField(26);
    private final JTextField costField = new JTextField(26);
    private final JTextField monthsField = new JTextField(26);
    private final JLabel resultLabel = new JLabel("");

    public Форма_03_Скарбов() {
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

    /** Ввод годен? Числа на месте, значения есть в ставках. */
    static boolean inputValid(String machine, String costRaw, String monthsRaw) {
        if (machine.isEmpty()) {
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

    /** Платёж месяца = стоимость / число месяцев + одна десятая стоимости. */
    static double monthlyPayment(double cost, int months) {
        return cost / months + cost * RATE;
    }

    /** Кнопка «Рассчитать»: проверить поля и показать результат. */
    private void calculate() {
        String machine = machineField.getText().trim();
        String costRaw = costField.getText();
        String monthsRaw = monthsField.getText();

        if (!inputValid(machine, costRaw, monthsRaw)) {
            resultLabel.setText(REJECT);
            return;
        }
        double payment = monthlyPayment(toNumber(costRaw), toMonths(monthsRaw));
        resultLabel.setText(TITLE + ": " + money(payment));
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new Форма_03_Скарбов());
    }
}
