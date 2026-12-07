package co.edu.unicauca.saberpro.users.application;

import co.edu.unicauca.saberpro.users.application.dto.LoginAuditSearch;
import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.application.port.out.AuditLog;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositorio y auditoria en memoria (adaptadores falsos de los puertos de salida). */
class InMemoryUsers implements UserAccountRepository, AuditLog {

    final Map<UUID, UserAccount> users = new LinkedHashMap<>();
    final List<LoginAttempt> logins = new ArrayList<>();
    final List<AdminAction> actions = new ArrayList<>();
    boolean failOnSave;

    @Override
    public UserAccount save(UserAccount a) {
        if (failOnSave) {
            throw new IllegalStateException("BD caida");
        }
        users.put(a.getId(), a);
        return a;
    }

    @Override public Optional<UserAccount> findById(UUID id) { return Optional.ofNullable(users.get(id)); }

    @Override
    public Optional<UserAccount> findByLogin(String login) {
        return users.values().stream().filter(u -> u.getLogin().equalsIgnoreCase(login)).findFirst();
    }

    @Override public boolean existsByLogin(String login) { return findByLogin(login).isPresent(); }

    @Override
    public boolean existsByEmail(String email) {
        return users.values().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email));
    }

    @Override
    public long countActiveAdmins() {
        return users.values().stream().filter(UserAccount::isActiveAdmin).count();
    }

    @Override
    public PageResult<UserAccount> search(UserSearch criteria, PageQuery page) {
        List<UserAccount> all = new ArrayList<>(users.values());
        return new PageResult<>(all, 0, all.size(), all.size(), 1);
    }

    @Override public void recordLogin(LoginAttempt attempt) { logins.add(attempt); }

    @Override public void recordAdminAction(AdminAction action) { actions.add(action); }

    @Override public List<AdminAction> adminHistory(UUID targetUserId) { return actions; }

    @Override
    public PageResult<LoginAttempt> searchLogins(LoginAuditSearch criteria, PageQuery page) {
        return new PageResult<>(logins, 0, logins.size(), logins.size(), 1);
    }
}
