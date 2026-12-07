package co.edu.unicauca.saberpro.questions.domain.model;

import co.edu.unicauca.saberpro.questions.domain.state.InvalidStateTransitionException;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionAction;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionState;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStateContext;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStates;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Agregado Pregunta (A12). Es el contexto del patrón State (A13): no decide las transiciones,
 * se las delega al {@link QuestionState} que corresponde a su estado actual.
 *
 * <p>En el Corte 3 dejó de ser una entidad JPA: la persistencia vive en el adaptador de
 * infraestructura y aquí solo queda la lógica del negocio.</p>
 */
public class Question implements QuestionStateContext {

    private final UUID id;
    private final String code;
    private final UUID authorId;
    private final String authorLogin;
    private final String pluginId;
    private final Instant createdAt;

    private String title;
    private QuestionType type;
    private String context;
    private String statement;
    private List<QuestionOption> options = List.of();
    private String correctOption;
    private String justification;
    private String bibliography;
    private String competence;
    private String topic;
    private String subtopic;
    private Difficulty difficulty;
    private String mediaUrl;
    private QuestionStatus status;
    private Instant updatedAt;
    private Instant publishedAt;
    private Instant archivedAt;
    private long version;

    private Question(UUID id, String code, UUID authorId, String authorLogin, String pluginId, Instant createdAt) {
        this.id = id;
        this.code = code;
        this.authorId = authorId;
        this.authorLogin = authorLogin;
        this.pluginId = pluginId == null ? "MANUAL" : pluginId;
        this.createdAt = createdAt;
    }

    public static Question create(QuestionContent content, String code, UUID authorId, String authorLogin, String pluginId) {
        Question q = new Question(UUID.randomUUID(), code, authorId, authorLogin, pluginId, Instant.now());
        q.status = QuestionStatus.BORRADOR;
        q.applyContent(content);
        return q;
    }

    /** Reconstruye la pregunta desde lo guardado (lo usa el adaptador de persistencia). */
    public static Question restore(Data d) {
        Question q = new Question(d.id(), d.code(), d.authorId(), d.authorLogin(), d.pluginId(), d.createdAt());
        q.title = d.title();
        q.type = d.type();
        q.context = d.context();
        q.statement = d.statement();
        q.options = List.copyOf(d.options());
        q.correctOption = d.correctOption();
        q.justification = d.justification();
        q.bibliography = d.bibliography();
        q.competence = d.competence();
        q.topic = d.topic();
        q.subtopic = d.subtopic();
        q.difficulty = d.difficulty();
        q.mediaUrl = d.mediaUrl();
        q.status = d.status();
        q.updatedAt = d.updatedAt();
        q.publishedAt = d.publishedAt();
        q.archivedAt = d.archivedAt();
        q.version = d.version();
        return q;
    }

    public Data toData() {
        return new Data(id, code, title, type, context, statement, options, correctOption, justification, bibliography,
                competence, topic, subtopic, difficulty, mediaUrl, status, authorId, authorLogin, pluginId, createdAt,
                updatedAt, publishedAt, archivedAt, version);
    }

    // ---------------------------------------------------------------- State

    public QuestionState state() {
        return QuestionStates.of(status);
    }

    @Override
    public QuestionStatus getStatus() {
        return status;
    }

    @Override
    public void transitionTo(QuestionStatus next) {
        this.status = next;
        Instant now = Instant.now();
        this.updatedAt = now;
        if (next == QuestionStatus.PUBLICADA) {
            this.publishedAt = now;
        } else if (next == QuestionStatus.ARCHIVADA) {
            this.archivedAt = now;
        }
    }

    /** Ejecuta la acción delegando en el estado actual. @return el estado que tenía antes */
    public QuestionStatus apply(QuestionAction action) {
        QuestionStatus from = status;
        state().apply(action, this);
        return from;
    }

    public Set<QuestionAction> allowedActions() {
        return state().allowedActions();
    }

    // ---------------------------------------------------------------- contenido

    /** RF-06: solo se edita en Borrador. @return cambios campo a campo para el historial (RF-29). */
    public List<ContentDiff.FieldChange> updateContent(QuestionContent newContent) {
        if (!state().isEditable()) {
            throw new InvalidStateTransitionException(status,
                    "Solo se pueden editar preguntas en Borrador (estado actual: " + status.displayName() + ")");
        }
        List<ContentDiff.FieldChange> changes = ContentDiff.between(content(), newContent);
        if (!changes.isEmpty()) {
            applyContent(newContent);
        }
        return changes;
    }

    private void applyContent(QuestionContent c) {
        this.title = c.title();
        this.type = c.type();
        this.context = c.context();
        this.statement = c.statement();
        List<QuestionOption> opts = new ArrayList<>();
        for (int i = 0; i < c.options().size(); i++) {
            opts.add(new QuestionOption(QuestionContent.LABELS.get(i), c.options().get(i)));
        }
        this.options = List.copyOf(opts);
        this.correctOption = c.correctOption();
        this.justification = c.justification();
        this.bibliography = c.bibliography();
        this.competence = c.competence();
        this.topic = c.topic();
        this.subtopic = c.subtopic();
        this.difficulty = Difficulty.tryParse(c.difficulty()).orElseThrow();
        this.mediaUrl = c.mediaUrl();
        this.updatedAt = Instant.now();
    }

    public QuestionContent content() {
        return new QuestionContent(title, type, context, statement,
                options.stream().map(QuestionOption::text).toList(), correctOption, justification,
                bibliography, competence, topic, subtopic, difficulty == null ? null : difficulty.name(), mediaUrl);
    }

    public boolean isOwnedBy(UUID userId) {
        return authorId.equals(userId);
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public QuestionType getType() { return type; }
    public String getContext() { return context; }
    public String getStatement() { return statement; }
    public List<QuestionOption> getOptions() { return options; }
    public String getCorrectOption() { return correctOption; }
    public String getJustification() { return justification; }
    public String getBibliography() { return bibliography; }
    public String getCompetence() { return competence; }
    public String getTopic() { return topic; }
    public String getSubtopic() { return subtopic; }
    public Difficulty getDifficulty() { return difficulty; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorLogin() { return authorLogin; }
    public String getPluginId() { return pluginId; }
    public String getMediaUrl() { return mediaUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getArchivedAt() { return archivedAt; }
    public long getVersion() { return version; }

    /** Foto plana del agregado para guardarlo y reconstruirlo. */
    public record Data(UUID id, String code, String title, QuestionType type, String context, String statement,
                       List<QuestionOption> options, String correctOption, String justification, String bibliography,
                       String competence, String topic, String subtopic, Difficulty difficulty, String mediaUrl,
                       QuestionStatus status, UUID authorId, String authorLogin, String pluginId, Instant createdAt,
                       Instant updatedAt, Instant publishedAt, Instant archivedAt, long version) {
    }
}
