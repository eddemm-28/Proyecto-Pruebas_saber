package co.edu.unicauca.saberpro.questions.infrastructure.persistence;

import co.edu.unicauca.saberpro.questions.application.dto.QuestionFilter;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.QuestionEntity;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** A16 / RF-07: traduce el filtro de la aplicación a JPA Criteria (y de ahí a SQL). */
final class QuestionSpecifications {

    private QuestionSpecifications() {
    }

    static Specification<QuestionEntity> from(QuestionFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.state() != null) p.add(cb.equal(root.get("status"), f.state()));
            if (notBlank(f.competence())) p.add(cb.equal(cb.lower(root.get("competence")), f.competence().trim().toLowerCase()));
            if (notBlank(f.topic())) p.add(cb.equal(cb.lower(root.get("topic")), f.topic().trim().toLowerCase()));
            if (notBlank(f.subtopic())) p.add(cb.equal(cb.lower(root.get("subtopic")), f.subtopic().trim().toLowerCase()));
            if (f.difficulty() != null) p.add(cb.equal(root.get("difficulty"), f.difficulty()));
            if (f.type() != null) p.add(cb.equal(root.get("type"), f.type()));
            if (f.authorId() != null) p.add(cb.equal(root.get("authorId"), f.authorId()));
            if (notBlank(f.text())) {
                String like = "%" + f.text().trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("statement")), like),
                        cb.like(cb.lower(root.get("code")), like)));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
