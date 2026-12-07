package co.edu.unicauca.saberpro.users.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.AdminAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AdminAuditJpaRepository extends JpaRepository<AdminAuditEntity, Long> {

    List<AdminAuditEntity> findByTargetUserIdOrderByOccurredAtDesc(UUID targetUserId);
}
