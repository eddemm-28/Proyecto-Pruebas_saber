package co.edu.unicauca.saberpro.reviews;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventPublisher;
import co.edu.unicauca.saberpro.events.payload.PreguntaEnviadaARevisionEvent;
import co.edu.unicauca.saberpro.reviews.infrastructure.messaging.OutboxRelay;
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
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integración con PostgreSQL y RabbitMQ reales: llega PreguntaEnviadaARevision, el admin asigna,
 * dos revisores evalúan y RevisionCompletada sale por el outbox.
 */
@SpringBootTest(properties = {"outbox.relay-interval-ms=600000", "outbox.relay-initial-delay-ms=600000"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = "security.jwt.jwk-set-uri=http://localhost:1/certs")
class ReviewServiceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3-management");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EventPublisher events;
    @Autowired OutboxRelay relay;
    @Autowired AmqpAdmin amqpAdmin;
    @Autowired RabbitTemplate rabbitTemplate;

    private final UUID adminId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID anaId = UUID.randomUUID();
    private final UUID luisId = UUID.randomUUID();

    @Test
    void rondaCompletaPorEventosYRest() throws Exception {
        Queue probe = new Queue("it.review-completed.probe", false, false, true);
        amqpAdmin.declareQueue(probe);
        amqpAdmin.declareBinding(BindingBuilder.bind(probe).to(new TopicExchange(EventTopology.EXCHANGE))
                .with(EventTopology.RK_REVIEW_COMPLETED));
        // hace las veces de la cola del question-service: sin ella el broker devuelve RevisionIniciada
        Queue started = new Queue("it.review-started.probe", false, false, true);
        amqpAdmin.declareQueue(started);
        amqpAdmin.declareBinding(BindingBuilder.bind(started).to(new TopicExchange(EventTopology.EXCHANGE))
                .with(EventTopology.RK_REVIEW_STARTED));

        UUID questionId = UUID.randomUUID();
        events.publish(EventTopology.RK_QUESTION_SUBMITTED, EventEnvelope.of(UUID.randomUUID(),
                EventTypes.PREGUNTA_ENVIADA_A_REVISION, "question-service", "it-1",
                new PreguntaEnviadaARevisionEvent(questionId, "Q-2026-000099", 2, authorId, "autor1", "Patrón State",
                        "MULTIPLE_CHOICE", "Contexto", "¿Qué patrón?",
                        List.of(new PreguntaEnviadaARevisionEvent.OptionPayload("A", "Singleton"),
                                new PreguntaEnviadaARevisionEvent.OptionPayload("B", "State"),
                                new PreguntaEnviadaARevisionEvent.OptionPayload("C", "Adapter"),
                                new PreguntaEnviadaARevisionEvent.OptionPayload("D", "Facade")),
                        "B", "Justificación", "Diseño", "Patrones", "Comportamiento", "MEDIA", Instant.now())));

        String[] reviewId = new String[1];
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            String body = mvc.perform(as(get("/api/reviews"), adminId, "admin", "ADMINISTRADOR"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            JsonNode list = json.readTree(body);
            assertEquals(1, list.size());
            reviewId[0] = list.get(0).get("id").asText();
        });
        String id = reviewId[0];

        // el autor no puede quedar como revisor
        mvc.perform(as(post("/api/reviews/" + id + "/assignments"), adminId, "admin", "ADMINISTRADOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody(Map.of("id", anaId, "login", "ana"), Map.of("id", authorId, "login", "autor1"))))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(as(post("/api/reviews/" + id + "/assignments"), adminId, "admin", "ADMINISTRADOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody(Map.of("id", anaId, "login", "ana"), Map.of("id", luisId, "login", "luis"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("EN_CURSO"));

        String form = mvc.perform(as(get("/api/reviews/" + id + "/form"), anaId, "ana", "REVISOR"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        StringBuilder scores = new StringBuilder("{");
        for (JsonNode c : json.readTree(form).get("criteria")) {
            scores.append(scores.length() > 1 ? "," : "").append('"').append(c.get("code").asText()).append("\":5");
        }
        scores.append('}');
        String evaluation = "{\"scores\":" + scores + ",\"verdict\":\"APRUEBA\",\"observations\":[]}";

        mvc.perform(as(post("/api/reviews/" + id + "/evaluations"), anaId, "ana", "REVISOR")
                .contentType(MediaType.APPLICATION_JSON).content(evaluation)).andExpect(status().isOk());
        mvc.perform(as(post("/api/reviews/" + id + "/evaluations"), luisId, "luis", "REVISOR")
                        .contentType(MediaType.APPLICATION_JSON).content(evaluation))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("APROBADA"))
                .andExpect(jsonPath("$.decision.rule").value("PUNTAJE_Y_MAYORIA"));

        // RevisionIniciada + RevisionCompletada
        assertEquals(2, relay.relayPending());
        Message msg = rabbitTemplate.receive(probe.getName(), 5000);
        assertNotNull(msg, "RevisionCompletada debe llegar a RabbitMQ");
        JsonNode event = json.readTree(new String(msg.getBody(), StandardCharsets.UTF_8));
        assertEquals("RevisionCompletada", event.get("eventType").asText());
        assertEquals("APROBADA", event.get("payload").get("decision").asText());

        // historial visto por el autor: a ciegas
        mvc.perform(as(get("/api/reviews/questions/" + questionId + "/history"), authorId, "autor1", "AUTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evaluations[0].reviewer").value("Revisor 1"));

        mvc.perform(as(get("/api/reviews/" + id + "/audit"), adminId, "admin", "ADMINISTRADOR"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    private String assignBody(Map<String, Object> a, Map<String, Object> b) throws Exception {
        return json.writeValueAsString(Map.of("reviewers", List.of(a, b)));
    }

    private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder req, UUID id, String login, String role) {
        return req.with(jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", login)
                        .claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
