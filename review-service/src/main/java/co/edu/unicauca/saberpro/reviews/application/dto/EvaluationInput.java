package co.edu.unicauca.saberpro.reviews.application.dto;

import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;

import java.util.List;
import java.util.Map;

/** Lo que manda el revisor al diligenciar el formulario. */
public record EvaluationInput(Map<String, Integer> scores, Verdict verdict, List<Observation> observations) {
}
