package co.edu.unicauca.saberpro.questions.application.port.out;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.dto.ChangeRecord;
import co.edu.unicauca.saberpro.questions.application.dto.TransitionRecord;
import co.edu.unicauca.saberpro.questions.domain.model.ContentDiff;

import java.util.List;
import java.util.UUID;

/** Historial de cambios (RF-29) y auditoría de estados (RF-30). */
public interface QuestionAuditLog {

    void recordChanges(UUID questionId, Actor actor, List<ContentDiff.FieldChange> changes);

    void recordTransition(TransitionRecord transition);

    List<ChangeRecord> changes(UUID questionId);

    List<TransitionRecord> transitions(UUID questionId);
}
