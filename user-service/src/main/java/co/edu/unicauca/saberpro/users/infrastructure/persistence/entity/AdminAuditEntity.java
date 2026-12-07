package co.edu.unicauca.saberpro.users.infrastructure.persistence.entity;

import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_admin_audit")
public class AdminAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "target_user_id", nullable = false)
    public UUID targetUserId;

    @Column(name = "actor_user_id", nullable = false)
    public UUID actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public AdminAction.Type action;

    @Column(name = "old_value", length = 50)
    public String oldValue;

    @Column(name = "new_value", length = 50)
    public String newValue;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;
}
