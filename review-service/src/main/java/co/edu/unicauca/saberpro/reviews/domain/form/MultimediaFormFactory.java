package co.edu.unicauca.saberpro.reviews.domain.form;

import java.util.List;

public class MultimediaFormFactory extends EvaluationFormFactory {

    @Override
    protected List<Criterion> createSpecificCriteria() {
        return List.of(
                new Criterion("RECURSO_NECESARIO", "El recurso multimedia es necesario para responder", true),
                new Criterion("CALIDAD_RECURSO", "El recurso se ve o se oye bien y tiene licencia de uso", false));
    }

    @Override
    public String questionType() {
        return "MULTIMEDIA";
    }

    @Override
    protected String formName() {
        return "Formulario para pregunta con recurso multimedia";
    }
}
