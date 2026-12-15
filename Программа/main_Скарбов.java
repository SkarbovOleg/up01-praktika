import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Лизинг станков «График» — расчёт платежа месяца.
 *
 * Запуск:
 *   javac -encoding UTF-8 main_Скарбов.java
 *   java main_Скарбов
 */
public class main_Скарбов {

    // Ставки из заготовки. Дальше их не меняете.
    static final Map<String, Integer> CATALOG = new LinkedHashMap<>();
    static {
        CATALOG.put("Токарный станок 16К20", 1_200_000);
        CATALOG.put("Фрезерный станок 6Р13", 980_000);
        CATALOG.put("Сверлильный станок 2А135", 450_000);
        CATALOG.put("Шлифовальный станок 3Б151", 1_750_000);
        CATALOG.put("Расточной станок 2А620", 2_100_000);
    }

    static final double RATE = 0.05; // фиксированный процент от стоимости
    static final String SCREEN_TITLE = "Платёж месяца";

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
     * Разбирает строку ввода вида: станок;стоимость;месяцы.
     * Бросает IllegalArgumentException с понятным текстом, если строка плохая.
     */
    static Order parseLine(String line) {
        String[] parts = line.split(";", -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        if (parts.length != 3) {
            throw new IllegalArgumentException("Нужно три поля через ';': станок;стоимость;месяцы");
        }

        String machine = parts[0];
        String costRaw = parts[1];
        String monthsRaw = parts[2];

        // поле станок
        if (machine.isEmpty()) {
            throw new IllegalArgumentException("Поле 'станок' пустое");
        }
        if (!CATALOG.containsKey(machine)) {
            throw new IllegalArgumentException("Станок не из каталога: '" + machine + "'");
        }

        // поле стоимость
        if (costRaw.isEmpty()) {
            throw new IllegalArgumentException("Поле 'стоимость' пустое");
        }
        double cost;
        try {
            cost = Double.parseDouble(costRaw.replace(" ", "").replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Стоимость не число: '" + costRaw + "'");
        }
        if (cost <= 0) {
            throw new IllegalArgumentException("Стоимость должна быть больше нуля");
        }

        // поле месяцы
        if (monthsRaw.isEmpty()) {
            throw new IllegalArgumentException("Поле 'месяцы' пустое");
        }
        int months;
        try {
            months = Integer.parseInt(monthsRaw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Месяцы не целое число: '" + monthsRaw + "'");
        }
        if (months <= 0) {
            throw new IllegalArgumentException("Месяцы должны быть больше нуля");
        }

        return new Order(machine, cost, months);
    }

    /** Платёж месяца = стоимость / число месяцев + процент от стоимости. */
    static double monthlyPayment(double cost, int months) {
        return cost / months + cost * RATE;
    }

    /** Красивый вывод суммы: 1 250 000.00 */
    static String formatMoney(double value) {
        return String.format(Locale.US, "%,.2f", value).replace(",", " ");
    }

    /** Строка из count одинаковых символов. */
    static String repeatChar(char ch, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(ch);
        }
        return sb.toString();
    }

    public static void main(String[] args) throws IOException {
        System.out.println(repeatChar('=', 50));
        System.out.println(" Лизинг станков «График» — " + SCREEN_TITLE);
        System.out.println(repeatChar('=', 50));
        System.out.println("Каталог:");
        for (Map.Entry<String, Integer> e : CATALOG.entrySet()) {
            System.out.println(" " + e.getKey() + " — " + formatMoney(e.getValue()) + " руб.");
        }
        System.out.println();
        System.out.println("Введите строку: станок;стоимость;месяцы");
        System.out.println("Пример: Токарный станок 16К20;1200000;24");
        System.out.println();

        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        System.out.print("> ");
        String line = reader.readLine();
        if (line == null) {
            line = "";
        }

        Order order;
        try {
            order = parseLine(line);
        } catch (IllegalArgumentException e) {
            System.out.println();
            System.out.println("Ошибка: " + e.getMessage());
            return;
        }

        double payment = monthlyPayment(order.cost, order.months);

        System.out.println();
        System.out.println(repeatChar('-', 50));
        System.out.println("Станок: " + order.machine);
        System.out.println("Стоимость: " + formatMoney(order.cost) + " руб.");
        System.out.println("Срок: " + order.months + " мес.");
        System.out.println("Ставка: " + (int) (RATE * 100) + " % от стоимости");
        System.out.println(repeatChar('-', 50));
        System.out.println(SCREEN_TITLE + ": " + formatMoney(payment) + " руб.");
        System.out.println(repeatChar('-', 50));

        System.out.print("\nНажмите Enter, чтобы закрыть окно...");
        reader.readLine();
    }
}

