package co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.StateAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StateAuditJpaRepository extends JpaRepository<StateAuditEntity, Long> {

    List<StateAuditEntity> findByQuestionIdOrderByChangedAtAscIdAsc(UUID questionId);
}
