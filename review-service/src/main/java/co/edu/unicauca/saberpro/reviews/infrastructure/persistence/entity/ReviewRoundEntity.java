package co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "review_rounds")
public class ReviewRoundEntity {

    @Id
    public UUID id;

    @Column(name = "question_id", nullable = false)
    public UUID questionId;

    @Column(name = "question_code", nullable = false, length = 20)
    public String questionCode;

    @Column(name = "author_id", nullable = false)
    public UUID authorId;

    @Column(nullable = false)
    public int round;

    @Column(nullable = false, length = 25)
    public String status;

    /** Copia de la pregunta (QuestionSnapshot) en JSON. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "question_snapshot", nullable = false, columnDefinition = "jsonb")
    public String questionSnapshot;

    @Column(name = "assigned_by", length = 50)
    public String assignedBy;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "started_at")
    public Instant startedAt;

    @Column(length = 20)
    public String outcome;

    @Column(name = "decision_reason", length = 2000)
    public String decisionReason;

    @Column(name = "decision_rule", length = 30)
    public String decisionRule;

    @Column(name = "average_score")
    public Double averageScore;

    @Column(name = "decided_by", length = 50)
    public String decidedBy;

    @Column(name = "decided_at")
    public Instant decidedAt;

    @Version
    public Long version;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "review_id", nullable = false)
    @OrderBy("id ASC")
    public List<AssignmentEntity> assignments = new ArrayList<>();
}
