# -*- coding: utf-8 -*-
"""
Лизинг станков «График» — модуль платежа месяца.

Заготовка 20, пара 2. Студент: Скарбов Олег.

Запуск:   python Модуль_02_Скарбов.py

Строка заказа:  станок;стоимость;месяцы
Правило:        платёж месяца = стоимость / число месяцев + одна десятая стоимости
Фраза на экране: Платёж месяца: <число>
"""

import math
import sys

TITLE = "Платёж месяца"     # фраза на экране
REJECT = "Ввод не принят"   # ответ на испорченную строку
TOTAL = "Итого"             # общий итог по всем заказам
RATE = 0.1                  # 10 % от стоимости — одна десятая
FIELDS = 3                  # станок; стоимость; месяцы


def money(value):
    """Число так, как его печатает программа: 340000, а с копейками — 433.33."""
    if abs(value - round(value)) < 1e-9:
        return str(int(round(value)))
    return f"{value:.2f}"


def parse_line(line):
    """Разбирает строку заказа и проверяет поля.

    Возвращает (станок, стоимость, месяцы).
    На испорченной строке бросает ValueError — вызывающий напечатает «Ввод не принят».
    """
    parts = [part.strip() for part in line.split(";")]

    # пропущенное или лишнее поле
    if len(parts) != FIELDS:
        raise ValueError("нужно ровно три поля: станок;стоимость;месяцы")

    machine, cost_raw, months_raw = parts

    # поле «станок»
    if not machine:
        raise ValueError("пустое поле «станок»")

    # поле «стоимость»: число больше нуля
    cost_raw = cost_raw.replace("\u00a0", "").replace(" ", "").replace(",", ".")
    if not cost_raw:
        raise ValueError("пустое поле «стоимость»")
    try:
        cost = float(cost_raw)
    except ValueError:
        raise ValueError("стоимость не число")
    if not math.isfinite(cost) or cost <= 0:
        raise ValueError("стоимость должна быть больше нуля")

    # поле «месяцы»: целое число больше нуля
    if not months_raw:
        raise ValueError("пустое поле «месяцы»")
    try:
        months = int(months_raw)
    except ValueError:
        raise ValueError("месяцы не целое число")
    if months <= 0:
        raise ValueError("месяцы должны быть больше нуля")

    return machine, cost, months


def monthly_payment(cost, months):
    """Платёж месяца = стоимость / число месяцев + одна десятая стоимости."""
    return cost / months + cost * RATE


def main():
    charges = []

    while True:
        line = sys.stdin.readline()
        if line == "":
            break
        line = line.rstrip("\r\n")

        # пустая строка завершает ввод
        if not line.strip():
            break

        try:
            machine, cost, months = parse_line(line)
        except ValueError:
            print(REJECT)
            continue

        payment = monthly_payment(cost, months)
        charges.append(payment)
        print(f"{TITLE}: {money(payment)}")

    # общий итог печатается, только если заказов было несколько
    if len(charges) > 1:
        print(f"{TOTAL}: {money(sum(charges))}")

    return 0


if __name__ == "__main__":
    sys.exit(main())
