package co.edu.unicauca.saberpro.reviews;

import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TestData {

    public static final UUID AUTHOR = UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final Reviewer ANA = new Reviewer(UUID.fromString("22222222-2222-2222-2222-222222222222"), "ana.revisora");
    public static final Reviewer LUIS = new Reviewer(UUID.fromString("33333333-3333-3333-3333-333333333333"), "luis.revisor");
    public static final Reviewer MARTA = new Reviewer(UUID.fromString("44444444-4444-4444-4444-444444444444"), "marta.revisora");

    private TestData() {
    }

    public static QuestionSnapshot question(String type) {
        return new QuestionSnapshot(UUID.randomUUID(), "Q-2026-000042", 3, AUTHOR, "autor1",
                "Patrón State", type, "Un documento pasa por varios estados.",
                "¿Qué patrón encapsula el comportamiento que depende del estado?",
                List.of(new QuestionSnapshot.Option("A", "Singleton"), new QuestionSnapshot.Option("B", "State"),
                        new QuestionSnapshot.Option("C", "Adapter"), new QuestionSnapshot.Option("D", "Facade")),
                "B", "State delega en un objeto por estado.", "Diseño de software", "Patrones", "Comportamiento", "MEDIA");
    }

    /** Todos los criterios con el mismo puntaje. */
    public static Map<String, Integer> allScores(EvaluationForm form, int score) {
        Map<String, Integer> m = new HashMap<>();
        form.criteria().forEach(c -> m.put(c.code(), score));
        return m;
    }

    public static Evaluation approve(EvaluationForm form, int score) {
        return new Evaluation(allScores(form, score), Verdict.APRUEBA, List.of(), Instant.now());
    }

    public static Evaluation reject(EvaluationForm form, int score, String why) {
        return new Evaluation(allScores(form, score), Verdict.RECHAZA,
                List.of(new Observation(Observation.Field.ENUNCIADO, Observation.Severity.MAYOR, why)), Instant.now());
    }
}
