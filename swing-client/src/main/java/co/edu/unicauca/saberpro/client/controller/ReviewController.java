package co.edu.unicauca.saberpro.client.controller;

import co.edu.unicauca.saberpro.client.infra.ApiClient;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.observer.Subject;
import com.fasterxml.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Revisión por pares (HU05) contra el review-service, siempre pasando por el gateway.
 * Igual que los otros controladores es un Subject: cuando una ronda cambia se avisa a las
 * vistas para que recarguen.
 */
public class ReviewController extends Subject {

    public static final String REVIEWS_CHANGED = "REVIEWS_CHANGED";

    private final ApiClient api;

    public ReviewController(ApiClient api) {
        this.api = api;
    }

    /** Rondas por estado; con {@code null} trae todas (solo administrador). */
    public List<Dtos.ReviewSummary> byStatus(String status) {
        Map<String, Object> q = new HashMap<>();
        q.put("status", status);
        return api.get("/api/reviews", q, new TypeReference<List<Dtos.ReviewSummary>>() { });
    }

    /** Lo que el revisor autenticado tiene pendiente por evaluar. */
    public List<Dtos.ReviewSummary> mine() {
        return api.get("/api/reviews/mine", null, new TypeReference<List<Dtos.ReviewSummary>>() { });
    }

    public Dtos.ReviewDetail get(UUID id) {
        return api.get("/api/reviews/" + id, null, Dtos.ReviewDetail.class);
    }

    public Dtos.ReviewDetail assign(UUID id, List<Dtos.ReviewerRef> reviewers) {
        Dtos.ReviewDetail d = api.post("/api/reviews/" + id + "/assignments", new Dtos.AssignRequest(reviewers),
                Dtos.ReviewDetail.class);
        notifyObservers(REVIEWS_CHANGED, d);
        return d;
    }

    public Dtos.EvaluationForm form(UUID id) {
        return api.get("/api/reviews/" + id + "/form", null, Dtos.EvaluationForm.class);
    }

    public Dtos.ReviewDetail evaluate(UUID id, Dtos.EvaluationRequest req) {
        Dtos.ReviewDetail d = api.post("/api/reviews/" + id + "/evaluations", req, Dtos.ReviewDetail.class);
        notifyObservers(REVIEWS_CHANGED, d);
        return d;
    }

    /** Solo cuando la ronda quedó sin consenso (PENDIENTE_DECISION). */
    public Dtos.ReviewDetail decide(UUID id, boolean approve, String reason) {
        Dtos.ReviewDetail d = api.post("/api/reviews/" + id + "/decision", new Dtos.DecisionRequest(approve, reason),
                Dtos.ReviewDetail.class);
        notifyObservers(REVIEWS_CHANGED, d);
        return d;
    }

    public List<Dtos.RoundHistory> history(UUID questionId) {
        return api.get("/api/reviews/questions/" + questionId + "/history", null,
                new TypeReference<List<Dtos.RoundHistory>>() { });
    }

    /** Revisores activos para el diálogo de asignación. */
    public List<Dtos.User> reviewers() {
        Map<String, Object> q = new HashMap<>();
        q.put("role", "REVISOR");
        q.put("status", "ACTIVO");
        q.put("size", 100);
        return api.get("/api/users", q, new TypeReference<Dtos.Page<Dtos.User>>() { }).content();
    }
}
