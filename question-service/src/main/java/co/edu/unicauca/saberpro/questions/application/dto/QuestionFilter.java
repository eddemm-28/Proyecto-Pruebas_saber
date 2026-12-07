package co.edu.unicauca.saberpro.questions.application.dto;

import co.edu.unicauca.saberpro.questions.domain.model.Difficulty;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionType;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;

import java.util.UUID;

/** RF-07: filtros combinables. Cómo se traducen a SQL es problema del adaptador de persistencia. */
public record QuestionFilter(
        QuestionStatus state,
        String competence,
        String topic,
        String subtopic,
        Difficulty difficulty,
        QuestionType type,
        UUID authorId,
        String text) {

    public static QuestionFilter empty() {
        return new QuestionFilter(null, null, null, null, null, null, null, null);
    }

    public QuestionFilter withAuthor(UUID author) {
        return new QuestionFilter(state, competence, topic, subtopic, difficulty, type, author, text);
    }
}
