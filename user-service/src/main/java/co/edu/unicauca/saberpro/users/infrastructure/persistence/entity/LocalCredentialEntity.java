package co.edu.unicauca.saberpro.users.infrastructure.persistence.entity;

import co.edu.unicauca.saberpro.users.domain.model.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Solo la usa el proveedor de identidad local (despliegue pequeno). Con Keycloak queda vacia. */
@Entity
@Table(name = "local_credentials")
public class LocalCredentialEntity {

    @Id
    @Column(name = "user_id")
    public UUID userId;

    @Column(nullable = false, unique = true, length = 50)
    public String login;

    @Column(name = "full_name", length = 120)
    public String fullName;

    @Column(name = "password_hash", nullable = false, length = 100)
    public String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public Role role;

    @Column(nullable = false)
    public boolean enabled;
}
