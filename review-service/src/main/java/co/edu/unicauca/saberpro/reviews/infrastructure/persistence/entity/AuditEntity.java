package co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "review_audit")
public class AuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "review_id", nullable = false)
    public UUID reviewId;

    @Column(nullable = false, length = 20)
    public String action;

    @Column(name = "actor_login", nullable = false, length = 50)
    public String actorLogin;

    @Column(length = 1000)
    public String detail;

    @Column(name = "at", nullable = false)
    public Instant at;
}
