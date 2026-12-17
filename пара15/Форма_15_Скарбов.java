import javax.swing.*;
import java.awt.*;

/**
 * Лизинг станков «График» — файл формы.
 *
 * Заготовка 20, пара 15. Студент: Скарбов Олег.
 * Форма только читает поля, вызывает файл расчёта и показывает историю.
 * Расчёт, история и журнал — в файле Расчёт_15_Скарбов.java.
 *
 * Запуск:
 *   javac -encoding UTF-8 Расчёт_15_Скарбов.java Форма_15_Скарбов.java
 *   java Форма_15_Скарбов
 */
public class Форма_15_Скарбов {

    static final String HISTORY_EMPTY = "История пуста";

    static final Color C_BG = new Color(0xF4F1EA);
    static final Color C_TEXT = new Color(0x1F2529);
    static final Color C_MUTED = new Color(0x6D787D);
    static final Color C_ACCENT = new Color(0xB45B3B);
    static final Font FONT_BASE = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 11);
    static final Font FONT_TITLE = new Font("Georgia", Font.BOLD, 24);
    static final Font FONT_RESULT = new Font("Georgia", Font.BOLD, 20);

    private final JTextField machineField = new JTextField(24);
    private final JTextField costField = new JTextField(24);
    private final JTextField monthsField = new JTextField(24);
    private final JTextField employeeField = new JTextField(24);
    private final JLabel resultLabel = new JLabel(" ");
    private final JTextArea historyArea = new JTextArea(8, 30);

    public Форма_15_Скарбов() {
        JFrame frame = new JFrame("Лизинг станков «График»");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(C_BG);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;

        JLabel title = new JLabel("Лизинг станков «График»");
        title.setFont(FONT_TITLE);
        title.setForeground(C_TEXT);
        c.gridy = 0;
        panel.add(title, c);

        JLabel sub = new JLabel("Форма: ввод полей и история");
        sub.setFont(FONT_SMALL);
        sub.setForeground(C_MUTED);
        c.gridy = 1;
        c.insets = new Insets(2, 0, 12, 0);
        panel.add(sub, c);

        int row = 2;
        row = addField(panel, c, row, "СТАНОК", machineField);
        row = addField(panel, c, row, "СТОИМОСТЬ", costField);
        row = addField(panel, c, row, "МЕСЯЦЫ", monthsField);
        row = addField(panel, c, row, "СОТРУДНИК", employeeField);

        JButton button = new JButton("Рассчитать");
        JButton clearButton = new JButton("Очистить");
        button.setFont(FONT_BASE);
        clearButton.setFont(FONT_BASE);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(clearButton);
        buttons.add(button);
        c.gridy = row;
        c.insets = new Insets(10, 0, 0, 0);
        panel.add(buttons, c);

        resultLabel.setFont(FONT_RESULT);
        resultLabel.setForeground(C_TEXT);
        c.gridy = row + 1;
        c.insets = new Insets(14, 0, 0, 0);
        panel.add(resultLabel, c);

        JLabel histTitle = new JLabel("ИСТОРИЯ ЗАПРОСОВ");
        histTitle.setFont(FONT_LABEL);
        histTitle.setForeground(C_MUTED);
        c.gridy = row + 2;
        c.insets = new Insets(14, 0, 4, 0);
        panel.add(histTitle, c);

        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        historyArea.setFont(FONT_SMALL);
        historyArea.setForeground(C_TEXT);
        historyArea.setBackground(Color.WHITE);
        historyArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane scroll = new JScrollPane(historyArea);
        scroll.setPreferredSize(new Dimension(440, 150));
        c.gridy = row + 3;
        c.insets = new Insets(0, 0, 0, 0);
        panel.add(scroll, c);

        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);

        button.addActionListener(e -> calculate());
        clearButton.addActionListener(e -> clearHistory());
        machineField.addActionListener(e -> calculate());
        costField.addActionListener(e -> calculate());
        monthsField.addActionListener(e -> calculate());
        employeeField.addActionListener(e -> calculate());

        String name = System.getProperty("user.name");
        employeeField.setText(name == null ? "" : name.trim());
        showHistory();

        frame.setVisible(true);
        machineField.requestFocusInWindow();
    }

    private static int addField(JPanel panel, GridBagConstraints c, int row, String title, JTextField field) {
        JLabel label = new JLabel(title);
        label.setFont(FONT_LABEL);
        label.setForeground(C_MUTED);
        c.gridy = row;
        c.insets = new Insets(row == 2 ? 0 : 8, 0, 2, 0);
        panel.add(label, c);
        field.setFont(FONT_BASE);
        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 0, 0);
        panel.add(field, c);
        return row + 2;
    }

    /** Кнопка «Рассчитать»: прочитать поля, спросить файл расчёта, показать ответ. */
    private void calculate() {
        String answer = Расчёт_15_Скарбов.finish(
                machineField.getText(), employeeField.getText(),
                costField.getText(), monthsField.getText());
        resultLabel.setText(answer);
        showHistory();
    }

    /** Кнопка «Очистить»: очистить историю (журнал остаётся). */
    private void clearHistory() {
        Расчёт_15_Скарбов.clearAll(employeeField.getText());
        showHistory();
    }

    /** Показать историю из файла. */
    private void showHistory() {
        String text = Расчёт_15_Скарбов.historyText();
        historyArea.setText(text.isEmpty() ? HISTORY_EMPTY : text);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(Форма_15_Скарбов::new);
    }
}
