package ru.gr05504.domain;

public class ShortReport implements Report {
    @Override
    public String generate(Calculation calculation) {
        return String.format(
                "--- КРАТКИЙ ОТЧЕТ ---\n" +
                        "Формула: %s\n" +
                        "Пределы интегрирования: [%.2f, %.2f]\n" +
                        "Количество интервалов: %d\n" +
                        "Значение интеграла: %.6f",
                calculation.getFormula(),
                calculation.getLower(),
                calculation.getUpper(),
                calculation.getIntervals(),
                calculation.getResult()
        );
    }
}