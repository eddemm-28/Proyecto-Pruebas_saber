package co.edu.unicauca.saberpro.questions.application.service;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.dto.ChangeRecord;
import co.edu.unicauca.saberpro.questions.application.dto.PageQuery;
import co.edu.unicauca.saberpro.questions.application.dto.PageResult;
import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.application.dto.TransitionRecord;
import co.edu.unicauca.saberpro.questions.application.exception.NotFoundException;
import co.edu.unicauca.saberpro.questions.application.exception.StaleVersionException;
import co.edu.unicauca.saberpro.questions.application.port.in.QuestionUseCases;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionAuditLog;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionEventPublisher;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionRepository;
import co.edu.unicauca.saberpro.questions.domain.model.ContentDiff;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionContent;
import co.edu.unicauca.saberpro.questions.domain.policy.ForbiddenOperationException;
import co.edu.unicauca.saberpro.questions.domain.policy.QuestionPermissions;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionAction;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.domain.validation.QuestionValidator;
import co.edu.unicauca.saberpro.questions.plugin.api.PluginRequest;
import co.edu.unicauca.saberpro.questions.plugin.api.QuestionPlugin;
import co.edu.unicauca.saberpro.questions.plugin.registry.QuestionPluginRegistry;

import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Casos de uso del banco de preguntas (A12–A19). No conoce JPA, ni RabbitMQ, ni Spring:
 * todo lo de afuera entra por los puertos del constructor.
 */
public class QuestionService implements QuestionUseCases {

    private final QuestionRepository questions;
    private final QuestionAuditLog audit;
    private final QuestionEventPublisher events;
    private final QuestionValidator validator;
    private final QuestionPluginRegistry plugins;

    public QuestionService(QuestionRepository questions, QuestionAuditLog audit, QuestionEventPublisher events,
                           QuestionValidator validator, QuestionPluginRegistry plugins) {
        this.questions = questions;
        this.audit = audit;
        this.events = events;
        this.validator = validator;
        this.plugins = plugins;
    }

    // ---------------------------------------------------------------- creación

    /** RF-05 + RF-08..RF-13: crea la pregunta en Borrador. */
    @Override
    public Question create(QuestionContent content, Actor actor) {
        return create(content, actor, "MANUAL");
    }

    /** A14: lo que genera un plugin pasa por los mismos validadores. */
    @Override
    public Question generateWithPlugin(String pluginId, PluginRequest request, Actor actor) {
        QuestionPlugin plugin = plugins.find(pluginId)
                .orElseThrow(() -> new NotFoundException("No existe el plugin '" + pluginId + "'"));
        return create(plugin.generate(request), actor, plugin.id());
    }

    private Question create(QuestionContent content, Actor actor, String pluginId) {
        if (!QuestionPermissions.canCreate(actor.role())) {
            throw new ForbiddenOperationException("Solo autores y administradores pueden crear preguntas.");
        }
        validator.validateOrThrow(content);
        String code = "Q-" + Year.now().getValue() + "-" + String.format("%06d", questions.nextCodeNumber());
        Question q = questions.save(Question.create(content, code, actor.id(), actor.login(), pluginId));
        audit.recordTransition(TransitionRecord.of(q.getId(), null, QuestionStatus.BORRADOR, actor,
                "Creada" + ("MANUAL".equals(pluginId) ? "" : " con el plugin " + pluginId)));
        return q;
    }

    // ---------------------------------------------------------------- edición

    /** RF-06: edición solo en Borrador y solo por el autor; RF-29: historial por campo. */
    @Override
    public Question update(UUID id, QuestionContent content, Long expectedVersion, Actor actor) {
        Question q = find(id);
        QuestionPermissions.checkCanEdit(actor.role(), q.isOwnedBy(actor.id()));
        if (expectedVersion != null && expectedVersion != q.getVersion()) {
            throw new StaleVersionException();
        }
        validator.validateOrThrow(content);
        List<ContentDiff.FieldChange> changes = q.updateContent(content);
        audit.recordChanges(q.getId(), actor, changes);
        return questions.save(q);
    }

    // ---------------------------------------------------------------- estados

    /**
     * A13 + A19: el State decide si la transición es válida y {@link QuestionPermissions} si el
     * actor puede hacerla. Enviar a revisión, publicar y archivar una publicada emiten eventos.
     */
    @Override
    public Question transition(UUID id, QuestionAction action, String comment, Actor actor, String correlationId) {
        Question q = find(id);
        QuestionPermissions.checkCanApply(action, q.getStatus(), actor.role(), q.isOwnedBy(actor.id()), comment);
        return applyTransition(q, action, comment, actor, correlationId);
    }

    Question applyTransition(Question q, QuestionAction action, String comment, Actor actor, String correlationId) {
        QuestionStatus from = q.apply(action);
        audit.recordTransition(TransitionRecord.of(q.getId(), from, q.getStatus(), actor, comment));
        Question saved = questions.save(q);

        if (action == QuestionAction.SUBMIT) {
            events.submittedForReview(saved, correlationId);
        } else if (action == QuestionAction.PUBLISH) {
            events.published(saved, correlationId);
        } else if (action == QuestionAction.ARCHIVE && from == QuestionStatus.PUBLICADA) {
            events.archived(saved, actor.login(), correlationId);
        }
        return saved;
    }

    // ---------------------------------------------------------------- consultas

    @Override
    public Question get(UUID id, Actor actor) {
        Question q = find(id);
        if (!QuestionPermissions.canRead(actor.role(), q.isOwnedBy(actor.id()))) {
            throw new ForbiddenOperationException("No puede consultar preguntas de otros autores.");
        }
        return q;
    }

    /** RF-07. Un autor solo ve las suyas salvo que su rol tenga lectura global. */
    @Override
    public PageResult<Question> search(QuestionFilter filter, boolean onlyMine, Actor actor, PageQuery page) {
        QuestionFilter effective = (onlyMine || !QuestionPermissions.canReadAll(actor.role()))
                ? filter.withAuthor(actor.id()) : filter;
        return questions.search(effective, page);
    }

    @Override
    public List<ChangeRecord> history(UUID id, Actor actor) {
        checkOwnerOrAdmin(find(id), actor);
        return audit.changes(id);
    }

    @Override
    public List<TransitionRecord> stateAudit(UUID id, Actor actor) {
        checkOwnerOrAdmin(find(id), actor);
        return audit.transitions(id);
    }

    @Override
    public Map<QuestionStatus, Long> countByState() {
        return questions.countByStatus();
    }

    @Override
    public List<QuestionPlugin> plugins() {
        return List.copyOf(plugins.all());
    }

    Question find(UUID id) {
        return questions.findById(id).orElseThrow(() -> new NotFoundException("Pregunta no encontrada: " + id));
    }

    private void checkOwnerOrAdmin(Question q, Actor actor) {
        if (!q.isOwnedBy(actor.id()) && !QuestionPermissions.ADMIN.equals(actor.role())) {
            throw new ForbiddenOperationException("Solo el autor o un administrador pueden ver el historial.");
        }
    }
}
