package com.skarbov.lizing;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Лизинг станков «График» — платёж месяца.
 * Android-версия программы: калькулятор, история запросов и статистика.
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
    private static final int C_ACCENT_SOFT = 0xFFF7E8E1;
    private static final int C_BORDER = 0xFFE4DED3;

    private EditText machineField;
    private EditText costField;
    private EditText monthsField;
    private EditText employeeField;
    private TextView resultLabel;
    private TextView historyView;
    private TextView tabCalc;
    private TextView tabHistory;
    private TextView tabStats;
    private LinearLayout calcPanel;
    private LinearLayout historyPanel;
    private LinearLayout statsPanel;
    private TextView statCountValue;
    private TextView statSumValue;
    private TextView statAvgValue;
    private TextView statMaxValue;
    private BarChartView chartView;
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
        refreshStats();
        showTab(0);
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

    private TextView heading(String s) {
        TextView t = text(s, 26f, C_TEXT);
        t.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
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

        root.addView(buildHeader(), matchWidth());
        root.addView(buildTabs(), matchWidth());

        calcPanel = buildCalcPanel();
        historyPanel = buildHistoryPanel();
        statsPanel = buildStatsPanel();
        root.addView(calcPanel, matchWidth());
        root.addView(historyPanel, matchWidth());
        root.addView(statsPanel, matchWidth());
        return scroll;
    }

    private View buildHeader() {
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
        return header;
    }

    private View buildTabs() {
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, dp(14), 0, dp(4));

        tabCalc = tabButton("Калькулятор", 0);
        tabHistory = tabButton("История", 1);
        tabStats = tabButton("Статистика", 2);
        tabs.addView(tabCalc);
        tabs.addView(tabHistory);
        tabs.addView(tabStats);
        return tabs;
    }

    private TextView tabButton(String text, int index) {
        TextView t = text(text, 13f, C_TEXT);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        t.setOnClickListener(v -> showTab(index));
        return t;
    }

    private void showTab(int index) {
        hideKeyboard();
        calcPanel.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        historyPanel.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        statsPanel.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        styleTab(tabCalc, index == 0);
        styleTab(tabHistory, index == 1);
        styleTab(tabStats, index == 2);
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void styleTab(TextView tab, boolean active) {
        tab.setTextColor(active ? C_ACCENT : C_MUTED);
        tab.setBackground(active ? round(C_ACCENT_SOFT, 16, 0) : null);
    }

    private LinearLayout buildCalcPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, dp(10), 0, 0);

        TextView pageTitle = heading(TITLE);
        pageTitle.setPadding(0, dp(6), 0, 0);
        panel.addView(pageTitle, matchWidth());
        panel.addView(text("Стоимость / месяцы + 10 % стоимости", 11f, C_MUTED), matchWidth());

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(C_SURFACE, 14, C_BORDER));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setTag("card");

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
        panel.addView(card, matchWidth());

        resultLabel = heading("");
        resultLabel.setTextSize(24f);
        resultLabel.setPadding(0, dp(14), 0, 0);
        panel.addView(resultLabel, matchWidth());

        TextView hint = text("История запросов и статистика — во вкладках сверху.", 11f, C_MUTED);
        hint.setPadding(0, dp(10), 0, 0);
        panel.addView(hint, matchWidth());
        return panel;
    }

    private LinearLayout buildHistoryPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, dp(10), 0, 0);

        TextView pageTitle = heading("История запросов");
        pageTitle.setPadding(0, dp(6), 0, 0);
        panel.addView(pageTitle, matchWidth());
        panel.addView(text("Принятые запросы из файла история_Скарбов.txt", 11f, C_MUTED), matchWidth());

        historyView = text("", 12f, C_TEXT);
        historyView.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        historyView.setBackground(round(C_SURFACE, 14, C_BORDER));
        historyView.setPadding(dp(12), dp(10), dp(12), dp(10));
        historyView.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams hlp = matchWidth();
        hlp.setMargins(0, dp(12), 0, 0);
        panel.addView(historyView, hlp);
        return panel;
    }

    private LinearLayout buildStatsPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, dp(10), 0, 0);

        TextView pageTitle = heading("Статистика");
        pageTitle.setPadding(0, dp(6), 0, 0);
        panel.addView(pageTitle, matchWidth());
        panel.addView(text("Сводка по истории запросов", 11f, C_MUTED), matchWidth());

        statCountValue = new TextView(this);
        statSumValue = new TextView(this);
        statAvgValue = new TextView(this);
        statMaxValue = new TextView(this);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(10), 0, 0);
        LinearLayout.LayoutParams w1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w1.setMargins(0, 0, dp(6), 0);
        row1.addView(statCard("ЗАПРОСОВ", statCountValue), w1);
        LinearLayout.LayoutParams w2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w2.setMargins(dp(6), 0, 0, 0);
        row1.addView(statCard("СУММА ПЛАТЕЖЕЙ", statSumValue), w2);
        panel.addView(row1, matchWidth());

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(8), 0, 0);
        LinearLayout.LayoutParams w3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w3.setMargins(0, 0, dp(6), 0);
        row2.addView(statCard("СРЕДНИЙ ПЛАТЁЖ", statAvgValue), w3);
        LinearLayout.LayoutParams w4 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w4.setMargins(dp(6), 0, 0, 0);
        row2.addView(statCard("МАКСИМАЛЬНЫЙ ПЛАТЁЖ", statMaxValue), w4);
        panel.addView(row2, matchWidth());

        chartView = new BarChartView(this);
        chartView.setBackground(round(C_SURFACE, 14, C_BORDER));
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190));
        chlp.setMargins(0, dp(10), 0, 0);
        panel.addView(chartView, chlp);
        return panel;
    }

    private LinearLayout statCard(String caption, TextView value) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(C_SURFACE, 12, C_BORDER));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        TextView cap = label(caption);
        value.setText("0");
        value.setTextSize(20f);
        value.setTextColor(C_TEXT);
        value.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        card.addView(cap);
        card.addView(value);
        return card;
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
            hideKeyboard();
            return;
        }

        double payment = cost / months + cost * RATE;
        String phrase = TITLE + ": " + money(payment);
        resultLabel.setText(phrase);

        String line = nowTime() + ", " + employee() + ", " + machine + ", " + costRaw + ", "
                + monthsRaw + " — " + phrase;
        appendHistory(line);
        logLine("[INFO] " + line);
        hideKeyboard();
    }

    /** Спрятать экранную клавиатуру. */
    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
            focus.clearFocus();
        }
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
        refreshStats();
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
        refreshStats();
    }

    private void refreshStats() {
        if (statCountValue == null || historyView == null) {
            return;
        }
        List<Double> payments = new ArrayList<>();
        String text = historyView.getText().toString();
        if (!text.equals(HISTORY_EMPTY)) {
            for (String line : text.split("\n")) {
                Double value = parsePayment(line);
                if (value != null) {
                    payments.add(value);
                }
            }
        }
        double sum = 0;
        double max = 0;
        for (double v : payments) {
            sum += v;
            max = Math.max(max, v);
        }
        statCountValue.setText(String.valueOf(payments.size()));
        statSumValue.setText(money(sum));
        statAvgValue.setText(payments.isEmpty() ? "0" : money(sum / payments.size()));
        statMaxValue.setText(money(max));
        chartView.setValues(payments);
    }

    /** Сумма платежа из строки истории «... — Платёж месяца: 340000». */
    private static Double parsePayment(String line) {
        int dash = line.lastIndexOf(" — ");
        if (dash < 0) {
            return null;
        }
        String phrase = line.substring(dash + 3);
        int colon = phrase.lastIndexOf(": ");
        if (colon < 0) {
            return null;
        }
        try {
            return toNumber(phrase.substring(colon + 2));
        } catch (NumberFormatException e) {
            return null;
        }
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

    /** Столбчатая диаграмма платежей. */
    private class BarChartView extends View {
        private final List<Double> values = new ArrayList<>();
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint captionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BarChartView(Context context) {
            super(context);
            barPaint.setColor(C_ACCENT);
            captionPaint.setColor(C_MUTED);
            captionPaint.setTextSize(dp(11));
            captionPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        }

        void setValues(List<Double> newValues) {
            values.clear();
            values.addAll(newValues);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            canvas.drawText("ПЛАТЕЖИ ПО ПОСЛЕДНИМ ЗАПРОСАМ", dp(14), dp(22), captionPaint);

            int n = Math.min(values.size(), 12);
            if (n == 0) {
                canvas.drawText("Запросов пока нет", dp(14), h / 2, captionPaint);
                return;
            }
            double max = 0;
            for (int i = 0; i < n; i++) {
                max = Math.max(max, values.get(values.size() - n + i));
            }
            if (max <= 0) {
                max = 1;
            }
            int left = dp(14);
            int right = dp(14);
            int top = dp(34);
            int bottom = dp(14);
            int chartW = w - left - right;
            int chartH = h - top - bottom;
            int gap = dp(5);
            float barW = Math.max(dp(8), (chartW - gap * (n - 1)) / (float) n);
            for (int i = 0; i < n; i++) {
                double v = values.get(values.size() - n + i);
                float bh = (float) (chartH * v / max);
                float x = left + i * (barW + gap);
                float y = h - bottom - bh;
                canvas.drawRoundRect(x, y, x + barW, h - bottom, dp(4), dp(4), barPaint);
            }
        }
    }
}
