import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Лизинг станков «График» — модуль платежа месяца.
 *
 * Заготовка 20, пара 2. Студент: Скарбов Олег.
 *
 * Запуск:
 *   javac -encoding UTF-8 Модуль_02_Скарбов.java
 *   java Модуль_02_Скарбов
 *
 * Строка заказа:  станок;стоимость;месяцы
 * Правило:        платёж месяца = стоимость / число месяцев + одна десятая стоимости
 * Фраза на экране: Платёж месяца: <число>
 */
public class Модуль_02_Скарбов {

    static final String TITLE = "Платёж месяца";   // фраза на экране
    static final String REJECT = "Ввод не принят"; // ответ на испорченную строку
    static final String TOTAL = "Итого";           // общий итог по всем заказам
    static final double RATE = 0.1;                // 10 % от стоимости — одна десятая
    static final int FIELDS = 3;                   // станок; стоимость; месяцы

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

    /** Число так, как его печатает программа: 340000, а с копейками — 433.33. */
    static String money(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }

    /** Платёж месяца = стоимость / число месяцев + одна десятая стоимости. */
    static double monthlyPayment(double cost, int months) {
        return cost / months + cost * RATE;
    }

    /**
     * Разбирает строку заказа и проверяет поля.
     * На испорченной строке бросает IllegalArgumentException — вызывающий
     * напечатает «Ввод не принят».
     */
    static Order parseLine(String line) {
        String[] parts = line.split(";", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }

        // пропущенное или лишнее поле
        if (parts.length != FIELDS) {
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

    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        List<Double> charges = new ArrayList<>();

        while (true) {
            String line = reader.readLine();
            if (line == null) {
                break;
            }

            // пустая строка завершает ввод
            if (line.trim().isEmpty()) {
                break;
            }

            Order order;
            try {
                order = parseLine(line);
            } catch (IllegalArgumentException e) {
                System.out.println(REJECT);
                continue;
            }

            double payment = monthlyPayment(order.cost, order.months);
            charges.add(payment);
            System.out.println(TITLE + ": " + money(payment));
        }

        // общий итог печатается, только если заказов было несколько
        if (charges.size() > 1) {
            double sum = 0;
            for (double charge : charges) {
                sum += charge;
            }
            System.out.println(TOTAL + ": " + money(sum));
        }
    }
}
