package co.edu.unicauca.saberpro.questions.application;

import co.edu.unicauca.saberpro.questions.TestQuestions;
import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.exception.StaleVersionException;
import co.edu.unicauca.saberpro.questions.application.service.QuestionService;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionContent;
import co.edu.unicauca.saberpro.questions.domain.policy.ForbiddenOperationException;
import co.edu.unicauca.saberpro.questions.domain.state.InvalidStateTransitionException;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionAction;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.domain.validation.QuestionValidationException;
import co.edu.unicauca.saberpro.questions.domain.validation.QuestionValidator;
import co.edu.unicauca.saberpro.questions.plugin.impl.MultipleChoiceQuestionPlugin;
import co.edu.unicauca.saberpro.questions.plugin.registry.QuestionPluginRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionServiceTest {

    private InMemoryQuestions store;
    private QuestionService service;

    private final Actor autor = new Actor(UUID.randomUUID(), "autor1", "AUTOR");
    private final Actor admin = new Actor(UUID.randomUUID(), "admin", "ADMINISTRADOR");

    @BeforeEach
    void setUp() {
        store = new InMemoryQuestions();
        service = new QuestionService(store, store, store, new QuestionValidator(),
                QuestionPluginRegistry.of(List.of(new MultipleChoiceQuestionPlugin())));
    }

    private Question stored(QuestionStatus status) {
        return store.storeIn(status, Question.create(TestQuestions.valid(), "Q-2026-000007", autor.id(), autor.login(), "MANUAL"));
    }

    @Test
    void crearDejaLaPreguntaEnBorradorConCodigoYAuditoria() {
        Question q = service.create(TestQuestions.valid(), autor);
        assertEquals(QuestionStatus.BORRADOR, q.getStatus());
        assertTrue(q.getCode().endsWith("-000007"));
        assertEquals(1, store.transitions.size());
        assertNull(store.transitions.get(0).from());
        assertEquals(QuestionStatus.BORRADOR, store.transitions.get(0).to());
    }

    @Test
    void crearInvalidaNoPersiste() {
        QuestionContent invalida = TestQuestions.withOptions(List.of("Uno", "Dos", "Tres", "Todas las anteriores"), "A");
        assertThrows(QuestionValidationException.class, () -> service.create(invalida, autor));
        assertTrue(store.rows.isEmpty());
    }

    @Test
    void estudianteODocenteNoCrean() {
        assertThrows(ForbiddenOperationException.class,
                () -> service.create(TestQuestions.valid(), new Actor(UUID.randomUUID(), "doc", "DOCENTE")));
    }

    @Test
    void pluginGeneraYPersisteConSuId() {
        Question q = service.generateWithPlugin("multiple-choice",
                TestQuestions.pluginRequest("State", TestQuestions.valid().context(), null), autor);
        assertEquals("multiple-choice", q.getPluginId());
        assertEquals("B", q.getCorrectOption());
    }

    @Test
    void editarEnBorradorRegistraHistorialPorCampo() {
        Question q = stored(QuestionStatus.BORRADOR);
        service.update(q.getId(), TestQuestions.withOptions(List.of("Singleton", "State", "Adapter", "Observer"), "B"),
                null, autor);
        assertEquals(1, store.changes.size());
        assertEquals("optionD", store.changes.get(0).field());
    }

    @Test
    void editarConVersionViejaFalla() {
        Question q = stored(QuestionStatus.BORRADOR);
        assertThrows(StaleVersionException.class,
                () -> service.update(q.getId(), TestQuestions.valid(), q.getVersion() + 5, autor));
    }

    @Test
    void noSeEditaFueraDeBorrador() {
        Question q = stored(QuestionStatus.PENDIENTE_REVISION);
        assertThrows(InvalidStateTransitionException.class, () -> service.update(q.getId(), TestQuestions.valid(), null, autor));
    }

    @Test
    void otroAutorNoEdita() {
        Question q = stored(QuestionStatus.BORRADOR);
        Actor otro = new Actor(UUID.randomUUID(), "otro", "AUTOR");
        assertThrows(ForbiddenOperationException.class, () -> service.update(q.getId(), TestQuestions.valid(), null, otro));
    }

    @Test
    void enviarARevisionEmiteEventoParaElReviewService() {
        Question q = stored(QuestionStatus.BORRADOR);
        Question enviada = service.transition(q.getId(), QuestionAction.SUBMIT, null, autor, "cid-9");
        assertEquals(QuestionStatus.PENDIENTE_REVISION, enviada.getStatus());
        assertEquals(List.of("PreguntaEnviadaARevision:Q-2026-000007"), store.events);
    }

    @Test
    void publicarEmitePreguntaPublicada() {
        Question q = stored(QuestionStatus.APROBADA);
        Question publicada = service.transition(q.getId(), QuestionAction.PUBLISH, null, admin, "cid-1");
        assertEquals(QuestionStatus.PUBLICADA, publicada.getStatus());
        assertEquals(List.of("PreguntaPublicada:Q-2026-000007:cid-1"), store.events);
    }

    @Test
    void archivarPublicadaEmiteEventoPeroArchivarBorradorNo() {
        Question publicada = stored(QuestionStatus.PUBLICADA);
        service.transition(publicada.getId(), QuestionAction.ARCHIVE, null, admin, null);
        assertEquals(List.of("PreguntaArchivada:Q-2026-000007:admin"), store.events);

        store.events.clear();
        Question borrador = store.storeIn(QuestionStatus.BORRADOR,
                Question.create(TestQuestions.valid(), "Q-2026-000008", autor.id(), autor.login(), "MANUAL"));
        Question archivada = service.transition(borrador.getId(), QuestionAction.ARCHIVE, null, autor, null);
        assertTrue(store.events.isEmpty());
        assertEquals(QuestionStatus.ARCHIVADA, archivada.getStatus());
    }

    @Test
    void elRevisorYaNoApruebaPorRest() {
        Question q = stored(QuestionStatus.EN_REVISION);
        Actor revisor = new Actor(UUID.randomUUID(), "rev1", "REVISOR");
        assertThrows(ForbiddenOperationException.class,
                () -> service.transition(q.getId(), QuestionAction.APPROVE, null, revisor, null));
    }

    @Test
    void transicionInvalidaNoAuditaNiEmite() {
        Question q = stored(QuestionStatus.BORRADOR);
        assertThrows(InvalidStateTransitionException.class,
                () -> service.transition(q.getId(), QuestionAction.PUBLISH, null, admin, null));
        assertTrue(store.transitions.isEmpty());
        assertTrue(store.events.isEmpty());
    }
}
