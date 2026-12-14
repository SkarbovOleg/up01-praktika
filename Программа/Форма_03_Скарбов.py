# -*- coding: utf-8 -*-
"""
Лизинг станков «График» — платёж месяца, форма ввода.

Заготовка 20, пара 3, версия 2. Студент: Скарбов Олег.

Запуск:  python Форма_03_Скарбов.py

Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
Форма: три поля «Станок», «Стоимость», «Месяцы» и кнопка «Рассчитать».
"""

import math
import tkinter as tk
from tkinter import ttk

TITLE = "Платёж месяца"     # подпись результата
REJECT = "Ввод не принят"   # ответ на испорченный ввод
RATE = 0.1                  # 10 % от стоимости — одна десятая


def money(value):
    """Число так, как его показывает форма: 340000, а с копейками — 433.33."""
    if abs(value - round(value)) < 1e-9:
        return str(int(round(value)))
    return f"{value:.2f}"


def monthly_payment(cost, months):
    """Платёж месяца = стоимость / число месяцев + одна десятая стоимости."""
    return cost / months + cost * RATE


def parse_fields(machine, cost_raw, months_raw):
    """Проверяет поля формы.

    Возвращает (станок, стоимость, месяцы).
    На испорченном вводе бросает ValueError — форма покажет «Ввод не принят».
    """
    machine = machine.strip()

    # поле «Станок»
    if not machine:
        raise ValueError("пустое поле «Станок»")

    # поле «Стоимость»: число больше нуля
    cost_raw = cost_raw.replace("\u00a0", "").replace(" ", "").replace(",", ".")
    if not cost_raw:
        raise ValueError("пустое поле «Стоимость»")
    try:
        cost = float(cost_raw)
    except ValueError:
        raise ValueError("стоимость не число")
    if not math.isfinite(cost) or cost <= 0:
        raise ValueError("стоимость должна быть больше нуля")

    # поле «Месяцы»: целое число больше нуля
    months_raw = months_raw.strip()
    if not months_raw:
        raise ValueError("пустое поле «Месяцы»")
    try:
        months = int(months_raw)
    except ValueError:
        raise ValueError("месяцы не целое число")
    if months <= 0:
        raise ValueError("месяцы должны быть больше нуля")

    return machine, cost, months


def build_form(root):
    """Собирает форму и возвращает её поля."""
    style = ttk.Style(root)
    style.configure(".", font=("Segoe UI", 10))

    frame = ttk.Frame(root, padding=(20, 18, 20, 18))
    frame.grid(row=0, column=0, sticky="nsew")
    frame.columnconfigure(1, weight=1)

    ttk.Label(frame, text="Станок:").grid(row=0, column=0, sticky="w", pady=4)
    machine = ttk.Entry(frame, width=28)
    machine.grid(row=0, column=1, sticky="ew", padx=(16, 0), pady=4)

    ttk.Label(frame, text="Стоимость:").grid(row=1, column=0, sticky="w", pady=4)
    cost = ttk.Entry(frame, width=28)
    cost.grid(row=1, column=1, sticky="ew", padx=(16, 0), pady=4)

    ttk.Label(frame, text="Месяцы:").grid(row=2, column=0, sticky="w", pady=4)
    months = ttk.Entry(frame, width=28)
    months.grid(row=2, column=1, sticky="ew", padx=(16, 0), pady=4)

    button = ttk.Button(frame, text="Рассчитать", width=16)
    button.grid(row=3, column=1, sticky="e", padx=(16, 0), pady=(14, 0))

    ttk.Separator(frame, orient="horizontal").grid(
        row=4, column=0, columnspan=2, sticky="ew", pady=(16, 0)
    )

    result = ttk.Label(frame, text="", font=("Segoe UI", 12, "bold"))
    result.grid(row=5, column=0, columnspan=2, sticky="w", pady=(12, 0))

    def calculate(event=None):
        """Считает платёж месяца по полям формы."""
        try:
            _machine, price, term = parse_fields(machine.get(), cost.get(), months.get())
        except ValueError:
            result.config(text=REJECT)
            return
        result.config(text=f"{TITLE}: {money(monthly_payment(price, term))}")

    button.config(command=calculate)
    for entry in (machine, cost, months):
        entry.bind("<Return>", calculate)

    machine.focus_set()
    return {
        "machine": machine,
        "cost": cost,
        "months": months,
        "button": button,
        "result": result,
    }


def center(root):
    """Ставит окно посередине экрана."""
    root.update_idletasks()
    width = root.winfo_reqwidth()
    height = root.winfo_reqheight()
    x = max((root.winfo_screenwidth() - width) // 2, 0)
    y = max((root.winfo_screenheight() - height) // 3, 0)
    root.geometry(f"+{x}+{y}")


def main():
    root = tk.Tk()
    root.title(TITLE)
    root.resizable(False, False)
    build_form(root)
    center(root)
    root.mainloop()


if __name__ == "__main__":
    main()
