// domain/FormulaParser.java
package ru.gr05504.domain;

import java.util.Map;
import java.util.function.DoubleUnaryOperator;

// Превращает текст формулы в функцию одной переменной x.
// При ошибке разбора бросает IllegalArgumentException
public interface FormulaParser {
    DoubleUnaryOperator parse(String formula);

    interface Builder {
        Builder variableName(String name);
        Builder parameter(String name, double value);
        Builder parameters(Map<String, Double> params);
        FormulaParser build();
    }
}