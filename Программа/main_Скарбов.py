"""
Лизинг станков «График» — расчёт платежа месяца.

Запуск: python main.py
"""

# Ставки из заготовки. Дальше их не меняете.
CATALOG = {
    "Токарный станок 16К20": 1_200_000,
    "Фрезерный станок 6Р13": 980_000,
    "Сверлильный станок 2А135": 450_000,
    "Шлифовальный станок 3Б151": 1_750_000,
    "Расточной станок 2А620": 2_100_000,
}

RATE = 0.05  # фиксированный процент от стоимости
SCREEN_TITLE = "Платёж месяца"


def parse_line(line: str):
    """Разбирает строку ввода вида: станок;стоимость;месяцы.

    Возвращает (станок, стоимость, месяцы).
    Бросает ValueError с понятным текстом, если строка плохая.
    """
    parts = [p.strip() for p in line.split(";")]
    if len(parts) != 3:
        raise ValueError("Нужно три поля через ';': станок;стоимость;месяцы")

    machine, cost_raw, months_raw = parts

    # поле станок
    if not machine:
        raise ValueError("Поле 'станок' пустое")
    if machine not in CATALOG:
        raise ValueError(f"Станок не из каталога: {machine!r}")

    # поле стоимость
    if not cost_raw:
        raise ValueError("Поле 'стоимость' пустое")
    try:
        cost = float(cost_raw.replace(" ", "").replace(",", "."))
    except ValueError:
        raise ValueError(f"Стоимость не число: {cost_raw!r}")
    if cost <= 0:
        raise ValueError("Стоимость должна быть больше нуля")

    # поле месяцы
    if not months_raw:
        raise ValueError("Поле 'месяцы' пустое")
    try:
        months = int(months_raw)
    except ValueError:
        raise ValueError(f"Месяцы не целое число: {months_raw!r}")
    if months <= 0:
        raise ValueError("Месяцы должны быть больше нуля")

    return machine, cost, months


def monthly_payment(cost: float, months: int) -> float:
    """Платёж месяца = стоимость / число месяцев + процент от стоимости."""
    return cost / months + cost * RATE


def format_money(value: float) -> str:
    """Красивый вывод суммы: 1 250 000.00"""
    return f"{value:,.2f}".replace(",", " ")


def main():
    print("=" * 50)
    print(f" Лизинг станков «График» — {SCREEN_TITLE}")
    print("=" * 50)
    print("Каталог:")
    for name, price in CATALOG.items():
        print(f" {name} — {format_money(price)} руб.")
    print()
    print("Введите строку: станок;стоимость;месяцы")
    print("Пример: Токарный станок 16К20;1200000;24")
    print()

    line = input("> ")

    try:
        machine, cost, months = parse_line(line)
    except ValueError as e:
        print(f"\nОшибка: {e}")
        return

    payment = monthly_payment(cost, months)

    print()
    print("-" * 50)
    print(f"Станок: {machine}")
    print(f"Стоимость: {format_money(cost)} руб.")
    print(f"Срок: {months} мес.")
    print(f"Ставка: {int(RATE * 100)} % от стоимости")
    print("-" * 50)
    print(f"{SCREEN_TITLE}: {format_money(payment)} руб.")
    print("-" * 50)


if __name__ == "__main__":
    main()
    input("\nНажмите Enter, чтобы закрыть окно...")