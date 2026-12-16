package com.skarbov.lizing;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Лизинг станков «График» — платёж месяца.
 * Android-версия программы: расчёт, история запросов и журнал работы.
 */
public class MainActivity extends Activity {

    private static final String TITLE = "Платёж месяца";
    private static final String REJECT = "Ввод не принят";
    private static final String HISTORY_EMPTY = "История пуста";
    private static final String HISTORY_FILE = "история_Скарбов.txt";
    private static final String LOG_FILE = "журнал_Скарбов.txt";
    private static final double RATE = 0.1;

    private static final int C_BG = 0xFFF4F1EA;
    private static final int C_SURFACE = 0xFFFFFFFF;
    private static final int C_HEADER = 0xFFEDE7DC;
    private static final int C_TEXT = 0xFF1F2529;
    private static final int C_MUTED = 0xFF6D787D;
    private static final int C_ACCENT = 0xFFB45B3B;
    private static final int C_BORDER = 0xFFE4DED3;

    private EditText machineField;
    private EditText costField;
    private EditText monthsField;
    private EditText employeeField;
    private TextView resultLabel;
    private TextView historyView;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());

        if (employeeField.getText().toString().trim().isEmpty()) {
            String name = Build.MODEL == null ? "" : Build.MODEL.trim();
            employeeField.setText(name.isEmpty() ? "Пользователь" : name);
        }
        loadHistory();
    }

    // ------------------------------------------------------------------ интерфейс

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private GradientDrawable round(int color, int radiusDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            d.setStroke(dp(1), strokeColor);
        }
        return d;
    }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private TextView label(String s) {
        TextView t = text(s, 11f, C_MUTED);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setLetterSpacing(0.05f);
        return t;
    }

    private EditText field(int inputType) {
        EditText e = new EditText(this);
        e.setInputType(inputType);
        e.setTextSize(15f);
        e.setTextColor(C_TEXT);
        e.setBackground(round(C_SURFACE, 10, C_BORDER));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        return e;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View buildUi() {
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(C_BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(20));
        scroll.addView(root);

        // Шапка
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackground(round(C_HEADER, 14, C_BORDER));
        header.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView logo = text("⚙", 28f, C_ACCENT);
        logo.setPadding(0, 0, dp(10), 0);
        header.addView(logo);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView appTitle = text("Лизинг станков «График»", 18f, C_TEXT);
        appTitle.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        TextView appSub = text("УП.01 · платёж месяца", 11f, C_MUTED);
        titles.addView(appTitle);
        titles.addView(appSub);
        header.addView(titles);
        root.addView(header, matchWidth());

        // Заголовок страницы
        TextView pageTitle = text(TITLE, 28f, C_TEXT);
        pageTitle.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        pageTitle.setPadding(0, dp(16), 0, 0);
        root.addView(pageTitle, matchWidth());
        root.addView(text("Стоимость / месяцы + 10 % стоимости", 11f, C_MUTED), matchWidth());

        // Карточка с полями
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(C_SURFACE, 14, C_BORDER));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        card.addView(label("СТАНОК"));
        machineField = field(InputType.TYPE_CLASS_TEXT);
        card.addView(machineField, matchWidth());

        card.addView(label("СТОИМОСТЬ"));
        costField = field(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        card.addView(costField, matchWidth());

        card.addView(label("МЕСЯЦЫ"));
        monthsField = field(InputType.TYPE_CLASS_NUMBER);
        card.addView(monthsField, matchWidth());

        card.addView(label("СОТРУДНИК"));
        employeeField = field(InputType.TYPE_CLASS_TEXT);
        card.addView(employeeField, matchWidth());

        // Кнопки
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, dp(12), 0, 0);

        Button clearButton = new Button(this);
        clearButton.setText("Очистить");
        clearButton.setAllCaps(false);
        clearButton.setTextColor(C_TEXT);
        clearButton.setBackground(round(C_SURFACE, 10, C_BORDER));
        clearButton.setOnClickListener(v -> clearHistory());

        Button calcButton = new Button(this);
        calcButton.setText("Рассчитать");
        calcButton.setAllCaps(false);
        calcButton.setTextColor(0xFFFFFFFF);
        calcButton.setBackground(round(C_ACCENT, 10, 0));
        calcButton.setOnClickListener(v -> calculate());

        LinearLayout.LayoutParams blp = lp(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        blp.setMargins(dp(8), 0, 0, 0);
        buttons.addView(clearButton, blp);
        buttons.addView(calcButton, lp(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        card.addView(buttons, matchWidth());
        root.addView(card, matchWidth());

        // Результат
        resultLabel = text("", 26f, C_TEXT);
        resultLabel.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        resultLabel.setPadding(0, dp(14), 0, 0);
        root.addView(resultLabel, matchWidth());

        // История
        TextView histTitle = label("ИСТОРИЯ ЗАПРОСОВ");
        histTitle.setPadding(0, dp(16), 0, dp(6));
        root.addView(histTitle, matchWidth());

        historyView = text("", 12f, C_TEXT);
        historyView.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        historyView.setBackground(round(C_SURFACE, 14, C_BORDER));
        historyView.setPadding(dp(12), dp(10), dp(12), dp(10));
        historyView.setLineSpacing(dp(2), 1f);
        root.addView(historyView, matchWidth());

        TextView filesHint = text("Файлы история_Скарбов.txt и журнал_Скарбов.txt\nлежат в папке приложения.", 11f, C_MUTED);
        filesHint.setPadding(0, dp(12), 0, 0);
        root.addView(filesHint, matchWidth());

        return scroll;
    }

    // ------------------------------------------------------------------ логика

    private static String nowTime() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    private static String money(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }

    private static double toNumber(String text) {
        return Double.parseDouble(text.replace("\u00a0", "").replace(" ", "").replace(",", "."));
    }

    private String employee() {
        return employeeField.getText().toString().trim();
    }

    private void calculate() {
        String machine = machineField.getText().toString().trim();
        String costRaw = costField.getText().toString().trim();
        String monthsRaw = monthsField.getText().toString().trim();

        boolean ok = !machine.isEmpty();
        double cost = 0;
        int months = 0;
        if (ok) {
            try {
                cost = toNumber(costRaw);
                months = Integer.parseInt(monthsRaw);
                ok = Double.isFinite(cost) && cost > 0 && months > 0;
            } catch (NumberFormatException e) {
                ok = false;
            }
        }

        if (!ok) {
            resultLabel.setText(REJECT);
            logLine("[ERROR] " + nowTime() + ", " + employee() + ", " + machine + ", "
                    + costRaw + ", " + monthsRaw + " — " + REJECT);
            return;
        }

        double payment = cost / months + cost * RATE;
        String phrase = TITLE + ": " + money(payment);
        resultLabel.setText(phrase);

        String line = nowTime() + ", " + employee() + ", " + machine + ", " + costRaw + ", "
                + monthsRaw + " — " + phrase;
        appendHistory(line);
        logLine("[INFO] " + line);
    }

    private File historyFile() {
        return new File(getFilesDir(), HISTORY_FILE);
    }

    private File logFile() {
        return new File(getFilesDir(), LOG_FILE);
    }

    private void appendHistory(String line) {
        if (historyView.getText().toString().equals(HISTORY_EMPTY)) {
            historyView.setText("");
        }
        String current = historyView.getText().toString();
        if (!current.isEmpty() && !current.endsWith("\n")) {
            historyView.append("\n");
        }
        historyView.append(line + "\n");
        writeLine(historyFile(), line + "\n");
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void loadHistory() {
        String text = readFile(historyFile());
        if (text.trim().isEmpty()) {
            historyView.setText(HISTORY_EMPTY);
        } else {
            historyView.setText(text);
        }
    }

    private void clearHistory() {
        historyView.setText(HISTORY_EMPTY);
        try (FileOutputStream out = openFileOutput(HISTORY_FILE, MODE_PRIVATE)) {
            out.write(new byte[0]);
        } catch (IOException e) {
            // экран всё равно очищен
        }
        logLine("[INFO] " + nowTime() + ", " + employee() + " — История очищена");
    }

    private void logLine(String line) {
        writeLine(logFile(), line + "\n");
    }

    private static void writeLine(File file, String text) {
        try (FileOutputStream out = new FileOutputStream(file, true)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // файл недоступен — работаем без него
        }
    }

    private static String readFile(File file) {
        if (!file.isFile()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    sb.append(line).append('\n');
                }
            }
        } catch (IOException e) {
            return "";
        }
        return sb.toString();
    }
}
