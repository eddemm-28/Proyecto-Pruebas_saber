package co.edu.unicauca.saberpro.questions.application.port.in;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.dto.ChangeRecord;
import co.edu.unicauca.saberpro.questions.application.dto.PageQuery;
import co.edu.unicauca.saberpro.questions.application.dto.PageResult;
import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.application.dto.TransitionRecord;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.model.QuestionContent;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionAction;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.plugin.api.PluginRequest;
import co.edu.unicauca.saberpro.questions.plugin.api.QuestionPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Puerto de entrada del banco de preguntas (lo usan los controladores REST). */
public interface QuestionUseCases {

    Question create(QuestionContent content, Actor actor);

    Question generateWithPlugin(String pluginId, PluginRequest request, Actor actor);

    Question update(UUID id, QuestionContent content, Long expectedVersion, Actor actor);

    Question transition(UUID id, QuestionAction action, String comment, Actor actor, String correlationId);

    Question get(UUID id, Actor actor);

    PageResult<Question> search(QuestionFilter filter, boolean onlyMine, Actor actor, PageQuery page);

    List<ChangeRecord> history(UUID id, Actor actor);

    List<TransitionRecord> stateAudit(UUID id, Actor actor);

    Map<QuestionStatus, Long> countByState();

    List<QuestionPlugin> plugins();
}
