package co.edu.unicauca.saberpro.reviews.domain;

import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionChain;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionRule;
import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewPolicy;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static co.edu.unicauca.saberpro.reviews.TestData.ANA;
import static co.edu.unicauca.saberpro.reviews.TestData.AUTHOR;
import static co.edu.unicauca.saberpro.reviews.TestData.LUIS;
import static co.edu.unicauca.saberpro.reviews.TestData.MARTA;
import static co.edu.unicauca.saberpro.reviews.TestData.allScores;
import static co.edu.unicauca.saberpro.reviews.TestData.approve;
import static co.edu.unicauca.saberpro.reviews.TestData.question;
import static co.edu.unicauca.saberpro.reviews.TestData.reject;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewRoundTest {

    private final ReviewPolicy policy = ReviewPolicy.defaults();
    private final EvaluationForm form = EvaluationForms.standard().forType("MULTIPLE_CHOICE");
    private final DecisionRule rules = DecisionChain.standard(3.5);

    private ReviewRound assigned(Reviewer... reviewers) {
        ReviewRound r = ReviewRound.open(question("MULTIPLE_CHOICE"), 1, Instant.now());
        r.assign(List.of(reviewers), "admin", policy, Instant.now());
        return r;
    }

    @Test
    void elAutorNoPuedeRevisarSuPropiaPregunta() {
        ReviewRound r = ReviewRound.open(question("MULTIPLE_CHOICE"), 1, Instant.now());
        ReviewException ex = assertThrows(ReviewException.class,
                () -> r.assign(List.of(ANA, new Reviewer(AUTHOR, "autor1")), "admin", policy, Instant.now()));
        assertTrue(ex.getMessage().contains("autor"));
    }

    @Test
    void validaCantidadYRepetidos() {
        ReviewRound r = ReviewRound.open(question("MULTIPLE_CHOICE"), 1, Instant.now());
        assertThrows(ReviewException.class, () -> r.assign(List.of(ANA), "admin", policy, Instant.now()));
        assertThrows(ReviewException.class, () -> r.assign(List.of(ANA, ANA), "admin", policy, Instant.now()));
        assertThrows(ReviewException.class,
                () -> r.assign(List.of(ANA, LUIS, MARTA, new Reviewer(UUID.randomUUID(), "x")), "admin", policy, Instant.now()));
        assertEquals(ReviewStatus.PENDIENTE_ASIGNACION, r.getStatus());
    }

    @Test
    void noSeReasignaUnaRondaEnCurso() {
        ReviewRound r = assigned(ANA, LUIS);
        assertEquals(ReviewStatus.EN_CURSO, r.getStatus());
        assertThrows(ReviewException.class, () -> r.assign(List.of(ANA, MARTA), "admin", policy, Instant.now()));
    }

    @Test
    void laRondaSeCierraCuandoEvaluaElUltimo() {
        ReviewRound r = assigned(ANA, LUIS);
        assertTrue(r.submitEvaluation(ANA, approve(form, 4), form, rules).isEmpty());
        assertEquals(ReviewStatus.EN_CURSO, r.getStatus());
        assertTrue(r.submitEvaluation(LUIS, approve(form, 5), form, rules).isPresent());
        assertEquals(ReviewStatus.APROBADA, r.getStatus());
        assertEquals("PUNTAJE_Y_MAYORIA", r.getDecisionRule());
    }

    @Test
    void reglasDeEnvio() {
        ReviewRound r = assigned(ANA, LUIS);
        // no asignado
        assertThrows(ReviewException.class, () -> r.submitEvaluation(MARTA, approve(form, 4), form, rules));
        // rechazar sin observaciones
        Evaluation sinObs = new Evaluation(allScores(form, 2), Verdict.RECHAZA, List.of(), Instant.now());
        assertThrows(ReviewException.class, () -> r.submitEvaluation(ANA, sinObs, form, rules));
        // dos veces
        r.submitEvaluation(ANA, approve(form, 4), form, rules);
        assertThrows(ReviewException.class, () -> r.submitEvaluation(ANA, approve(form, 4), form, rules));
    }

    @Test
    void empateQuedaParaElAdminYElDecide() {
        ReviewRound r = assigned(ANA, LUIS);
        r.submitEvaluation(ANA, approve(form, 4), form, rules);
        r.submitEvaluation(LUIS, reject(form, 4, "La justificación es corta"), form, rules);
        assertEquals(ReviewStatus.PENDIENTE_DECISION, r.getStatus());

        assertThrows(ReviewException.class, () -> r.decideManually(false, " ", "admin", Instant.now()));
        r.decideManually(true, null, "admin", Instant.now());
        assertEquals(ReviewStatus.APROBADA, r.getStatus());
        assertEquals("admin", r.getDecidedBy());
        assertEquals("DECISION_ADMIN", r.getDecisionRule());
    }
}
