package co.edu.unicauca.saberpro.users.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Perfil del usuario dentro de la aplicacion. Desde el Corte 3 la contrasena ya no vive aqui:
 * la guarda el proveedor de identidad (Keycloak). El id es el mismo "sub" del token.
 */
public class UserAccount {

    private final UUID id;
    private final String login;
    private final String fullName;
    private final String email;
    private Role role;
    private UserStatus status;
    private final Instant createdAt;
    private Instant updatedAt;
    private final long version;

    private UserAccount(UUID id, String login, String fullName, String email, Role role, UserStatus status,
                        Instant createdAt, Instant updatedAt, long version) {
        this.id = Objects.requireNonNull(id);
        this.login = Objects.requireNonNull(login).trim();
        this.fullName = Objects.requireNonNull(fullName).trim();
        this.email = Objects.requireNonNull(email).trim().toLowerCase();
        this.role = Objects.requireNonNull(role);
        this.status = Objects.requireNonNull(status);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public static UserAccount create(UUID id, String login, String fullName, String email, Role role) {
        Instant now = Instant.now();
        return new UserAccount(id, login, fullName, email, role, UserStatus.ACTIVO, now, now, 0);
    }

    /** Reconstruye la cuenta desde la base de datos. */
    public static UserAccount restore(UUID id, String login, String fullName, String email, Role role,
                                      UserStatus status, Instant createdAt, Instant updatedAt, long version) {
        return new UserAccount(id, login, fullName, email, role, status, createdAt, updatedAt, version);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVO;
    }

    public boolean isActiveAdmin() {
        return role == Role.ADMINISTRADOR && isActive();
    }

    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole);
        this.updatedAt = Instant.now();
    }

    public void changeStatus(UserStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus);
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getLogin() { return login; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
