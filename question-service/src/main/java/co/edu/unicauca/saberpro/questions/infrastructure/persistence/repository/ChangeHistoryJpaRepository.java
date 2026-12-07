package co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.ChangeHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChangeHistoryJpaRepository extends JpaRepository<ChangeHistoryEntity, Long> {

    List<ChangeHistoryEntity> findByQuestionIdOrderByChangedAtDescIdDesc(UUID questionId);
}
