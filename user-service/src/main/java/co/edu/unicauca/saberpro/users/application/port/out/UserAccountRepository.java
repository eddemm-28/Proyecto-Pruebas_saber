package co.edu.unicauca.saberpro.users.application.port.out;

import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;

import java.util.Optional;
import java.util.UUID;

/** Puerto de salida hacia la base de datos de perfiles. */
public interface UserAccountRepository {

    UserAccount save(UserAccount account);

    Optional<UserAccount> findById(UUID id);

    Optional<UserAccount> findByLogin(String login);

    boolean existsByLogin(String login);

    boolean existsByEmail(String email);

    long countActiveAdmins();

    PageResult<UserAccount> search(UserSearch criteria, PageQuery page);
}
