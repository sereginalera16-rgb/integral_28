import ru.gr05504.application.CalculationService;
import ru.gr05504.domain.FormulaParser;
import ru.gr05504.infrastructure.Exp4jFormulaParser;
import ru.gr05504.infrastructure.InMemoryCalculationRepository;
import ru.gr05504.ui.CalculatorWindow;

void main() {
    FormulaParser parser = new Exp4jFormulaParser.Exp4jBuilder()
            .variableName("x")
            .build();

    CalculationService service = new CalculationService(
            new InMemoryCalculationRepository(),
            parser
    );

    new CalculatorWindow(service).setVisible(true);
}