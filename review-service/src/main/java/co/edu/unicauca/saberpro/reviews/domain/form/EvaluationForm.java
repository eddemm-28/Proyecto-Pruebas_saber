package co.edu.unicauca.saberpro.reviews.domain.form;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** RF-17: formulario de evaluación para un tipo de pregunta. */
public record EvaluationForm(String questionType, String name, List<Criterion> criteria) {

    public static final int MIN_SCORE = 1;
    public static final int MAX_SCORE = 5;
    public static final int CRITICAL_FAIL_SCORE = 2;

    public EvaluationForm {
        criteria = List.copyOf(criteria);
    }

    /** @return lista de errores; vacía si los puntajes cubren todos los criterios y están en rango */
    public List<String> validate(Map<String, Integer> scores) {
        List<String> errors = new ArrayList<>();
        if (scores == null) {
            return List.of("Faltan los puntajes del formulario");
        }
        Set<String> codes = criteria.stream().map(Criterion::code).collect(Collectors.toSet());
        for (Criterion c : criteria) {
            Integer s = scores.get(c.code());
            if (s == null) {
                errors.add("Falta el puntaje de '" + c.description() + "'");
            } else if (s < MIN_SCORE || s > MAX_SCORE) {
                errors.add("El puntaje de '" + c.description() + "' debe estar entre 1 y 5");
            }
        }
        scores.keySet().stream().filter(k -> !codes.contains(k))
                .forEach(k -> errors.add("El criterio '" + k + "' no hace parte del formulario"));
        return errors;
    }
}
