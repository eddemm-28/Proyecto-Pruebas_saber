package co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity;

import co.edu.unicauca.saberpro.questions.domain.model.Difficulty;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionType;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Fila de {@code questions}. Solo datos: la lógica está en el agregado del dominio. */
@Entity
@Table(name = "questions")
public class QuestionEntity {

    @Id
    public UUID id;

    @Column(nullable = false, unique = true, length = 20)
    public String code;

    @Column(nullable = false, length = 150)
    public String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 20)
    public QuestionType type;

    @Column(nullable = false, columnDefinition = "text")
    public String context;

    @Column(nullable = false, columnDefinition = "text")
    public String statement;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "question_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderBy("label ASC")
    public List<QuestionOptionEmbeddable> options = new ArrayList<>();

    @Column(name = "correct_option", nullable = false, length = 1)
    @JdbcTypeCode(SqlTypes.CHAR)
    public String correctOption;

    @Column(nullable = false, columnDefinition = "text")
    public String justification;

    @Column(nullable = false, columnDefinition = "text")
    public String bibliography;

    @Column(nullable = false, length = 100)
    public String competence;

    @Column(nullable = false, length = 100)
    public String topic;

    @Column(nullable = false, length = 100)
    public String subtopic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    public Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 20)
    public QuestionStatus status;

    @Column(name = "author_id", nullable = false)
    public UUID authorId;

    @Column(name = "author_login", nullable = false, length = 50)
    public String authorLogin;

    @Column(name = "plugin_id", nullable = false, length = 40)
    public String pluginId;

    @Column(name = "media_url", length = 500)
    public String mediaUrl;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    @Column(name = "published_at")
    public Instant publishedAt;

    @Column(name = "archived_at")
    public Instant archivedAt;

    @Version
    public Long version;
}
