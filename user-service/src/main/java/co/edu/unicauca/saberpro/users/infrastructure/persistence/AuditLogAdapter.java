package co.edu.unicauca.saberpro.users.infrastructure.persistence;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.port.out.AuditLog;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.AdminAuditEntity;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.LoginAuditEntity;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.repository.AdminAuditJpaRepository;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.repository.LoginAuditJpaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class AuditLogAdapter implements AuditLog {

    private final LoginAuditJpaRepository logins;
    private final AdminAuditJpaRepository adminActions;

    public AuditLogAdapter(LoginAuditJpaRepository logins, AdminAuditJpaRepository adminActions) {
        this.logins = logins;
        this.adminActions = adminActions;
    }

    /** Transaccion propia: si el login falla y se hace rollback, el intento igual queda guardado. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLogin(LoginAttempt a) {
        LoginAuditEntity e = new LoginAuditEntity();
        e.userId = a.userId();
        e.loginAttempted = a.login();
        e.success = a.success();
        e.failureReason = a.failureReason();
        e.ipAddress = a.ipAddress();
        e.clientAgent = a.clientAgent();
        e.occurredAt = a.occurredAt();
        logins.save(e);
    }

    @Override
    public void recordAdminAction(AdminAction a) {
        AdminAuditEntity e = new AdminAuditEntity();
        e.targetUserId = a.targetUserId();
        e.actorUserId = a.actorUserId();
        e.action = a.type();
        e.oldValue = a.oldValue();
        e.newValue = a.newValue();
        e.occurredAt = a.occurredAt();
        adminActions.save(e);
    }

    @Override
    public List<AdminAction> adminHistory(UUID targetUserId) {
        return adminActions.findByTargetUserIdOrderByOccurredAtDesc(targetUserId).stream()
                .map(e -> new AdminAction(e.id, e.targetUserId, e.actorUserId, e.action, e.oldValue, e.newValue, e.occurredAt))
                .toList();
    }

    @Override
    public PageResult<LoginAttempt> searchLogins(LoginAuditSearch c, PageQuery page) {
        Specification<LoginAuditEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (c.login() != null && !c.login().isBlank()) {
                p.add(cb.like(cb.lower(root.get("loginAttempted")), "%" + c.login().toLowerCase().trim() + "%"));
            }
            if (c.success() != null) p.add(cb.equal(root.get("success"), c.success()));
            if (c.from() != null) p.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), c.from()));
            if (c.to() != null) p.add(cb.lessThanOrEqualTo(root.get("occurredAt"), c.to()));
            return cb.and(p.toArray(Predicate[]::new));
        };
        Page<LoginAuditEntity> r = logins.findAll(spec,
                PageRequest.of(page.page(), page.size(), Sort.by(Sort.Direction.DESC, "occurredAt")));
        return new PageResult<>(r.getContent().stream()
                .map(e -> new LoginAttempt(e.id, e.userId, e.loginAttempted, e.success, e.failureReason,
                        e.ipAddress, e.clientAgent, e.occurredAt)).toList(),
                r.getNumber(), r.getSize(), r.getTotalElements(), r.getTotalPages());
    }
}
