package co.edu.unicauca.saberpro.users.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.LocalCredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LocalCredentialJpaRepository extends JpaRepository<LocalCredentialEntity, UUID> {

    Optional<LocalCredentialEntity> findByLoginIgnoreCase(String login);
}
