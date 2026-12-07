package co.edu.unicauca.saberpro.questions.infrastructure.config;

import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.rabbit.CommonRabbitConfiguration;
import co.edu.unicauca.saberpro.questions.application.port.in.QuestionUseCases;
import co.edu.unicauca.saberpro.questions.application.port.in.ReviewOutcomeSync;
import co.edu.unicauca.saberpro.questions.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionAuditLog;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionEventPublisher;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionRepository;
import co.edu.unicauca.saberpro.questions.application.service.QuestionService;
import co.edu.unicauca.saberpro.questions.application.service.ReviewOutcomeService;
import co.edu.unicauca.saberpro.questions.domain.validation.QuestionValidator;
import co.edu.unicauca.saberpro.questions.plugin.api.QuestionPlugin;
import co.edu.unicauca.saberpro.questions.plugin.registry.QuestionPluginRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Declarables;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Composición del hexágono del question-service: aquí se conectan los puertos con sus
 * adaptadores. Dominio y aplicación no llevan anotaciones de Spring.
 */
@Configuration
public class QuestionBeans {

    private static final Logger log = LoggerFactory.getLogger(QuestionBeans.class);

    /**
     * A21: el registro de plugins se arma una sola vez al arrancar. Si no carga ninguno, el
     * contexto falla y el contenedor no queda "sano" a medias.
     */
    @Bean
    QuestionPluginRegistry questionPluginRegistry() {
        QuestionPluginRegistry registry = QuestionPluginRegistry.load(
                QuestionPluginRegistry.DEFAULT_RESOURCE, QuestionBeans.class.getClassLoader());
        log.info("Plugins cargados: {}", registry.all().stream().map(QuestionPlugin::id).toList());
        if (!registry.loadErrors().isEmpty()) {
            log.warn("Plugins con error de carga: {}", registry.loadErrors());
        }
        return registry;
    }

    @Bean
    QuestionValidator questionValidator() {
        return new QuestionValidator();
    }

    @Bean
    QuestionService questionService(QuestionRepository questions, QuestionAuditLog audit, QuestionEventPublisher events,
                                    QuestionValidator validator, QuestionPluginRegistry plugins) {
        return new QuestionService(questions, audit, events, validator, plugins);
    }

    /** QuestionService también implementa el puerto; los adaptadores deben recibir la versión transaccional. */
    @Bean
    @Primary
    QuestionUseCases questionUseCases(QuestionService service, PlatformTransactionManager tx) {
        return TransactionalPorts.wrap(QuestionUseCases.class, service, tx);
    }

    @Bean
    ReviewOutcomeSync reviewOutcomeSync(QuestionService service, ProcessedEventStore processed,
                                        PlatformTransactionManager tx) {
        return TransactionalPorts.wrap(ReviewOutcomeSync.class, new ReviewOutcomeService(service, processed), tx);
    }

    /** Colas propias: el consumidor declara las colas de lo que escucha. */
    @Bean
    Declarables reviewStartedQueue() {
        return CommonRabbitConfiguration.durableQueueWithDeadLetter(
                EventTopology.Q_QUESTIONS_REVIEW_STARTED, EventTopology.RK_REVIEW_STARTED);
    }

    @Bean
    Declarables reviewCompletedQueue() {
        return CommonRabbitConfiguration.durableQueueWithDeadLetter(
                EventTopology.Q_QUESTIONS_REVIEW_COMPLETED, EventTopology.RK_REVIEW_COMPLETED);
    }
}
