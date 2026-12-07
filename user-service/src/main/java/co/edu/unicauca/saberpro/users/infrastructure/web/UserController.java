package co.edu.unicauca.saberpro.users.infrastructure.web;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.application.port.in.UserAdminUseCases;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.AdminAuditResponse;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.ChangeRoleRequest;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.ChangeStatusRequest;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.LoginAuditResponse;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.PageResponse;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF-03 y RNF-09. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserAdminUseCases admin;

    public UserController(UserAdminUseCases admin) {
        this.admin = admin;
    }

    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        return UserResponse.from(admin.get(CurrentUser.from(auth).id()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PageResponse<UserResponse> list(@RequestParam(required = false) Role role,
                                           @RequestParam(required = false) UserStatus status,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(admin.search(new UserSearch(role, status, q), new PageQuery(page, Math.min(size, 100))),
                UserResponse::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UserResponse get(@PathVariable UUID id) {
        return UserResponse.from(admin.get(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UserResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeStatusRequest req, Authentication auth) {
        return UserResponse.from(admin.changeStatus(id, req.status(), CurrentUser.from(auth).id()));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UserResponse changeRole(@PathVariable UUID id, @Valid @RequestBody ChangeRoleRequest req, Authentication auth) {
        return UserResponse.from(admin.changeRole(id, req.role(), CurrentUser.from(auth).id()));
    }

    @GetMapping("/{id}/admin-audit")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<AdminAuditResponse> adminHistory(@PathVariable UUID id) {
        return admin.history(id).stream().map(AdminAuditResponse::from).toList();
    }

    @GetMapping("/audit/logins")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PageResponse<LoginAuditResponse> loginAudit(
            @RequestParam(required = false) String login,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(admin.loginAudit(new LoginAuditSearch(login, success, from, to), new PageQuery(page, size)),
                LoginAuditResponse::from);
    }
}
