package co.edu.unicauca.saberpro.users.infrastructure.persistence.entity;

import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt.FailureReason;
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
@Table(name = "login_audit")
public class LoginAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "user_id")
    public UUID userId;

    @Column(name = "login_attempted", nullable = false, length = 100)
    public String loginAttempted;

    @Column(nullable = false)
    public boolean success;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_reason", length = 30)
    public FailureReason failureReason;

    @Column(name = "ip_address", length = 64)
    public String ipAddress;

    @Column(name = "client_agent", length = 255)
    public String clientAgent;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;
}
