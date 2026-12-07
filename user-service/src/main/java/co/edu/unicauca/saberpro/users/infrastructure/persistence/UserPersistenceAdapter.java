package co.edu.unicauca.saberpro.users.infrastructure.persistence;

import co.edu.unicauca.saberpro.users.application.dto.PageQuery;
import co.edu.unicauca.saberpro.users.application.dto.PageResult;
import co.edu.unicauca.saberpro.users.application.dto.UserSearch;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.UserAccountEntity;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.repository.UserAccountJpaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador JPA del puerto UserAccountRepository. Traduce entre la entidad y el modelo de dominio. */
@Component
public class UserPersistenceAdapter implements UserAccountRepository {

    private final UserAccountJpaRepository jpa;

    public UserPersistenceAdapter(UserAccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public UserAccount save(UserAccount account) {
        UserAccountEntity e = jpa.findById(account.getId()).orElseGet(UserAccountEntity::new);
        e.id = account.getId();
        e.login = account.getLogin();
        e.fullName = account.getFullName();
        e.email = account.getEmail();
        e.role = account.getRole();
        e.status = account.getStatus();
        e.createdAt = account.getCreatedAt();
        e.updatedAt = account.getUpdatedAt();
        return toDomain(jpa.saveAndFlush(e));
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return jpa.findById(id).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<UserAccount> findByLogin(String login) {
        return jpa.findByLoginIgnoreCase(login).map(UserPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsByLogin(String login) {
        return jpa.existsByLoginIgnoreCase(login);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmailIgnoreCase(email);
    }

    @Override
    public long countActiveAdmins() {
        return jpa.countByRoleAndStatus(Role.ADMINISTRADOR, UserStatus.ACTIVO);
    }

    @Override
    public PageResult<UserAccount> search(UserSearch c, PageQuery page) {
        Specification<UserAccountEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (c.role() != null) p.add(cb.equal(root.get("role"), c.role()));
            if (c.status() != null) p.add(cb.equal(root.get("status"), c.status()));
            if (c.text() != null && !c.text().isBlank()) {
                String like = "%" + c.text().toLowerCase().trim() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("login")), like),
                        cb.like(cb.lower(root.get("fullName")), like),
                        cb.like(cb.lower(root.get("email")), like)));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        Page<UserAccountEntity> result = jpa.findAll(spec, PageRequest.of(page.page(), page.size(), Sort.by("login")));
        return new PageResult<>(result.getContent().stream().map(UserPersistenceAdapter::toDomain).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    static UserAccount toDomain(UserAccountEntity e) {
        return UserAccount.restore(e.id, e.login, e.fullName, e.email, e.role, e.status, e.createdAt, e.updatedAt,
                e.version == null ? 0 : e.version);
    }
}
