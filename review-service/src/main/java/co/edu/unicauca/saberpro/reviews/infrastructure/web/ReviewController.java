package co.edu.unicauca.saberpro.reviews.infrastructure.web;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.port.in.ReviewUseCases;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.AssignRequest;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.AuditView;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.DecisionRequest;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.EvaluationRequest;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.FormView;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.ReviewDetail;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.ReviewSummary;
import co.edu.unicauca.saberpro.reviews.infrastructure.web.dto.ReviewDtos.RoundHistory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** API de la revisión por pares (HU05). */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private static final String CORRELATION = "X-Correlation-Id";

    private final ReviewUseCases reviews;

    public ReviewController(ReviewUseCases reviews) {
        this.reviews = reviews;
    }

    /** Bandeja del administrador. Sin parámetro devuelve las pendientes de asignación. */
    @GetMapping
    public List<ReviewSummary> byStatus(@RequestParam(required = false) ReviewStatus status, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return reviews.byStatus(status, actor).stream().map(r -> ReviewSummary.from(r, actor)).toList();
    }

    /** Bandeja del revisor. */
    @GetMapping("/mine")
    public List<ReviewSummary> mine(Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return reviews.myPending(actor).stream().map(r -> ReviewSummary.from(r, actor)).toList();
    }

    @GetMapping("/{id}")
    public ReviewDetail get(@PathVariable UUID id, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return ReviewDetail.from(reviews.get(id, actor), actor);
    }

    /** RF-16. */
    @PostMapping("/{id}/assignments")
    public ReviewDetail assign(@PathVariable UUID id, @RequestBody AssignRequest req,
                               @RequestHeader(value = CORRELATION, required = false) String cid, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return ReviewDetail.from(reviews.assign(id, req.toReviewers(), actor, cid), actor);
    }

    /** RF-17. */
    @GetMapping("/{id}/form")
    public FormView form(@PathVariable UUID id, Authentication auth) {
        return FormView.from(reviews.form(id, CurrentUser.from(auth)));
    }

    @GetMapping("/forms/{questionType}")
    public FormView formForType(@PathVariable String questionType) {
        return FormView.from(reviews.formForType(questionType.toUpperCase()));
    }

    /** RF-17 y RF-18. */
    @PostMapping("/{id}/evaluations")
    public ReviewDetail evaluate(@PathVariable UUID id, @RequestBody EvaluationRequest req,
                                 @RequestHeader(value = CORRELATION, required = false) String cid, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return ReviewDetail.from(reviews.submitEvaluation(id, req.toInput(), actor, cid), actor);
    }

    /** RF-20: decisión del administrador cuando las reglas no alcanzan. */
    @PostMapping("/{id}/decision")
    public ReviewDetail decide(@PathVariable UUID id, @RequestBody DecisionRequest req,
                               @RequestHeader(value = CORRELATION, required = false) String cid, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return ReviewDetail.from(reviews.decide(id, req.approve(), req.reason(), actor, cid), actor);
    }

    /** RF-19. */
    @GetMapping("/questions/{questionId}/history")
    public List<RoundHistory> history(@PathVariable UUID questionId, Authentication auth) {
        Actor actor = CurrentUser.from(auth);
        return reviews.history(questionId, actor).stream().map(r -> RoundHistory.from(r, actor)).toList();
    }

    @GetMapping("/{id}/audit")
    public List<AuditView> audit(@PathVariable UUID id, Authentication auth) {
        return reviews.auditTrail(id, CurrentUser.from(auth)).stream().map(AuditView::from).toList();
    }
}
