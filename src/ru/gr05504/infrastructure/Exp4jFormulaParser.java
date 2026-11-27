package ru.gr05504.infrastructure;

import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import ru.gr05504.domain.FormulaParser;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

public class Exp4jFormulaParser implements FormulaParser {

    private final String variableName;
    private final Map<String, Double> extraParameters;

    private Exp4jFormulaParser(String variableName, Map<String, Double> extraParameters) {
        this.variableName = variableName;
        this.extraParameters = Map.copyOf(extraParameters);
    }

    /** Конструктор по умолчанию — для обратной совместимости. */
    public Exp4jFormulaParser() {
        this("x", Map.of());
    }

    @Override
    public DoubleUnaryOperator parse(String formula) {
        Expression expression = buildExpression(formula);
        return x -> evaluateAt(expression, x);
    }

    private Expression buildExpression(String formula) {
        try {
            ExpressionBuilder builder = new ExpressionBuilder(formula)
                    .variable(variableName);
            if (!extraParameters.isEmpty()) {
                builder.variables(extraParameters.keySet());
            }
            Expression expression = builder.build();
            extraParameters.forEach(expression::setVariable);
            return expression;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(
                    "Не удалось разобрать формулу: " + ex.getMessage(), ex);
        }
    }

    private double evaluateAt(Expression expression, double x) {
        try {
            return expression.setVariable(variableName, x).evaluate();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(
                    "Не удалось вычислить формулу в точке "
                            + variableName + " = " + x, ex);
        }
    }

    // ============ BUILDER ============
    public static class Exp4jBuilder implements FormulaParser.Builder {

        private String variableName = "x";
        private final Map<String, Double> parameters = new HashMap<>();

        @Override
        public FormulaParser.Builder variableName(String name) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Имя переменной не может быть пустым");
            }
            this.variableName = name.trim();
            return this;
        }

        @Override
        public FormulaParser.Builder parameter(String name, double value) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Имя параметра не может быть пустым");
            }
            this.parameters.put(name.trim(), value);
            return this;
        }

        @Override
        public FormulaParser.Builder parameters(Map<String, Double> params) {
            if (params != null) {
                params.forEach(this::parameter);
            }
            return this;
        }

        @Override
        public FormulaParser build() {
            return new Exp4jFormulaParser(variableName, parameters);
        }
    }
}