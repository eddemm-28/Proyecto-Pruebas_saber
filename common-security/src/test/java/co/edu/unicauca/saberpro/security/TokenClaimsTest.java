package co.edu.unicauca.saberpro.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TokenClaimsTest {

    private static Jwt keycloakToken(List<String> roles) {
        return Jwt.withTokenValue("t").header("alg", "RS256")
                .subject("9b1c2c4e-7a3f-4d2e-9a43-0d6c7e1f2a10")
                .claim("preferred_username", "revisor1")
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                .build();
    }

    @Test
    void ignoraRolesTecnicosDeKeycloak() {
        Jwt jwt = keycloakToken(List.of("default-roles-saberpro", "offline_access", "REVISOR", "uma_authorization"));
        assertThat(TokenClaims.roles(jwt)).containsExactly(AppRole.REVISOR);
        assertThat(TokenClaims.primaryRole(jwt)).isEqualTo("REVISOR");
        assertThat(TokenClaims.login(jwt)).isEqualTo("revisor1");
    }

    @Test
    void conVariosRolesTomaElDeMayorPrivilegio() {
        Jwt jwt = keycloakToken(List.of("ESTUDIANTE", "ADMINISTRADOR"));
        assertThat(TokenClaims.primaryRole(jwt)).isEqualTo("ADMINISTRADOR");
    }

    @Test
    void sinRolesDeNegocioNoHayAutoridades() {
        Jwt jwt = keycloakToken(List.of("offline_access"));
        assertThat(TokenClaims.primaryRole(jwt)).isNull();
        assertThat(new RolesAuthoritiesConverter().convert(jwt)).isEmpty();
    }

    @Test
    void generaAutoridadesConPrefijoRole() {
        Jwt jwt = keycloakToken(List.of("DOCENTE"));
        assertThat(new RolesAuthoritiesConverter().convert(jwt))
                .extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_DOCENTE");
    }
}
