# Если «Лизинг.exe» не сохраняет историю и журнал (ошибка «Отказано в доступе»):
# у файлов программы стоит низкая метка целостности Windows. Этот файл сбрасывает её
# на обычный уровень. Запуск: ПКМ по файлу -> «Выполнить с помощью PowerShell».
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
icacls $root /setintegritylevel Medium /T /C
Write-Host "Готово. Запустите Лизинг.exe ещё раз."
