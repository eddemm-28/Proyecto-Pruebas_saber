package co.edu.unicauca.saberpro.questions.infrastructure.persistence;

import co.edu.unicauca.saberpro.questions.application.dto.PageQuery;
import co.edu.unicauca.saberpro.questions.application.dto.PageResult;
import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionRepository;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionOption;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.QuestionEntity;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.QuestionOptionEmbeddable;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository.QuestionJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador del puerto {@link QuestionRepository} con Spring Data JPA y PostgreSQL.
 * Si mañana se cambia de motor, se reemplaza esta clase y nada más (ver ADR-013).
 */
@Component
public class QuestionPersistenceAdapter implements QuestionRepository {

    private final QuestionJpaRepository jpa;

    public QuestionPersistenceAdapter(QuestionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Question save(Question question) {
        // Si la fila ya está en el contexto de persistencia se actualiza esa misma instancia, así
        // Hibernate compara contra la versión que se leyó y detecta ediciones concurrentes.
        QuestionEntity e = jpa.findById(question.getId()).orElseGet(QuestionEntity::new);
        copy(question.toData(), e);
        return toDomain(jpa.saveAndFlush(e));
    }

    @Override
    public Optional<Question> findById(UUID id) {
        return jpa.findById(id).map(QuestionPersistenceAdapter::toDomain);
    }

    @Override
    public PageResult<Question> search(QuestionFilter filter, PageQuery page) {
        Page<QuestionEntity> result = jpa.findAll(QuestionSpecifications.from(filter),
                PageRequest.of(page.page(), page.size(), Sort.by(Sort.Direction.DESC, "updatedAt")));
        return new PageResult<>(result.getContent().stream().map(QuestionPersistenceAdapter::toDomain).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public long nextCodeNumber() {
        return jpa.nextCodeNumber();
    }

    @Override
    public Map<QuestionStatus, Long> countByStatus() {
        Map<QuestionStatus, Long> result = new EnumMap<>(QuestionStatus.class);
        for (QuestionStatus s : QuestionStatus.values()) {
            result.put(s, 0L);
        }
        jpa.countByStatus().forEach(c -> result.put(c.getStatus(), c.getTotal()));
        return result;
    }

    static void copy(Question.Data d, QuestionEntity e) {
        e.id = d.id();
        e.code = d.code();
        e.title = d.title();
        e.type = d.type();
        e.context = d.context();
        e.statement = d.statement();
        e.options.clear();
        d.options().forEach(o -> e.options.add(new QuestionOptionEmbeddable(o.label(), o.text())));
        e.correctOption = d.correctOption();
        e.justification = d.justification();
        e.bibliography = d.bibliography();
        e.competence = d.competence();
        e.topic = d.topic();
        e.subtopic = d.subtopic();
        e.difficulty = d.difficulty();
        e.mediaUrl = d.mediaUrl();
        e.status = d.status();
        e.authorId = d.authorId();
        e.authorLogin = d.authorLogin();
        e.pluginId = d.pluginId();
        e.createdAt = d.createdAt();
        e.updatedAt = d.updatedAt();
        e.publishedAt = d.publishedAt();
        e.archivedAt = d.archivedAt();
    }

    static Question toDomain(QuestionEntity e) {
        return Question.restore(new Question.Data(e.id, e.code, e.title, e.type, e.context, e.statement,
                e.options.stream().map(o -> new QuestionOption(o.label, o.text)).toList(), e.correctOption,
                e.justification, e.bibliography, e.competence, e.topic, e.subtopic, e.difficulty, e.mediaUrl,
                e.status, e.authorId, e.authorLogin, e.pluginId, e.createdAt, e.updatedAt, e.publishedAt,
                e.archivedAt, e.version == null ? 0 : e.version));
    }
}
