package co.edu.unicauca.saberpro.users.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.UserAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountJpaRepository extends JpaRepository<UserAccountEntity, UUID>,
        JpaSpecificationExecutor<UserAccountEntity> {

    Optional<UserAccountEntity> findByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCase(String login);

    boolean existsByEmailIgnoreCase(String email);

    long countByRoleAndStatus(Role role, UserStatus status);
}
