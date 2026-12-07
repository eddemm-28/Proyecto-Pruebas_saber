package co.edu.unicauca.saberpro.reviews.domain.form;

import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Escoge la fábrica concreta según el tipo de pregunta. */
public final class EvaluationForms {

    private final Map<String, EvaluationFormFactory> factories;

    public EvaluationForms(List<EvaluationFormFactory> factories) {
        this.factories = factories.stream()
                .collect(Collectors.toUnmodifiableMap(EvaluationFormFactory::questionType, Function.identity()));
    }

    public static EvaluationForms standard() {
        return new EvaluationForms(List.of(new MultipleChoiceFormFactory(), new CaseFormFactory(),
                new MultimediaFormFactory()));
    }

    public EvaluationForm forType(String questionType) {
        EvaluationFormFactory factory = factories.get(questionType);
        if (factory == null) {
            throw ReviewException.validation("No hay formulario de evaluación para el tipo " + questionType);
        }
        return factory.createForm();
    }
}
