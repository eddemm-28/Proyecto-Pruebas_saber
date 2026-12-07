package co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** RF-29: un registro por campo modificado. */
@Entity
@Table(name = "question_change_history")
public class ChangeHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "question_id", nullable = false)
    public UUID questionId;

    @Column(name = "changed_by", nullable = false)
    public UUID changedBy;

    @Column(name = "changed_by_login", nullable = false, length = 50)
    public String changedByLogin;

    @Column(name = "field_name", nullable = false, length = 40)
    public String fieldName;

    @Column(name = "old_value", columnDefinition = "text")
    public String oldValue;

    @Column(name = "new_value", columnDefinition = "text")
    public String newValue;

    @Column(name = "changed_at", nullable = false)
    public Instant changedAt;
}
