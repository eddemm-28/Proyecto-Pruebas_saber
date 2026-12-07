package co.edu.unicauca.saberpro.users.infrastructure.identity;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider.InvalidCredentialsException;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak.KeycloakIdentityProvider;
import co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak.KeycloakProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Prueba el adaptador contra respuestas simuladas de Keycloak (sin levantar Keycloak). */
class KeycloakIdentityProviderTest {

    static final String BASE = "http://kc:8080";
    static final String TOKEN_URL = BASE + "/realms/saberpro/protocol/openid-connect/token";
    static final String ADMIN = BASE + "/admin/realms/saberpro";

    MockRestServiceServer server;
    KeycloakIdentityProvider idp;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        idp = new KeycloakIdentityProvider(new KeycloakProperties(BASE, "saberpro", "saberpro-backend", "s3cr3t"), builder);
    }

    @Test
    void loginUsaPasswordGrantYDevuelveLosTokens() {
        server.expect(requestTo(TOKEN_URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("grant_type=password")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("username=revisor1")))
                .andRespond(withSuccess("""
                        {"access_token":"eyJ.a.b","refresh_token":"r1","expires_in":1800,"token_type":"Bearer"}""",
                        MediaType.APPLICATION_JSON));
        TokenPair t = idp.authenticate("revisor1", "Clave123*");
        assertThat(t.accessToken()).isEqualTo("eyJ.a.b");
        assertThat(t.refreshToken()).isEqualTo("r1");
        assertThat(t.expiresInSeconds()).isEqualTo(1800);
        server.verify();
    }

    @Test
    void credencialesMalasSeTraducenAInvalidCredentials() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"invalid_grant\",\"error_description\":\"Invalid user credentials\"}"));
        assertThatThrownBy(() -> idp.authenticate("revisor1", "mala")).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void crearIdentidadCreaElUsuarioYLeAsignaElRol() {
        UUID id = UUID.randomUUID();
        server.expect(requestTo(TOKEN_URL))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("grant_type=client_credentials")))
                .andRespond(withSuccess("{\"access_token\":\"adm\",\"expires_in\":300}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(ADMIN + "/users")).andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer adm"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"firstName\":\"Juliana\"")))
                .andRespond(withStatus(HttpStatus.CREATED).location(URI.create(ADMIN + "/users/" + id)));
        server.expect(requestTo(ADMIN + "/roles/ESTUDIANTE")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":\"r-1\",\"name\":\"ESTUDIANTE\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(ADMIN + "/users/" + id + "/role-mappings/realm")).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ESTUDIANTE")))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        UUID created = idp.createIdentity(new NewIdentity("jdiaz", "j@x.co", "Juliana Díaz Paz", "Segura12*", Role.ESTUDIANTE));
        assertThat(created).isEqualTo(id);
        server.verify();
    }

    @Test
    void usuarioRepetidoEnKeycloakDa409() {
        server.expect(requestTo(TOKEN_URL))
                .andRespond(withSuccess("{\"access_token\":\"adm\",\"expires_in\":300}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(ADMIN + "/users")).andRespond(withStatus(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> idp.createIdentity(new NewIdentity("jdiaz", "j@x.co", "Juliana", "Segura12*", Role.ESTUDIANTE)))
                .isInstanceOf(UserException.class)
                .extracting(e -> ((UserException) e).kind()).isEqualTo(UserException.Kind.CONFLICT);
    }

    @Test
    void separaNombreYApellido() throws Exception {
        var m = KeycloakIdentityProvider.class.getDeclaredMethod("splitName", String.class);
        m.setAccessible(true);
        assertThat((String[]) m.invoke(null, "Juliana  Díaz Paz")).containsExactly("Juliana", "Díaz Paz");
        assertThat((String[]) m.invoke(null, "Admin")).containsExactly("Admin", "-");
    }
}
