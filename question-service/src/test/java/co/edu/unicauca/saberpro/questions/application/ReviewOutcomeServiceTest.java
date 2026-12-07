package co.edu.unicauca.saberpro.questions.application;

import co.edu.unicauca.saberpro.questions.TestQuestions;
import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.service.QuestionService;
import co.edu.unicauca.saberpro.questions.application.service.ReviewOutcomeService;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.domain.validation.QuestionValidator;
import co.edu.unicauca.saberpro.questions.plugin.impl.MultipleChoiceQuestionPlugin;
import co.edu.unicauca.saberpro.questions.plugin.registry.QuestionPluginRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewOutcomeServiceTest {

    private InMemoryQuestions store;
    private ReviewOutcomeService outcomes;
    private final UUID autor = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        store = new InMemoryQuestions();
        QuestionService questions = new QuestionService(store, store, store, new QuestionValidator(),
                QuestionPluginRegistry.of(List.of(new MultipleChoiceQuestionPlugin())));
        outcomes = new ReviewOutcomeService(questions, store);
    }

    private Question stored(QuestionStatus status) {
        return store.storeIn(status, Question.create(TestQuestions.valid(), "Q-2026-000010", autor, "autor1", "MANUAL"));
    }

    private QuestionStatus statusOf(Question q) {
        return store.rows.get(q.getId()).status();
    }

    @Test
    void revisionIniciadaPasaLaPreguntaAEnRevision() {
        Question q = stored(QuestionStatus.PENDIENTE_REVISION);
        assertTrue(outcomes.onReviewStarted(UUID.randomUUID(), q.getId(), 1, "admin", "cid"));
        assertEquals(QuestionStatus.EN_REVISION, statusOf(q));
        assertEquals(Actor.SYSTEM_ID, store.transitions.get(0).changedById());
        assertEquals("review-service", store.transitions.get(0).changedBy());
    }

    @Test
    void revisionAprobadaYRechazada() {
        Question a = stored(QuestionStatus.EN_REVISION);
        assertTrue(outcomes.onReviewCompleted(UUID.randomUUID(), a.getId(), true, null, "regla de mayoría", null));
        assertEquals(QuestionStatus.APROBADA, statusOf(a));

        Question r = store.storeIn(QuestionStatus.EN_REVISION,
                Question.create(TestQuestions.valid(), "Q-2026-000011", autor, "autor1", "MANUAL"));
        assertTrue(outcomes.onReviewCompleted(UUID.randomUUID(), r.getId(), false, "La opción C también es correcta",
                "criterio crítico", null));
        assertEquals(QuestionStatus.RECHAZADA, statusOf(r));
        assertTrue(store.transitions.get(1).comment().startsWith("La opción C"));
    }

    @Test
    void cierreRecibidoAntesDelInicioAplicaAmbasTransiciones() {
        Question q = stored(QuestionStatus.PENDIENTE_REVISION);
        UUID closeEvent = UUID.randomUUID();

        assertTrue(outcomes.onReviewCompleted(closeEvent, q.getId(), true, null, "mayoría", "cid"));
        assertFalse(outcomes.onReviewStarted(UUID.randomUUID(), q.getId(), 1, "admin", "cid"));
        assertFalse(outcomes.onReviewCompleted(closeEvent, q.getId(), true, null, "mayoría", "cid"));
        assertEquals(QuestionStatus.APROBADA, statusOf(q));
        assertEquals(2, store.transitions.size());
    }

    @Test
    void elMismoEventoDosVecesSoloSeAplicaUna() {
        Question q = stored(QuestionStatus.PENDIENTE_REVISION);
        UUID eventId = UUID.randomUUID();
        assertTrue(outcomes.onReviewStarted(eventId, q.getId(), 1, "admin", null));
        assertFalse(outcomes.onReviewStarted(eventId, q.getId(), 1, "admin", null));
        assertEquals(1, store.transitions.size());
    }

    @Test
    void siLaPreguntaYaNoEstaEnElEstadoEsperadoSeIgnora() {
        Question archivada = stored(QuestionStatus.ARCHIVADA);
        assertFalse(outcomes.onReviewCompleted(UUID.randomUUID(), archivada.getId(), true, null, "admin", null));
        assertEquals(QuestionStatus.ARCHIVADA, statusOf(archivada));
    }
}
