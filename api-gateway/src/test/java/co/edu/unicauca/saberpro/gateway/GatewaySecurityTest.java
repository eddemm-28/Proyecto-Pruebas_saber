package co.edu.unicauca.saberpro.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import reactor.netty.http.server.HttpServer;
import reactor.netty.DisposableServer;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

/**
 * Reglas de acceso del gateway. Salvo el destino de login, los servicios apuntan a un puerto cerrado,
 * asi que una peticion autorizada termina en error de conexion (5xx), no en 401/403.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@TestPropertySource(properties = {
        "security.jwt.jwk-set-uri=http://localhost:1/certs",
        "QUESTION_SERVICE_URL=http://localhost:1",
        "SIMULATION_SERVICE_URL=http://localhost:1", "TRACKING_SERVICE_URL=http://localhost:1",
        "REVIEW_SERVICE_URL=http://localhost:1"})
class GatewaySecurityTest {

    static final DisposableServer USERS = HttpServer.create().host("127.0.0.1")
            .route(routes -> routes.post("/api/auth/login", (request, response) ->
                    response.status(request.requestHeaders().contains("X-User-Role") ? 400 : 204).send()))
            .bindNow();

    @DynamicPropertySource
    static void userServiceUrl(DynamicPropertyRegistry registry) {
        registry.add("USER_SERVICE_URL", () -> "http://127.0.0.1:" + USERS.port());
    }

    @AfterAll
    static void stopUserService() {
        USERS.disposeNow();
    }

    static final KeyPair KEYS = rsa();
    static final KeyPair OTHER_KEYS = rsa();

    @TestConfiguration
    static class TestKeys {
        @Bean
        @Primary
        ReactiveJwtDecoder testDecoder() {
            return NimbusReactiveJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
        }
    }

    @Autowired
    WebTestClient client;

    @Test
    void sinTokenDa401() {
        client.get().uri("/api/questions").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void loginEsPublico() {
        client.post().uri("/api/auth/login").header("X-User-Role", "ADMINISTRADOR")
                .exchange().expectStatus().isNoContent();
    }

    @Test
    void estudianteNoAccedeAlBancoDePreguntas() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_ESTUDIANTE")))
                .get().uri("/api/questions").exchange().expectStatus().isForbidden();
    }

    @Test
    void autorNoAccedeASimulacros() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR")))
                .post().uri("/api/simulations").exchange().expectStatus().isForbidden();
    }

    @Test
    void docenteVeReportes() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_DOCENTE")))
                .get().uri("/api/tracking/reports/competences").exchange().expectStatus().is5xxServerError();
    }

    @Test
    void revisorEntraARevisionesYEstudianteNo() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_REVISOR")))
                .get().uri("/api/reviews/assignments/mine").exchange().expectStatus().is5xxServerError();
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_ESTUDIANTE")))
                .get().uri("/api/reviews/assignments/mine").exchange().expectStatus().isForbidden();
    }

    @Test
    void rutaDesconocidaSeNiega() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR")))
                .get().uri("/api/otra-cosa").exchange().expectStatus().isForbidden();
    }

    // ---- integridad: el token se valida de verdad contra la clave publica ----

    @Test
    void tokenValidoDelIdpPasaSegunSuRol() throws Exception {
        String token = sign(KEYS, "docente1", List.of("default-roles-saberpro", "DOCENTE"));
        client.get().uri("/api/tracking/reports/competences").header("Authorization", "Bearer " + token)
                .exchange().expectStatus().is5xxServerError();
        client.get().uri("/api/questions").header("Authorization", "Bearer " + sign(KEYS, "est", List.of("ESTUDIANTE")))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void tokenConRolesAlteradosSeRechaza() throws Exception {
        String token = sign(KEYS, "est1", List.of("ESTUDIANTE"));
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
        String forged = payload.replace("ESTUDIANTE", "ADMINISTRADOR");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(forged.getBytes())
                + "." + parts[2];
        client.get().uri("/api/users").header("Authorization", "Bearer " + tampered)
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void tokenFirmadoPorOtraClaveSeRechaza() throws Exception {
        String token = sign(OTHER_KEYS, "intruso", List.of("ADMINISTRADOR"));
        client.get().uri("/api/users").header("Authorization", "Bearer " + token)
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void tokenVencidoSeRechaza() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("x").claim("preferred_username", "x")
                .claim("realm_access", Map.of("roles", List.of("ADMINISTRADOR")))
                .issueTime(new Date(System.currentTimeMillis() - 7_200_000))
                .expirationTime(new Date(System.currentTimeMillis() - 3_600_000)).build();
        client.get().uri("/api/users").header("Authorization", "Bearer " + sign(KEYS, claims))
                .exchange().expectStatus().isUnauthorized();
    }

    private static String sign(KeyPair keys, String user, List<String> roles) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("3f0e1c52-9d55-4c21-8b0e-2a61f1d1c0aa")
                .claim("preferred_username", user)
                .claim("realm_access", Map.of("roles", roles))
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 300_000))
                .build();
        return sign(keys, claims);
    }

    private static String sign(KeyPair keys, JWTClaimsSet claims) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(keys.getPrivate()));
        return jwt.serialize();
    }

    private static KeyPair rsa() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}

