# -*- coding: utf-8 -*-
"""
Лизинг станков «График» — платёж месяца, форма ввода.

Заготовка 20, пары 4–5, версия 2. Студент: Скарбов Олег.

Запуск:  python Форма_04_Скарбов.py

Кнопка «Рассчитать» формул не содержит: она только вызывает функции по стрелкам
диаграммы компонентов (УП.01-20 13):

    start → readFields → inputAccepted ──«нет»──→ showReject → stopReject
                                     └──«да»───→ monthPart → lineTotal → showResult → stop

Правило: платёж месяца = стоимость / число месяцев + одна десятая стоимости.
"""

import math
import tkinter as tk
from tkinter import ttk

TITLE = "Платёж месяца"     # подпись результата
REJECT = "Ввод не принят"   # ответ на испорченный ввод
RATE = 0.1                  # 10 % от стоимости — одна десятая


# ---------------------------------------------------------------- числа

def money(value):
    """Число так, как его показывает форма: 340000, а с копейками — 433.33."""
    if abs(value - round(value)) < 1e-9:
        return str(int(round(value)))
    return f"{value:.2f}"


def toNumber(text):
    """Число из поля формы: пробелы внутри и запятая допускаются."""
    text = text.replace("\u00a0", "").replace(" ", "").replace(",", ".")
    return float(text)


def toMonths(text):
    """Целое число месяцев из поля формы."""
    return int(text.strip())


# ---------------------------------------------------------------- функции по стрелкам

def start(form):
    """Пуск: начало работы формы — чистим прошлый результат."""
    form["result"].config(text="")
    return None


def readFields(form):
    """Ввод: прочитать поля «Станок», «Стоимость», «Месяцы»."""
    return {
        "machine": form["machine"].get().strip(),
        "cost": form["cost"].get().strip(),
        "months": form["months"].get().strip(),
    }


def inputAccepted(fields):
    """Решение: ввод годен? Числа на месте, значения есть в ставках."""
    if not fields["machine"]:
        return False
    try:
        cost = toNumber(fields["cost"])
        months = toMonths(fields["months"])
    except ValueError:
        return False
    return math.isfinite(cost) and cost > 0 and months > 0


def showReject(form):
    """Вывод: нет — показать «Ввод не принят» без числа."""
    form["result"].config(text=REJECT)
    return REJECT


def stopReject(form):
    """Останов: конец ветки отказа. Дальше по этой ветке ничего не вызывается."""
    return None


def monthPart(fields):
    """Процесс: стоимость разделить на число месяцев."""
    return toNumber(fields["cost"]) / toMonths(fields["months"])


def lineTotal(part, fields):
    """Процесс: прибавить одну десятую стоимости. Здесь стоит умножение."""
    return part + toNumber(fields["cost"]) * RATE


def showResult(form, total):
    """Вывод: показать «Платёж месяца: » и число."""
    text = f"{TITLE}: {money(total)}"
    form["result"].config(text=text)
    return text


def stop(form):
    """Останов: конец ветки «да»."""
    return None


# ---------------------------------------------------------------- форма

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

    form = {
        "machine": machine,
        "cost": cost,
        "months": months,
        "button": button,
        "result": result,
    }

    def calculate(event=None):
        """Кнопка: только вызовы функций по стрелкам, формул здесь нет."""
        start(form)
        fields = readFields(form)
        if not inputAccepted(fields):
            showReject(form)
            stopReject(form)
            return
        part = monthPart(fields)
        total = lineTotal(part, fields)
        showResult(form, total)
        stop(form)

    button.config(command=calculate)
    for entry in (machine, cost, months):
        entry.bind("<Return>", calculate)

    machine.focus_set()
    return form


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
