package co.edu.unicauca.saberpro.reviews.application;

import co.edu.unicauca.saberpro.reviews.TestData;
import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.dto.EvaluationInput;
import co.edu.unicauca.saberpro.reviews.application.port.in.ReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.service.AuditingReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.service.ReviewService;
import co.edu.unicauca.saberpro.reviews.application.service.SubmissionService;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionChain;
import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewPolicy;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import static co.edu.unicauca.saberpro.reviews.TestData.ANA;
import static co.edu.unicauca.saberpro.reviews.TestData.LUIS;
import static co.edu.unicauca.saberpro.reviews.TestData.allScores;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewServiceTest {

    private final Actor admin = new Actor(UUID.randomUUID(), "admin", "ADMINISTRADOR");
    private final Actor ana = new Actor(ANA.id(), ANA.login(), "REVISOR");
    private final Actor luis = new Actor(LUIS.id(), LUIS.login(), "REVISOR");
    private final Actor autor = new Actor(TestData.AUTHOR, "autor1", "AUTOR");
    private final EvaluationForm form = EvaluationForms.standard().forType("MULTIPLE_CHOICE");

    private InMemoryReviews store;
    private ReviewUseCases reviews;
    private SubmissionService submissions;

    @BeforeEach
    void setUp() {
        store = new InMemoryReviews();
        Clock clock = Clock.systemUTC();
        ReviewService service = new ReviewService(store, store, store, EvaluationForms.standard(),
                DecisionChain.standard(3.5), ReviewPolicy.defaults(), clock);
        reviews = new AuditingReviewUseCases(service, store, clock);
        submissions = new SubmissionService(store, store, clock);
    }

    private UUID submitted(QuestionSnapshot q) {
        assertTrue(submissions.onQuestionSubmitted(UUID.randomUUID(), q));
        return reviews.byStatus(null, admin).get(0).getId();
    }

    private EvaluationInput approve(int score) {
        return new EvaluationInput(allScores(form, score), Verdict.APRUEBA, List.of());
    }

    private EvaluationInput reject(int score) {
        return new EvaluationInput(allScores(form, score), Verdict.RECHAZA,
                List.of(new Observation(Observation.Field.OPCION_C, Observation.Severity.MAYOR, "Se parece mucho a la B")));
    }

    @Test
    void flujoCompletoAprobadoEmiteEventosYDejaBitacora() {
        UUID id = submitted(TestData.question("MULTIPLE_CHOICE"));
        reviews.assign(id, List.of(ANA, LUIS), admin, "cid");
        assertEquals(1, reviews.myPending(ana).size());

        reviews.submitEvaluation(id, approve(4), ana, "cid");
        ReviewRound cerrada = reviews.submitEvaluation(id, approve(5), luis, "cid");

        assertEquals(ReviewStatus.APROBADA, cerrada.getStatus());
        assertEquals(List.of("RevisionIniciada:1", "RevisionCompletada:APROBADA"), store.events);
        // Decorator: asignar, dos evaluaciones y el cierre
        assertEquals(List.of("ASIGNAR", "EVALUAR", "EVALUAR", "CERRAR_RONDA"),
                store.audit.stream().map(a -> a.action()).toList());
        assertTrue(reviews.myPending(ana).isEmpty());
    }

    @Test
    void empateNoEmiteHastaQueDecideElAdmin() {
        UUID id = submitted(TestData.question("MULTIPLE_CHOICE"));
        reviews.assign(id, List.of(ANA, LUIS), admin, null);
        reviews.submitEvaluation(id, approve(4), ana, null);
        reviews.submitEvaluation(id, reject(4), luis, null);
        assertEquals(List.of("RevisionIniciada:1"), store.events);

        reviews.decide(id, false, "Los distractores no discriminan", admin, null);
        assertEquals("RevisionCompletada:RECHAZADA", store.events.get(1));
    }

    @Test
    void reenviarDespuesDeRechazoAbreLaRondaSiguiente() {
        QuestionSnapshot q = TestData.question("MULTIPLE_CHOICE");
        UUID id = submitted(q);
        reviews.assign(id, List.of(ANA, LUIS), admin, null);
        reviews.submitEvaluation(id, reject(3), ana, null);
        reviews.submitEvaluation(id, reject(2), luis, null);

        assertTrue(submissions.onQuestionSubmitted(UUID.randomUUID(), q));
        List<ReviewRound> history = reviews.history(q.questionId(), autor);
        assertEquals(2, history.size());
        assertEquals(1, history.get(0).getRound());
        assertEquals(ReviewStatus.RECHAZADA, history.get(0).getStatus());
        assertEquals(2, history.get(1).getRound());
        assertEquals(ReviewStatus.PENDIENTE_ASIGNACION, history.get(1).getStatus());
    }

    @Test
    void eventoRepetidoOConRondaAbiertaNoAbreOtra() {
        QuestionSnapshot q = TestData.question("CASE");
        UUID eventId = UUID.randomUUID();
        assertTrue(submissions.onQuestionSubmitted(eventId, q));
        assertFalse(submissions.onQuestionSubmitted(eventId, q));
        assertFalse(submissions.onQuestionSubmitted(UUID.randomUUID(), q));
        assertEquals(1, store.rows.size());
    }

    @Test
    void permisos() {
        UUID id = submitted(TestData.question("MULTIPLE_CHOICE"));
        assertThrows(ReviewException.class, () -> reviews.assign(id, List.of(ANA, LUIS), ana, null));
        assertThrows(ReviewException.class, () -> reviews.byStatus(null, autor));
        reviews.assign(id, List.of(ANA, LUIS), admin, null);
        assertThrows(ReviewException.class, () -> reviews.submitEvaluation(id, approve(4), admin, null));
        Actor intruso = new Actor(UUID.randomUUID(), "otro", "AUTOR");
        assertThrows(ReviewException.class, () -> reviews.get(id, intruso));
        // el autor sí puede ver su revisión
        assertEquals(id, reviews.get(id, autor).getId());
    }

    @Test
    void siFallaLaOperacionNoQuedaRegistroEnBitacora() {
        UUID id = submitted(TestData.question("MULTIPLE_CHOICE"));
        assertThrows(ReviewException.class, () -> reviews.assign(id, List.of(ANA), admin, null));
        assertTrue(store.audit.isEmpty());
    }
}
