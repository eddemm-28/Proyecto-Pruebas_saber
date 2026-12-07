package co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Datos de conexion con Keycloak. El cliente "saberpro-backend" es confidencial: tiene habilitado
 * el password grant (para el login) y una cuenta de servicio con permisos de manage-users.
 */
@ConfigurationProperties(prefix = "idp.keycloak")
public record KeycloakProperties(String baseUrl, String realm, String clientId, String clientSecret) {

    public String tokenUrl() {
        return baseUrl + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    public String adminUrl() {
        return baseUrl + "/admin/realms/" + realm;
    }
}
