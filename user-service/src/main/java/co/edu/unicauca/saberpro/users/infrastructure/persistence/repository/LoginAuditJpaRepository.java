package co.edu.unicauca.saberpro.users.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.LoginAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LoginAuditJpaRepository extends JpaRepository<LoginAuditEntity, Long>,
        JpaSpecificationExecutor<LoginAuditEntity> {
}
