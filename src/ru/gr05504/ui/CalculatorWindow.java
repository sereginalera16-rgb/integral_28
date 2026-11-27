// ui/CalculatorWindow.java
package ru.gr05504.ui;

import ru.gr05504.application.CalculationService;
import ru.gr05504.application.ReportFactory;
import ru.gr05504.domain.Calculation;
import ru.gr05504.domain.FormulaParser;
import ru.gr05504.domain.IntegrationMethod;
import ru.gr05504.infrastructure.Exp4jFormulaParser;
import ru.gr05504.domain.Report;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CalculatorWindow extends JFrame implements CalculatorView {

    // ---- поля формы ----
    private final JTextField formulaField = new JTextField(20);
    private final JTextField lowerField = new JTextField(10);
    private final JTextField upperField = new JTextField(10);
    private final JTextField intervalsField = new JTextField("100", 10);
    private final JComboBox<IntegrationMethod> methodBox = new JComboBox<>(IntegrationMethod.values());

    // ---- Builder: имя переменной и параметры ----
    private final JTextField variableNameField = new JTextField("x", 10);
    private final JTextField parametersField = new JTextField(20);

    // ---- кнопки ----
    private final JButton calculateButton = new JButton("Вычислить");
    private final JButton deleteButton = new JButton("Удалить");

    // ---- список расчётов ----
    private final DefaultListModel<Calculation> listModel = new DefaultListModel<>();
    private final JList<Calculation> calculationList = new JList<>(listModel);

    // ---- сервисный слой ----
    private final CalculationService service;

    // ---- Фабрика отчетов ----
    private final JComboBox<ReportFactory.ReportType> reportTypeComboBox =
            new JComboBox<>(ReportFactory.ReportType.values());
    private final JButton generateReportButton = new JButton("Сформировать отчет");
    private final JTextArea reportTextArea = new JTextArea(8, 40);
    private Calculation lastCalculation; // последний успешный расчет

    private final CalculationFormPresenter formPresenter;
    private final CalculationListPresenter listPresenter;

    public CalculatorWindow(CalculationService service) {
        this.service = service;
        this.formPresenter = new CalculationFormPresenter(this, service);
        this.listPresenter = new CalculationListPresenter(this, service);

        setTitle("Определённый интеграл");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildLayout();
        setSize(780, 620); // Увеличенная высота под панель отчета
        setLocationRelativeTo(null);
        listPresenter.start();
    }

    private void buildLayout() {
        // ===== Форма ввода (7 строк × 2 столбца) =====
        JPanel form = new JPanel(new GridLayout(7, 2, 5, 5));
        form.add(new JLabel("Формула f(x):"));
        form.add(formulaField);
        form.add(new JLabel("Нижний предел a:"));
        form.add(lowerField);
        form.add(new JLabel("Верхний предел b:"));
        form.add(upperField);
        form.add(new JLabel("Число отрезков n:"));
        form.add(intervalsField);
        form.add(new JLabel("Метод:"));
        form.add(methodBox);
        // Поля для Builder'а
        form.add(new JLabel("Имя переменной:"));
        form.add(variableNameField);
        form.add(new JLabel("Параметры (a=2, b=3):"));
        form.add(parametersField);

        JPanel buttons = new JPanel(new FlowLayout());
        buttons.add(calculateButton);
        buttons.add(deleteButton);

        JPanel top = new JPanel(new BorderLayout(5, 5));
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        // ===== Центр: список =====
        JScrollPane listScroll = new JScrollPane(calculationList);

        // ===== Низ: панель отчёта =====
        reportTextArea.setEditable(false);
        reportTextArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        reportTextArea.setLineWrap(true);
        reportTextArea.setWrapStyleWord(true);
        JScrollPane reportScroll = new JScrollPane(reportTextArea);
        reportScroll.setBorder(BorderFactory.createTitledBorder("Текст отчета"));

        JPanel reportControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        reportControls.add(new JLabel("Тип отчета:"));
        reportControls.add(reportTypeComboBox);
        reportControls.add(generateReportButton);

        JPanel reportPanel = new JPanel(new BorderLayout(5, 5));
        reportPanel.setBorder(BorderFactory.createTitledBorder("Отчет о вычислении"));
        reportPanel.add(reportControls, BorderLayout.NORTH);
        reportPanel.add(reportScroll, BorderLayout.CENTER);

        generateReportButton.setEnabled(false);
        generateReportButton.addActionListener(e -> onGenerateReport());

        // ===== Сборка окна =====
        add(top, BorderLayout.NORTH);
        add(listScroll, BorderLayout.CENTER);
        add(reportPanel, BorderLayout.SOUTH);

        // ===== Рендерер списка =====
        calculationList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean selected,
                                                          boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, selected, hasFocus);
                setText(describe((Calculation) value));
                return this;
            }
        });

        // ===== Обработчики (только ОДИН раз!) =====
        calculateButton.addActionListener(e -> onCalculateClicked());
        deleteButton.addActionListener(e -> {
            listPresenter.deleteSelected();
            lastCalculation = null;
            updateReportControlsState();
        });
    }

    // ====== ВЫЧИСЛЕНИЕ (здесь работает Builder) ======
    private void onCalculateClicked() {
        try {
            // 1. Собираем настройки из UI
            String varName = variableNameField.getText().trim();
            if (varName.isEmpty()) varName = "x";
            Map<String, Double> params = parseParameters(parametersField.getText());

            // 2. ПАТТЕРН СТРОИТЕЛЬ: собираем парсер
            FormulaParser parser = new Exp4jFormulaParser.Exp4jBuilder()
                    .variableName(varName)
                    .parameters(params)
                    .build();

            // 3. Подменяем парсер в существующем сервисе
            service.setParser(parser);

            // 4. Вызываем расчёт через Presenter
            if (formPresenter.calculateClicked()) {
                listPresenter.refresh();
                lastCalculation = findLastCalculation();
                updateReportControlsState();
            }
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    // ====== ФАБРИКА ОТЧЁТОВ ======
    private void onGenerateReport() {
        if (lastCalculation == null) {
            JOptionPane.showMessageDialog(this,
                    "Сначала выполните расчет",
                    "Нет данных",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        ReportFactory.ReportType selectedType =
                (ReportFactory.ReportType) reportTypeComboBox.getSelectedItem();
        if (selectedType == null) return;

        try {
            Report report = ReportFactory.createReport(selectedType);
            reportTextArea.setText(report.generate(lastCalculation));
            reportTextArea.setCaretPosition(0);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка формирования отчета: " + ex.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ====== ВСПОМОГАТЕЛЬНЫЕ ======
    private Calculation findLastCalculation() {
        if (listModel.getSize() == 0) return null;
        return listModel.getElementAt(listModel.getSize() - 1);
    }

    private void updateReportControlsState() {
        boolean hasCalculation = lastCalculation != null;
        generateReportButton.setEnabled(hasCalculation);
        if (!hasCalculation) {
            reportTextArea.setText("");
        }
    }

    // ====== ПАРСИНГ ПАРАМЕТРОВ "a=2, b=3" ======
    private Map<String, Double> parseParameters(String text) {
        Map<String, Double> result = new HashMap<>();
        if (text == null || text.isBlank()) return result;

        for (String pair : text.split(",")) {
            String trimmed = pair.trim();
            if (trimmed.isEmpty()) continue;
            String[] kv = trimmed.split("=");
            if (kv.length != 2) {
                throw new IllegalArgumentException(
                        "Неверный формат параметра: '" + trimmed + "'. Ожидается 'имя=значение'");
            }
            String key = kv[0].trim();
            String valueStr = kv[1].trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Имя параметра не может быть пустым: '" + trimmed + "'");
            }
            try {
                result.put(key, Double.parseDouble(valueStr));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "Параметр '" + key + "' имеет нечисловое значение: '" + valueStr + "'");
            }
        }
        return result;
    }

    private String describe(Calculation c) {
        String params = (c.getParameters() != null && !c.getParameters().isEmpty())
                ? " | " + c.getParameters() : "";

        return "f(x) = " + c.getFormula()
                + params
                + " | [" + String.format("%.4f", c.getLower())
                + "; " + String.format("%.4f", c.getUpper()) + "]"
                + " | " + c.getMethod()
                + " | n = " + c.getIntervals()
                + " | I = " + String.format("%.8f", c.getResult());
    }

    // ====== РЕАЛИЗАЦИЯ CalculatorView ======
    @Override public String getFormula()            { return formulaField.getText(); }
    @Override public String getLowerText()          { return lowerField.getText(); }
    @Override public String getUpperText()          { return upperField.getText(); }
    @Override public String getIntervalsText()      { return intervalsField.getText(); }
    @Override public IntegrationMethod getMethod()  { return (IntegrationMethod) methodBox.getSelectedItem(); }
    @Override public Calculation getSelected()      { return calculationList.getSelectedValue(); }

    @Override
    public String getParametersText() {
        return parametersField.getText();
    }

    @Override
    public void clearForm() {
        formulaField.setText("");
        lowerField.setText("");
        upperField.setText("");
    }

    @Override
    public void showCalculations(List<Calculation> calculations) {
        listModel.clear();
        for (Calculation c : calculations) listModel.addElement(c);
    }

    @Override
    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}