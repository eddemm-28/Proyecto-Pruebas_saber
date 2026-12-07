package co.edu.unicauca.saberpro.users.application.service;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.application.port.in.UserAdminUseCases;
import co.edu.unicauca.saberpro.users.application.port.out.AuditLog;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;

import java.util.List;
import java.util.UUID;

/**
 * RF-03: listar usuarios, activar/inactivar y cambiar el rol. Cada cambio se replica en el IdP
 * (para que el siguiente token ya lleve el rol nuevo) y queda en la auditoria.
 */
public class UserAdminService implements UserAdminUseCases {

    private final UserAccountRepository users;
    private final IdentityProvider idp;
    private final AuditLog audit;

    public UserAdminService(UserAccountRepository users, IdentityProvider idp, AuditLog audit) {
        this.users = users;
        this.idp = idp;
        this.audit = audit;
    }

    @Override
    public PageResult<UserAccount> search(UserSearch criteria, PageQuery page) {
        return users.search(criteria, page);
    }

    @Override
    public UserAccount get(UUID id) {
        return users.findById(id).orElseThrow(() -> UserException.notFound("Usuario no encontrado: " + id));
    }

    @Override
    public UserAccount changeStatus(UUID targetId, UserStatus newStatus, UUID actorId) {
        UserAccount target = get(targetId);
        if (target.getStatus() == newStatus) {
            return target;
        }
        if (targetId.equals(actorId) && newStatus == UserStatus.INACTIVO) {
            throw UserException.conflict("Un administrador no puede inactivarse a sí mismo.");
        }
        if (newStatus == UserStatus.INACTIVO) {
            ensureNotLastActiveAdmin(target);
        }
        String old = target.getStatus().name();
        target.changeStatus(newStatus);
        idp.setEnabled(targetId, newStatus == UserStatus.ACTIVO);
        UserAccount saved = users.save(target);
        audit.recordAdminAction(AdminAction.of(targetId, actorId,
                newStatus == UserStatus.ACTIVO ? AdminAction.Type.ACTIVATED : AdminAction.Type.INACTIVATED,
                old, newStatus.name()));
        return saved;
    }

    @Override
    public UserAccount changeRole(UUID targetId, Role newRole, UUID actorId) {
        UserAccount target = get(targetId);
        Role old = target.getRole();
        if (old == newRole) {
            return target;
        }
        if (old == Role.ADMINISTRADOR) {
            if (targetId.equals(actorId)) {
                throw UserException.conflict("Un administrador no puede quitarse a sí mismo el rol de administrador.");
            }
            ensureNotLastActiveAdmin(target);
        }
        target.changeRole(newRole);
        idp.changeRole(targetId, old, newRole);
        UserAccount saved = users.save(target);
        audit.recordAdminAction(AdminAction.of(targetId, actorId, AdminAction.Type.ROLE_CHANGED, old.name(), newRole.name()));
        return saved;
    }

    @Override
    public List<AdminAction> history(UUID targetId) {
        get(targetId);
        return audit.adminHistory(targetId);
    }

    @Override
    public PageResult<LoginAttempt> loginAudit(LoginAuditSearch criteria, PageQuery page) {
        return audit.searchLogins(criteria, page);
    }

    private void ensureNotLastActiveAdmin(UserAccount target) {
        if (target.isActiveAdmin() && users.countActiveAdmins() <= 1) {
            throw UserException.conflict("No se puede dejar el sistema sin administradores activos.");
        }
    }
}
