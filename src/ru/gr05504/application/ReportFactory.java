package ru.gr05504.application;

import ru.gr05504.domain.DetailedReport;
import ru.gr05504.domain.Report;
import ru.gr05504.domain.ShortReport;

public class ReportFactory {
    public enum ReportType {
        SHORT("Краткий отчет"),
        DETAILED("Подробный отчет");

        private final String displayName;

        ReportType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName; // Это имя будет отображаться в JComboBox
        }
    }


    public static Report createReport(ReportType type) {
        return switch (type) {
            case SHORT -> new ShortReport();
            case DETAILED -> new DetailedReport();
            default -> throw new IllegalArgumentException("Неизвестный тип отчета");
        };
    }
}