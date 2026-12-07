package co.edu.unicauca.saberpro.users.application;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.service.UserAdminService;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.AdminAction;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAdminServiceTest {

    private InMemoryUsers store;
    private FakeIdentityProvider idp;
    private UserAdminService service;
    private UserAccount admin;
    private UserAccount autor;

    @BeforeEach
    void setUp() {
        store = new InMemoryUsers();
        idp = new FakeIdentityProvider();
        service = new UserAdminService(store, idp, store);
        admin = account("admin", Role.ADMINISTRADOR);
        autor = account("autor1", Role.ESTUDIANTE);
    }

    private UserAccount account(String login, Role role) {
        UUID id = idp.createIdentity(new NewIdentity(login, login + "@x.co", login, "Clave123*", role));
        return store.save(UserAccount.create(id, login, login, login + "@x.co", role));
    }

    @Test
    void cambiarRolActualizaPerfilIdpYAuditoria() {
        UserAccount r = service.changeRole(autor.getId(), Role.AUTOR, admin.getId());
        assertThat(r.getRole()).isEqualTo(Role.AUTOR);
        assertThat(idp.identities.get(autor.getId()).role()).isEqualTo(Role.AUTOR);
        assertThat(store.actions).singleElement().satisfies(a -> {
            assertThat(a.type()).isEqualTo(AdminAction.Type.ROLE_CHANGED);
            assertThat(a.oldValue()).isEqualTo("ESTUDIANTE");
            assertThat(a.newValue()).isEqualTo("AUTOR");
        });
    }

    @Test
    void inactivarDeshabilitaEnElIdp() {
        service.changeStatus(autor.getId(), UserStatus.INACTIVO, admin.getId());
        assertThat(idp.identities.get(autor.getId()).enabled()).isFalse();
    }

    @Test
    void adminNoPuedeInactivarseASiMismo() {
        assertThatThrownBy(() -> service.changeStatus(admin.getId(), UserStatus.INACTIVO, admin.getId()))
                .isInstanceOf(UserException.class);
    }

    @Test
    void noSePuedeQuitarElUltimoAdministrador() {
        UserAccount otro = account("admin2", Role.DOCENTE);
        assertThatThrownBy(() -> service.changeRole(admin.getId(), Role.DOCENTE, otro.getId()))
                .hasMessageContaining("sin administradores");
        assertThat(idp.identities.get(admin.getId()).role()).isEqualTo(Role.ADMINISTRADOR);
    }

    @Test
    void mismoRolNoHaceNada() {
        service.changeRole(autor.getId(), Role.ESTUDIANTE, admin.getId());
        assertThat(store.actions).isEmpty();
    }

    @Test
    void usuarioInexistenteDa404() {
        assertThatThrownBy(() -> service.get(UUID.randomUUID()))
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.NOT_FOUND);
    }
}
