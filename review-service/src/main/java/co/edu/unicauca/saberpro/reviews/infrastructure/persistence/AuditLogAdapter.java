package co.edu.unicauca.saberpro.reviews.infrastructure.persistence;

import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewAuditLog;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.AuditEntity;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository.AuditJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Guarda la bitácora en review_audit y además la escribe en el log "security.audit". */
@Component
public class AuditLogAdapter implements ReviewAuditLog {

    private static final Logger log = LoggerFactory.getLogger("security.audit");

    private final AuditJpaRepository jpa;

    public AuditLogAdapter(AuditJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void record(AuditEntry entry) {
        AuditEntity e = new AuditEntity();
        e.reviewId = entry.reviewId();
        e.action = entry.action();
        e.actorLogin = entry.actorLogin();
        e.detail = entry.detail() != null && entry.detail().length() > 1000 ? entry.detail().substring(0, 1000) : entry.detail();
        e.at = entry.at();
        jpa.save(e);
        log.info("review={} accion={} usuario={} {}", entry.reviewId(), entry.action(), entry.actorLogin(), e.detail);
    }

    @Override
    public List<AuditEntry> entriesOf(UUID reviewId) {
        return jpa.findByReviewIdOrderByAtAscIdAsc(reviewId).stream()
                .map(e -> new AuditEntry(e.reviewId, e.action, e.actorLogin, e.detail, e.at))
                .toList();
    }
}
