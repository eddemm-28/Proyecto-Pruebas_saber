package co.edu.unicauca.saberpro.users.application.port.in;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;

import java.util.List;
import java.util.UUID;

/** Puerto de entrada: administracion de cuentas y consulta de auditoria (RF-03, RNF-09). */
public interface UserAdminUseCases {

    PageResult<UserAccount> search(UserSearch criteria, PageQuery page);

    UserAccount get(UUID id);

    UserAccount changeStatus(UUID targetId, UserStatus newStatus, UUID actorId);

    UserAccount changeRole(UUID targetId, Role newRole, UUID actorId);

    List<AdminAction> history(UUID targetId);

    PageResult<LoginAttempt> loginAudit(LoginAuditSearch criteria, PageQuery page);
}
