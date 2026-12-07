package co.edu.unicauca.saberpro.reviews.domain.form;

import java.util.List;

public class CaseFormFactory extends EvaluationFormFactory {

    @Override
    protected List<Criterion> createSpecificCriteria() {
        return List.of(
                new Criterion("PERTINENCIA_CASO", "El caso es realista y necesario para responder", true),
                new Criterion("SUFICIENCIA_DATOS", "El caso trae los datos suficientes, sin información de relleno", false));
    }

    @Override
    public String questionType() {
        return "CASE";
    }

    @Override
    protected String formName() {
        return "Formulario para pregunta de análisis de caso";
    }
}
