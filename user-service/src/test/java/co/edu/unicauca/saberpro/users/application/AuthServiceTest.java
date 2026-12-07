package co.edu.unicauca.saberpro.users.application;

import co.edu.unicauca.saberpro.users.application.dto.LoginResult;
import co.edu.unicauca.saberpro.users.application.service.AuthService;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt.FailureReason;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthServiceTest {

    private InMemoryUsers store;
    private FakeIdentityProvider idp;
    private AuthService service;

    @BeforeEach
    void setUp() {
        store = new InMemoryUsers();
        idp = new FakeIdentityProvider();
        service = new AuthService(store, idp, store);
    }

    @Test
    void registroCreaEstudianteYLaIdentidadEnElIdp() {
        UserAccount u = service.register("jdiaz", "Juliana Díaz", "JDiaz@unicauca.edu.co", "Segura12*");
        assertThat(u.getRole()).isEqualTo(Role.ESTUDIANTE);
        assertThat(u.getStatus()).isEqualTo(UserStatus.ACTIVO);
        assertThat(u.getEmail()).isEqualTo("jdiaz@unicauca.edu.co");
        // el id del perfil es el mismo de la identidad (sera el "sub" del token)
        assertThat(idp.identities).containsKey(u.getId());
        assertThat(idp.identities.get(u.getId()).role()).isEqualTo(Role.ESTUDIANTE);
    }

    @Test
    void registroConLoginDuplicadoDa409YNoTocaElIdp() {
        service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*");
        assertThatThrownBy(() -> service.register("JDIAZ", "Otra", "b@x.co", "Segura12*"))
                .isInstanceOf(UserException.class)
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.CONFLICT);
        assertThat(idp.identities).hasSize(1);
    }

    @Test
    void registroInvalidoAcumulaErrores() {
        assertThatThrownBy(() -> service.register("x", "", "no-es-correo", "abc"))
                .isInstanceOf(UserException.class)
                .satisfies(e -> assertThat(((UserException) e).errors()).hasSizeGreaterThanOrEqualTo(4));
    }

    @Test
    void siFallaGuardarElPerfilSeBorraLaIdentidad() {
        store.failOnSave = true;
        assertThatThrownBy(() -> service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(idp.identities).isEmpty();
    }

    @Test
    void loginCorrectoDevuelveTokensYSeAudita() {
        service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*");
        LoginResult r = service.login("jdiaz", "Segura12*", "10.0.0.1", "swing");
        assertThat(r.tokens().accessToken()).contains("jdiaz");
        assertThat(store.logins).singleElement().satisfies(a -> assertThat(a.success()).isTrue());
    }

    @Test
    void contrasenaMalaDa401YQuedaAuditada() {
        service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*");
        assertThatThrownBy(() -> service.login("jdiaz", "Otra123*", "ip", "agent"))
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.UNAUTHORIZED);
        assertThat(store.logins).singleElement()
                .satisfies(a -> assertThat(a.failureReason()).isEqualTo(FailureReason.BAD_CREDENTIALS));
    }

    @Test
    void usuarioInexistenteMismoMensajeQueContrasenaMala() {
        assertThatThrownBy(() -> service.login("nadie", "x", "ip", "agent"))
                .hasMessage("Usuario o contraseña incorrectos.");
        assertThat(store.logins.get(0).failureReason()).isEqualTo(FailureReason.USER_NOT_FOUND);
    }

    @Test
    void usuarioInactivoDa403AunqueLaClaveSeaCorrecta() {
        UserAccount u = service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*");
        u.changeStatus(UserStatus.INACTIVO);
        assertThatThrownBy(() -> service.login("jdiaz", "Segura12*", "ip", "agent"))
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.FORBIDDEN);
    }

    @Test
    void idpCaidoDa503YNoCulpaAlUsuario() {
        service.register("jdiaz", "Juliana Díaz", "a@x.co", "Segura12*");
        idp.down = true;
        assertThatThrownBy(() -> service.login("jdiaz", "Segura12*", "ip", "agent"))
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.UNAVAILABLE);
        assertThat(store.logins).isEmpty();
    }

    @Test
    void refreshVencidoDa401() {
        assertThat(service.refresh("refresh").accessToken()).isEqualTo("nuevo");
        assertThatThrownBy(() -> service.refresh("viejo"))
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.UNAUTHORIZED);
    }
}
