package co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

/** Fila de {@code question_options}. */
@Embeddable
public class QuestionOptionEmbeddable {

    @Column(name = "label", length = 1, nullable = false)
    @JdbcTypeCode(SqlTypes.CHAR)
    public String label;

    @Column(name = "text", nullable = false, columnDefinition = "text")
    public String text;

    protected QuestionOptionEmbeddable() {
    }

    public QuestionOptionEmbeddable(String label, String text) {
        this.label = label;
        this.text = text;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof QuestionOptionEmbeddable other && Objects.equals(label, other.label)
                && Objects.equals(text, other.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, text);
    }
}
