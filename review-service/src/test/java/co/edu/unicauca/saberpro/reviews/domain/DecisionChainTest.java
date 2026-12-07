package co.edu.unicauca.saberpro.reviews.domain;

import co.edu.unicauca.saberpro.reviews.domain.decision.Decision;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionChain;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionOutcome;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionRule;
import co.edu.unicauca.saberpro.reviews.domain.decision.RoundResult;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static co.edu.unicauca.saberpro.reviews.TestData.allScores;
import static co.edu.unicauca.saberpro.reviews.TestData.approve;
import static co.edu.unicauca.saberpro.reviews.TestData.reject;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DecisionChainTest {

    private final EvaluationForm form = EvaluationForms.standard().forType("MULTIPLE_CHOICE");
    private final DecisionRule chain = DecisionChain.standard(3.5);

    private Decision decide(Evaluation... evaluations) {
        return chain.decide(new RoundResult(form, List.of(evaluations)));
    }

    @Test
    void criterioCriticoReprobadoRechazaAunqueTodosAprueben() {
        Map<String, Integer> scores = new HashMap<>(allScores(form, 5));
        scores.put("DISTRACTORES", 2); // crítico
        Evaluation conCritico = new Evaluation(scores, Verdict.APRUEBA, List.of(), Instant.now());

        Decision d = decide(conCritico, approve(form, 5));
        assertEquals(DecisionOutcome.RECHAZADA, d.outcome());
        assertEquals("CRITERIO_CRITICO", d.rule());
    }

    @Test
    void observacionCriticaTambienRechaza() {
        Evaluation e = new Evaluation(allScores(form, 5), Verdict.APRUEBA,
                List.of(new Observation(Observation.Field.OPCION_C, Observation.Severity.CRITICA, "C también es correcta")),
                Instant.now());
        assertEquals("CRITERIO_CRITICO", decide(e, approve(form, 5)).rule());
    }

    @Test
    void todosRechazanSeRechaza() {
        Decision d = decide(reject(form, 3, "Ambiguo"), reject(form, 4, "Mal redactado"));
        assertEquals(DecisionOutcome.RECHAZADA, d.outcome());
        assertEquals("RECHAZO_UNANIME", d.rule());
    }

    @Test
    void buenPromedioYMayoriaAprueba() {
        Decision d = decide(approve(form, 4), approve(form, 5), reject(form, 3, "Podría mejorar"));
        assertEquals(DecisionOutcome.APROBADA, d.outcome());
        assertEquals("PUNTAJE_Y_MAYORIA", d.rule());
        assertEquals(4.0, d.averageScore(), 0.001);
    }

    @Test
    void empateOPuntajeBajoLoDecideElAdmin() {
        assertEquals(DecisionOutcome.PENDIENTE_ADMIN, decide(approve(form, 4), reject(form, 4, "No me convence")).outcome());
        // mayoría a favor pero promedio 3 < 3.5
        Decision bajo = decide(approve(form, 3), approve(form, 3));
        assertEquals(DecisionOutcome.PENDIENTE_ADMIN, bajo.outcome());
        assertEquals("DESEMPATE_ADMIN", bajo.rule());
    }
}
