package co.edu.unicauca.saberpro.questions;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventPublisher;
import co.edu.unicauca.saberpro.events.payload.RevisionCompletadaEvent;
import co.edu.unicauca.saberpro.events.payload.RevisionIniciadaEvent;
import co.edu.unicauca.saberpro.questions.infrastructure.messaging.OutboxRelay;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integración real con PostgreSQL y RabbitMQ. Recorre el ciclo de vida completo: la revisión
 * llega como eventos del review-service por RabbitMQ y {@code PreguntaPublicada} sale por el
 * outbox hasta una cola.
 */
@SpringBootTest(properties = {"outbox.relay-interval-ms=600000", "outbox.relay-initial-delay-ms=600000"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = "security.jwt.jwk-set-uri=http://localhost:1/certs")
class QuestionServiceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired OutboxRelay relay;
    @Autowired OutboxEventRepository outbox;
    @Autowired AmqpAdmin amqpAdmin;
    @Autowired RabbitTemplate rabbitTemplate;
    @Autowired EventPublisher events;

    private final UUID autorId = UUID.randomUUID();
    private final UUID revisorId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    @Test
    void cicloDeVidaCompletoPublicaEvento() throws Exception {
        Queue probe = new Queue("it.question-published.probe", false, false, true);
        amqpAdmin.declareQueue(probe);
        amqpAdmin.declareBinding(BindingBuilder.bind(probe).to(new TopicExchange(EventTopology.EXCHANGE))
                .with(EventTopology.RK_QUESTION_PUBLISHED));
        // hace las veces de la cola del review-service
        Queue submitted = new Queue("it.question-submitted.probe", false, false, true);
        amqpAdmin.declareQueue(submitted);
        amqpAdmin.declareBinding(BindingBuilder.bind(submitted).to(new TopicExchange(EventTopology.EXCHANGE))
                .with(EventTopology.RK_QUESTION_SUBMITTED));

        String body = json.writeValueAsString(TestQuestions.valid());
        String created = mvc.perform(as(post("/api/questions"), autorId, "autor1", "AUTOR")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("BORRADOR"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(created).get("id").asText();

        // Edición en borrador con historial (RF-06, RF-29)
        String edited = body.replace("Facade", "Observer");
        mvc.perform(as(put("/api/questions/" + id), autorId, "autor1", "AUTOR")
                        .contentType(MediaType.APPLICATION_JSON).content(edited))
                .andExpect(status().isOk());
        mvc.perform(as(get("/api/questions/" + id + "/history"), autorId, "autor1", "AUTOR"))
                .andExpect(jsonPath("$[0].field").value("optionD"));

        mvc.perform(as(post("/api/questions/" + id + "/submit"), autorId, "autor1", "AUTOR")).andExpect(status().isOk());
        // Ya no es editable
        mvc.perform(as(put("/api/questions/" + id), autorId, "autor1", "AUTOR")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        // Desde el Corte 3 el revisor no cambia el estado por REST: lo hace el review-service
        mvc.perform(as(post("/api/questions/" + id + "/start-review"), revisorId, "rev1", "REVISOR")).andExpect(status().isForbidden());

        UUID questionId = UUID.fromString(id);
        UUID reviewId = UUID.randomUUID();
        events.publish(EventTopology.RK_REVIEW_STARTED, EventEnvelope.of(UUID.randomUUID(), EventTypes.REVISION_INICIADA,
                "review-service", "it", new RevisionIniciadaEvent(reviewId, questionId, 1, List.of("rev1", "rev2"), "admin", Instant.now())));
        waitForState(id, "EN_REVISION");
        events.publish(EventTopology.RK_REVIEW_COMPLETED, EventEnvelope.of(UUID.randomUUID(), EventTypes.REVISION_COMPLETADA,
                "review-service", "it", new RevisionCompletadaEvent(reviewId, questionId, 1, RevisionCompletadaEvent.APROBADA,
                        "Cumple el formato", 4.5, "regla de mayoría", Instant.now())));
        waitForState(id, "APROBADA");
        // Un revisor no puede publicar
        mvc.perform(as(post("/api/questions/" + id + "/publish"), revisorId, "rev1", "REVISOR")).andExpect(status().isForbidden());
        mvc.perform(as(post("/api/questions/" + id + "/publish"), adminId, "admin", "ADMINISTRADOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("PUBLICADA"));

        // PreguntaEnviadaARevision + PreguntaPublicada
        assertEquals(2, outbox.countByPublishedAtIsNull());
        assertEquals(2, relay.relayPending());
        assertEquals(0, outbox.countByPublishedAtIsNull());

        Message msg = rabbitTemplate.receive(probe.getName(), 5000);
        assertNotNull(msg, "PreguntaPublicada debe llegar a RabbitMQ");
        JsonNode event = json.readTree(new String(msg.getBody(), StandardCharsets.UTF_8));
        assertEquals("PreguntaPublicada", event.get("eventType").asText());
        assertEquals(id, event.get("payload").get("questionId").asText());
        assertEquals("Observer", event.get("payload").get("options").get(3).get("text").asText());

        mvc.perform(as(get("/api/questions/" + id + "/state-audit"), adminId, "admin", "ADMINISTRADOR"))
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void validacionDevuelve422ConErrores() throws Exception {
        mvc.perform(as(post("/api/questions"), autorId, "autor1", "AUTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"options\":[\"a\",\"b\"]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors").isArray());
    }

    private void waitForState(String id, String expected) throws Exception {
        String last = null;
        for (int i = 0; i < 50; i++) {
            String body = mvc.perform(as(get("/api/questions/" + id), adminId, "admin", "ADMINISTRADOR"))
                    .andReturn().getResponse().getContentAsString();
            last = json.readTree(body).get("state").asText();
            if (expected.equals(last)) {
                return;
            }
            Thread.sleep(200);
        }
        assertEquals(expected, last, "la pregunta no cambió de estado con el evento");
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder req, UUID id, String login, String role) {
        return req.with(jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", login).claim("realm_access", java.util.Map.of("roles", List.of(role))))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
