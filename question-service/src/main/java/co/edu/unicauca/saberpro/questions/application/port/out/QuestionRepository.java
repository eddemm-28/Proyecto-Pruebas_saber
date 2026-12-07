package co.edu.unicauca.saberpro.questions.application.port.out;

import co.edu.unicauca.saberpro.questions.application.dto.PageQuery;
import co.edu.unicauca.saberpro.questions.application.dto.PageResult;
import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestionRepository {

    /** Guarda y devuelve la pregunta con la versión que quedó en la base de datos. */
    Question save(Question question);

    Optional<Question> findById(UUID id);

    PageResult<Question> search(QuestionFilter filter, PageQuery page);

    long nextCodeNumber();

    Map<QuestionStatus, Long> countByStatus();
}
