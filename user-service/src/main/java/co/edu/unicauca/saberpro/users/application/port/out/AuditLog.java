package co.edu.unicauca.saberpro.users.application.port.out;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;

import java.util.List;
import java.util.UUID;

/**
 * Puerto de salida para la auditoria. El adaptador debe guardar los intentos de login en una
 * transaccion propia: un login fallido igual tiene que quedar registrado.
 */
public interface AuditLog {

    void recordLogin(LoginAttempt attempt);

    void recordAdminAction(AdminAction action);

    List<AdminAction> adminHistory(UUID targetUserId);

    PageResult<LoginAttempt> searchLogins(LoginAuditSearch criteria, PageQuery page);
}
