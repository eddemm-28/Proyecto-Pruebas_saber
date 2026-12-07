package co.edu.unicauca.saberpro.users.infrastructure.web.dto;

import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** DTOs REST del user-service. */
public final class UserDtos {

    private UserDtos() {
    }

    public record RegisterRequest(@NotBlank String login, @NotBlank String fullName,
                                  @NotBlank String email, @NotBlank String password) {
    }

    public record LoginRequest(@NotBlank String login, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record LoginResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
                                Instant expiresAt, UserResponse user) {
    }

    public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
                                Instant expiresAt) {
    }

    public record UserResponse(UUID id, String login, String fullName, String email, Role role, String roleName,
                               UserStatus status, Instant createdAt) {
        public static UserResponse from(UserAccount u) {
            return new UserResponse(u.getId(), u.getLogin(), u.getFullName(), u.getEmail(), u.getRole(),
                    u.getRole().displayName(), u.getStatus(), u.getCreatedAt());
        }
    }

    public record ChangeStatusRequest(@NotNull UserStatus status) {
    }

    public record ChangeRoleRequest(@NotNull Role role) {
    }

    public record LoginAuditResponse(Long id, UUID userId, String login, boolean success, String failureReason,
                                     String ipAddress, String clientAgent, Instant occurredAt) {
        public static LoginAuditResponse from(LoginAttempt a) {
            return new LoginAuditResponse(a.id(), a.userId(), a.login(), a.success(),
                    a.failureReason() == null ? null : a.failureReason().name(),
                    a.ipAddress(), a.clientAgent(), a.occurredAt());
        }
    }

    public record AdminAuditResponse(Long id, UUID targetUserId, UUID actorUserId, String action,
                                     String oldValue, String newValue, Instant occurredAt) {
        public static AdminAuditResponse from(AdminAction a) {
            return new AdminAuditResponse(a.id(), a.targetUserId(), a.actorUserId(), a.type().name(),
                    a.oldValue(), a.newValue(), a.occurredAt());
        }
    }

    /** Formato de pagina estable para el cliente Swing. */
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <E, T> PageResponse<T> of(PageResult<E> page, Function<E, T> mapper) {
            return new PageResponse<>(page.content().stream().map(mapper).toList(), page.page(),
                    page.size(), page.totalElements(), page.totalPages());
        }
    }
}
