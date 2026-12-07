package co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity;

import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** RF-30 / RNF-09: auditoría de cada transición de estado. */
@Entity
@Table(name = "question_state_audit")
public class StateAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "question_id", nullable = false)
    public UUID questionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_state", length = 20)
    public QuestionStatus fromState;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_state", nullable = false, length = 20)
    public QuestionStatus toState;

    @Column(name = "changed_by", nullable = false)
    public UUID changedBy;

    @Column(name = "changed_by_login", nullable = false, length = 50)
    public String changedByLogin;

    @Column(length = 1000)
    public String comment;

    @Column(name = "changed_at", nullable = false)
    public Instant changedAt;
}
