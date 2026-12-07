package co.edu.unicauca.saberpro.questions.application;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.dto.ChangeRecord;
import co.edu.unicauca.saberpro.questions.application.dto.PageQuery;
import co.edu.unicauca.saberpro.questions.application.dto.PageResult;
import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.application.dto.TransitionRecord;
import co.edu.unicauca.saberpro.questions.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionAuditLog;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionEventPublisher;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionRepository;
import co.edu.unicauca.saberpro.questions.domain.model.ContentDiff;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Dobles de prueba de los puertos de salida, en memoria. Con la arquitectura hexagonal los
 * casos de uso se prueban sin base de datos, sin RabbitMQ y sin mocks.
 */
public class InMemoryQuestions implements QuestionRepository, QuestionAuditLog, QuestionEventPublisher, ProcessedEventStore {

    public final Map<UUID, Question.Data> rows = new HashMap<>();
    public final List<ChangeRecord> changes = new ArrayList<>();
    public final List<TransitionRecord> transitions = new ArrayList<>();
    public final List<String> events = new ArrayList<>();
    private final Set<UUID> processed = new HashSet<>();
    private long sequence = 6;

    // ---- QuestionRepository: guarda una copia, como haría la base de datos

    @Override
    public Question save(Question question) {
        Question.Data d = question.toData();
        long version = rows.containsKey(d.id()) ? d.version() + 1 : 0;
        Question.Data stored = new Question.Data(d.id(), d.code(), d.title(), d.type(), d.context(), d.statement(),
                d.options(), d.correctOption(), d.justification(), d.bibliography(), d.competence(), d.topic(),
                d.subtopic(), d.difficulty(), d.mediaUrl(), d.status(), d.authorId(), d.authorLogin(), d.pluginId(),
                d.createdAt(), d.updatedAt(), d.publishedAt(), d.archivedAt(), version);
        rows.put(d.id(), stored);
        return Question.restore(stored);
    }

    @Override
    public Optional<Question> findById(UUID id) {
        return Optional.ofNullable(rows.get(id)).map(Question::restore);
    }

    @Override
    public PageResult<Question> search(QuestionFilter filter, PageQuery page) {
        List<Question> all = rows.values().stream().map(Question::restore)
                .filter(q -> filter.authorId() == null || q.getAuthorId().equals(filter.authorId()))
                .filter(q -> filter.state() == null || q.getStatus() == filter.state())
                .toList();
        return new PageResult<>(all, 0, page.size(), all.size(), 1);
    }

    @Override
    public long nextCodeNumber() {
        return ++sequence;
    }

    @Override
    public Map<QuestionStatus, Long> countByStatus() {
        Map<QuestionStatus, Long> m = new EnumMap<>(QuestionStatus.class);
        rows.values().forEach(d -> m.merge(d.status(), 1L, Long::sum));
        return m;
    }

    // ---- QuestionAuditLog

    @Override
    public void recordChanges(UUID questionId, Actor actor, List<ContentDiff.FieldChange> list) {
        list.forEach(c -> changes.add(new ChangeRecord(null, c.field(), c.oldValue(), c.newValue(), actor.login(), null)));
    }

    @Override
    public void recordTransition(TransitionRecord transition) {
        transitions.add(transition);
    }

    @Override
    public List<ChangeRecord> changes(UUID questionId) {
        return changes;
    }

    @Override
    public List<TransitionRecord> transitions(UUID questionId) {
        return transitions.stream().filter(t -> t.questionId().equals(questionId)).toList();
    }

    // ---- QuestionEventPublisher: solo anotamos qué se emitió

    @Override
    public void submittedForReview(Question q, String correlationId) {
        events.add("PreguntaEnviadaARevision:" + q.getCode());
    }

    @Override
    public void published(Question q, String correlationId) {
        events.add("PreguntaPublicada:" + q.getCode() + ":" + correlationId);
    }

    @Override
    public void archived(Question q, String archivedBy, String correlationId) {
        events.add("PreguntaArchivada:" + q.getCode() + ":" + archivedBy);
    }

    // ---- ProcessedEventStore

    @Override
    public boolean markProcessed(UUID eventId, String eventType) {
        return processed.add(eventId);
    }

    /** Deja una pregunta guardada directamente en el estado pedido. */
    public Question storeIn(QuestionStatus status, Question q) {
        Question saved = save(q);
        if (status != QuestionStatus.BORRADOR) {
            saved.transitionTo(status);
            saved = save(saved);
        }
        return saved;
    }
}
