package co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.QuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface QuestionJpaRepository extends JpaRepository<QuestionEntity, UUID>, JpaSpecificationExecutor<QuestionEntity> {

    @Query(value = "SELECT nextval('question_code_seq')", nativeQuery = true)
    long nextCodeNumber();

    @Query("SELECT q.status AS status, COUNT(q) AS total FROM QuestionEntity q GROUP BY q.status")
    List<StatusCount> countByStatus();

    interface StatusCount {
        QuestionStatus getStatus();

        long getTotal();
    }
}
