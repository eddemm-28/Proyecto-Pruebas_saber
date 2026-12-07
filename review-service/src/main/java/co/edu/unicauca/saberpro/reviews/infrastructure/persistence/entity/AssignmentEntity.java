package co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** Un revisor asignado y, cuando responde, su evaluación. */
@Entity
@Table(name = "review_assignments")
public class AssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "reviewer_id", nullable = false)
    public UUID reviewerId;

    @Column(name = "reviewer_login", nullable = false, length = 50)
    public String reviewerLogin;

    @Column(name = "assigned_at", nullable = false)
    public Instant assignedAt;

    @Column(length = 10)
    public String verdict;

    /** Puntaje por criterio, en JSON: {"CLARIDAD_ENUNCIADO": 4, ...}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    public String scores;

    /** Observaciones (RF-18) en JSON. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    public String observations;

    @Column(name = "average_score")
    public Double averageScore;

    @Column(name = "submitted_at")
    public Instant submittedAt;
}
