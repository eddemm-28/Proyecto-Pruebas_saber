package co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador del puerto IdentityProvider para Keycloak.
 * - Login: password grant contra el endpoint de tokens del realm.
 * - Alta de usuarios, roles y estado: API de administracion con el token de la cuenta de servicio.
 * Keycloak guarda la contrasena con PBKDF2-SHA512 y aplica su deteccion de fuerza bruta.
 */
public class KeycloakIdentityProvider implements IdentityProvider {

    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProvider.class);

    private final KeycloakProperties props;
    private final RestClient http;
    private volatile String adminToken;
    private volatile Instant adminTokenExpiresAt = Instant.EPOCH;

    public KeycloakIdentityProvider(KeycloakProperties props, RestClient.Builder builder) {
        this.props = props;
        this.http = builder.build();
    }

    @Override
    public String name() {
        return "keycloak";
    }

    // ------------------------------------------------------------------ tokens

    @Override
    public TokenPair authenticate(String login, String rawPassword) {
        MultiValueMap<String, String> form = clientForm("password");
        form.add("username", login);
        form.add("password", rawPassword);
        return requestTokens(form);
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        MultiValueMap<String, String> form = clientForm("refresh_token");
        form.add("refresh_token", refreshToken);
        return requestTokens(form);
    }

    private TokenPair requestTokens(MultiValueMap<String, String> form) {
        try {
            JsonNode body = http.post().uri(props.tokenUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
            long expiresIn = body.path("expires_in").asLong(300);
            String refresh = body.hasNonNull("refresh_token") ? body.get("refresh_token").asText() : null;
            return new TokenPair(body.get("access_token").asText(), refresh, expiresIn,
                    Instant.now().plusSeconds(expiresIn));
        } catch (HttpClientErrorException e) {
            // 401 credenciales malas; 400 invalid_grant (cuenta deshabilitada, bloqueada o refresh vencido)
            if (e.getStatusCode().value() == 400 || e.getStatusCode().value() == 401) {
                throw new InvalidCredentialsException(e.getResponseBodyAsString());
            }
            throw unavailable(e);
        } catch (ResourceAccessException | RestClientResponseException e) {
            throw unavailable(e);
        }
    }

    private MultiValueMap<String, String> clientForm(String grantType) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", grantType);
        form.add("client_id", props.clientId());
        form.add("client_secret", props.clientSecret());
        return form;
    }

    // ------------------------------------------------------------------ administracion

    @Override
    public UUID createIdentity(NewIdentity identity) {
        String[] names = splitName(identity.fullName());
        Map<String, Object> user = Map.of(
                "username", identity.login(),
                "email", identity.email(),
                "firstName", names[0],
                "lastName", names[1],
                "enabled", true,
                "emailVerified", true,
                "credentials", List.of(Map.of("type", "password", "value", identity.password(), "temporary", false)));
        ResponseEntity<Void> created;
        try {
            created = admin().post().uri(props.adminUrl() + "/users")
                    .contentType(MediaType.APPLICATION_JSON).body(user)
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                throw UserException.conflict("Ya existe una cuenta con ese login o correo en el proveedor de identidad.");
            }
            if (e.getStatusCode().value() == 400) {
                // p. ej. la politica de contrasenas del realm
                throw UserException.validation(List.of("Keycloak rechazó la cuenta: " + e.getResponseBodyAsString()));
            }
            throw unavailable(e);
        } catch (ResourceAccessException e) {
            throw unavailable(e);
        }
        URI location = created.getHeaders().getLocation();
        if (location == null) {
            throw new IdentityProviderUnavailableException("Keycloak no devolvió el id del usuario creado", null);
        }
        String path = location.getPath();
        UUID id = UUID.fromString(path.substring(path.lastIndexOf('/') + 1));
        try {
            addRealmRole(id, identity.role());
        } catch (RuntimeException e) {
            deleteIdentity(id);
            throw e;
        }
        log.info("Identidad {} creada en Keycloak con rol {}", identity.login(), identity.role());
        return id;
    }

    @Override
    public void deleteIdentity(UUID id) {
        try {
            admin().delete().uri(props.adminUrl() + "/users/" + id).retrieve().toBodilessEntity();
        } catch (RuntimeException e) {
            log.error("No se pudo borrar la identidad {} en Keycloak; hay que borrarla a mano", id, e);
        }
    }

    @Override
    public void changeRole(UUID id, Role oldRole, Role newRole) {
        call(() -> {
            if (oldRole != null) {
                admin().method(org.springframework.http.HttpMethod.DELETE)
                        .uri(props.adminUrl() + "/users/" + id + "/role-mappings/realm")
                        .contentType(MediaType.APPLICATION_JSON).body(List.of(roleRepresentation(oldRole)))
                        .retrieve().toBodilessEntity();
            }
            addRealmRole(id, newRole);
        });
    }

    @Override
    public void setEnabled(UUID id, boolean enabled) {
        call(() -> admin().put().uri(props.adminUrl() + "/users/" + id)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("enabled", enabled))
                .retrieve().toBodilessEntity());
    }

    @Override
    public Optional<UUID> findIdByLogin(String login) {
        JsonNode list = callFor(() -> admin().get()
                .uri(props.adminUrl() + "/users?exact=true&username={u}", login)
                .retrieve().body(JsonNode.class));
        if (list == null || !list.isArray() || list.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(list.get(0).get("id").asText()));
    }

    private void addRealmRole(UUID id, Role role) {
        admin().post().uri(props.adminUrl() + "/users/" + id + "/role-mappings/realm")
                .contentType(MediaType.APPLICATION_JSON).body(List.of(roleRepresentation(role)))
                .retrieve().toBodilessEntity();
    }

    private JsonNode roleRepresentation(Role role) {
        return admin().get().uri(props.adminUrl() + "/roles/" + role.name()).retrieve().body(JsonNode.class);
    }

    /** RestClient con el token de la cuenta de servicio (client_credentials), cacheado hasta que vence. */
    private RestClient admin() {
        if (adminToken == null || Instant.now().isAfter(adminTokenExpiresAt.minusSeconds(20))) {
            synchronized (this) {
                if (adminToken == null || Instant.now().isAfter(adminTokenExpiresAt.minusSeconds(20))) {
                    try {
                        JsonNode body = http.post().uri(props.tokenUrl())
                                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                                .body(clientForm("client_credentials"))
                                .retrieve().body(JsonNode.class);
                        adminToken = body.get("access_token").asText();
                        adminTokenExpiresAt = Instant.now().plusSeconds(body.path("expires_in").asLong(60));
                    } catch (RuntimeException e) {
                        throw unavailable(e);
                    }
                }
            }
        }
        String token = adminToken;
        return http.mutate().defaultHeader("Authorization", "Bearer " + token).build();
    }

    private void call(Runnable action) {
        callFor(() -> {
            action.run();
            return null;
        });
    }

    private <T> T callFor(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(404))) {
                throw UserException.notFound("La cuenta no existe en el proveedor de identidad.");
            }
            throw unavailable(e);
        } catch (ResourceAccessException | RestClientResponseException e) {
            throw unavailable(e);
        }
    }

    private static IdentityProviderUnavailableException unavailable(Exception e) {
        return new IdentityProviderUnavailableException("Keycloak no respondió como se esperaba: " + e.getMessage(), e);
    }

    /** Keycloak exige nombre y apellido para que el password grant no diga "Account is not fully set up". */
    static String[] splitName(String fullName) {
        String clean = fullName == null ? "" : fullName.trim().replaceAll("\\s+", " ");
        int space = clean.indexOf(' ');
        if (space < 0) {
            return new String[]{clean.isEmpty() ? "Usuario" : clean, "-"};
        }
        return new String[]{clean.substring(0, space), clean.substring(space + 1)};
    }
}
