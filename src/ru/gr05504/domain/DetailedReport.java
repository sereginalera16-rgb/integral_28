package ru.gr05504.domain;

import ru.gr05504.domain.Calculation;
import ru.gr05504.domain.Report;

public class DetailedReport implements Report {
    @Override
    public String generate(Calculation calculation) {
        long startTime = System.nanoTime();
        // Имитация сбора дополнительных данных (или просто замер времени)
        long timeElapsed = System.nanoTime() - startTime;

        return String.format(
                "--- ПОДРОБНЫЙ ОТЧЕТ ---\n" +
                        "Формула: %s\n" +
                        "Пределы интегрирования: [%.2f, %.2f]\n" +
                        "Количество интервалов: %d\n" +
                        "Метод: %s\n" +
                        "Значение интеграла: %.6f\n" +
                        "Время вычисления (нс): %d",
                calculation.getFormula(),
                calculation.getLower(),
                calculation.getUpper(),
                calculation.getIntervals(),
                calculation.getMethod(),
                calculation.getResult(),
                timeElapsed
        );
    }
}