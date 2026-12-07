package co.edu.unicauca.saberpro.questions.infrastructure.persistence;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.dto.ChangeRecord;
import co.edu.unicauca.saberpro.questions.application.dto.TransitionRecord;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionAuditLog;
import co.edu.unicauca.saberpro.questions.domain.model.ContentDiff;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.ChangeHistoryEntity;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.StateAuditEntity;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository.ChangeHistoryJpaRepository;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository.StateAuditJpaRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class AuditLogAdapter implements QuestionAuditLog {

    private final ChangeHistoryJpaRepository changes;
    private final StateAuditJpaRepository transitions;

    public AuditLogAdapter(ChangeHistoryJpaRepository changes, StateAuditJpaRepository transitions) {
        this.changes = changes;
        this.transitions = transitions;
    }

    @Override
    public void recordChanges(UUID questionId, Actor actor, List<ContentDiff.FieldChange> fieldChanges) {
        Instant now = Instant.now();
        for (ContentDiff.FieldChange c : fieldChanges) {
            ChangeHistoryEntity e = new ChangeHistoryEntity();
            e.questionId = questionId;
            e.changedBy = actor.id();
            e.changedByLogin = actor.login();
            e.fieldName = c.field();
            e.oldValue = c.oldValue();
            e.newValue = c.newValue();
            e.changedAt = now;
            changes.save(e);
        }
    }

    @Override
    public void recordTransition(TransitionRecord t) {
        StateAuditEntity e = new StateAuditEntity();
        e.questionId = t.questionId();
        e.fromState = t.from();
        e.toState = t.to();
        e.changedBy = t.changedById();
        e.changedByLogin = t.changedBy();
        e.comment = t.comment();
        e.changedAt = t.changedAt();
        transitions.save(e);
    }

    @Override
    public List<ChangeRecord> changes(UUID questionId) {
        return changes.findByQuestionIdOrderByChangedAtDescIdDesc(questionId).stream()
                .map(e -> new ChangeRecord(e.id, e.fieldName, e.oldValue, e.newValue, e.changedByLogin, e.changedAt))
                .toList();
    }

    @Override
    public List<TransitionRecord> transitions(UUID questionId) {
        return transitions.findByQuestionIdOrderByChangedAtAscIdAsc(questionId).stream()
                .map(e -> new TransitionRecord(e.id, e.questionId, e.fromState, e.toState, e.changedBy,
                        e.changedByLogin, e.comment, e.changedAt))
                .toList();
    }
}
