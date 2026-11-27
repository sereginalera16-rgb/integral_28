// ui/CalculatorWindow.java
package ru.gr05504.ui;

import ru.gr05504.application.CalculationService;
import ru.gr05504.application.ReportFactory;
import ru.gr05504.domain.Calculation;
import ru.gr05504.domain.IntegrationMethod;
import ru.gr05504.domain.Report;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class CalculatorWindow extends JFrame implements CalculatorView {

    private final JTextField formulaField = new JTextField(20);
    private final JTextField lowerField = new JTextField(10);
    private final JTextField upperField = new JTextField(10);
    private final JTextField intervalsField = new JTextField("100", 10);
    private final JComboBox<IntegrationMethod> methodBox = new JComboBox<>(IntegrationMethod.values());
    private final JButton calculateButton = new JButton("Вычислить");
    private final JButton deleteButton = new JButton("Удалить");
    private final DefaultListModel<Calculation> listModel = new DefaultListModel<>();
    private final JList<Calculation> calculationList = new JList<>(listModel);

    // === НОВЫЕ ПОЛЯ ДЛЯ ФАБРИКИ ОТЧЕТОВ ===
    private final JComboBox<ReportFactory.ReportType> reportTypeComboBox =
            new JComboBox<>(ReportFactory.ReportType.values());
    private final JButton generateReportButton = new JButton("Сформировать отчет");
    private final JTextArea reportTextArea = new JTextArea(8, 40);
    private Calculation lastCalculation; // последний успешный расчет

    private final CalculationFormPresenter formPresenter;
    private final CalculationListPresenter listPresenter;

    public CalculatorWindow(CalculationService service) {
        this.formPresenter = new CalculationFormPresenter(this, service);
        this.listPresenter = new CalculationListPresenter(this, service);

        setTitle("Определённый интеграл");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildLayout();
        setSize(760, 620); // немного увеличили высоту под панель отчета
        setLocationRelativeTo(null);
        listPresenter.start();
    }

    private void buildLayout() {
        // ---- Форма ввода (как было) ----
        JPanel form = new JPanel(new GridLayout(5, 2, 5, 5));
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

        JPanel buttons = new JPanel(new FlowLayout());
        buttons.add(calculateButton);
        buttons.add(deleteButton);

        JPanel top = new JPanel(new BorderLayout(5, 5));
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        // ---- Центр: список расчетов ----
        JScrollPane listScroll = new JScrollPane(calculationList);

        // === НОВОЕ: панель отчетов ===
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

        generateReportButton.setEnabled(false); // пока нет расчета — недоступна
        generateReportButton.addActionListener(e -> onGenerateReport());

        // ---- Собираем окно ----
        add(top, BorderLayout.NORTH);
        add(listScroll, BorderLayout.CENTER);
        add(reportPanel, BorderLayout.SOUTH); // панель отчета внизу

        // ---- Рендерер списка (как было) ----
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

        // ---- Обработчики ----
        calculateButton.addActionListener(e -> {
            if (formPresenter.calculateClicked()) {
                listPresenter.refresh();
                // После успешного расчета берём последний элемент списка
                // (Presenter.refresh обновит список, но не вернёт результат напрямую)
                lastCalculation = findLastCalculation();
                updateReportControlsState();
            }
        });
        deleteButton.addActionListener(e -> {
            listPresenter.deleteSelected();
            lastCalculation = null;
            updateReportControlsState();
        });
    }

    // Вспомогательный метод: берём последний добавленный расчет из списка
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
            // ПАТТЕРН ФАБРИЧНЫЙ МЕТОД В ДЕЙСТВИИ:
            Report report = ReportFactory.createReport(selectedType);
            String text = report.generate(lastCalculation);

            reportTextArea.setText(text);
            reportTextArea.setCaretPosition(0);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка формирования отчета: " + ex.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Строка списка: параметры решения и ответ
    private String describe(Calculation c) {
        return "f(x) = " + c.getFormula()
                + " | [" + String.format("%.4f", c.getLower())
                + "; " + String.format("%.4f", c.getUpper()) + "]"
                + " | " + c.getMethod()
                + " | n = " + c.getIntervals()
                + " | I = " + String.format("%.8f", c.getResult());
    }

    @Override public String getFormula()            { return formulaField.getText(); }
    @Override public String getLowerText()          { return lowerField.getText(); }
    @Override public String getUpperText()          { return upperField.getText(); }
    @Override public String getIntervalsText()      { return intervalsField.getText(); }
    @Override public IntegrationMethod getMethod()  { return (IntegrationMethod) methodBox.getSelectedItem(); }
    @Override public Calculation getSelected()      { return calculationList.getSelectedValue(); }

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