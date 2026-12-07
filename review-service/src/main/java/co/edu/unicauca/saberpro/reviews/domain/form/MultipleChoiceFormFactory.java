package co.edu.unicauca.saberpro.reviews.domain.form;

import java.util.List;

public class MultipleChoiceFormFactory extends EvaluationFormFactory {

    @Override
    protected List<Criterion> createSpecificCriteria() {
        return List.of(
                new Criterion("INDEPENDENCIA_OPCIONES", "Las opciones no se solapan ni se contienen entre sí", false));
    }

    @Override
    public String questionType() {
        return "MULTIPLE_CHOICE";
    }

    @Override
    protected String formName() {
        return "Formulario para selección múltiple";
    }
}
