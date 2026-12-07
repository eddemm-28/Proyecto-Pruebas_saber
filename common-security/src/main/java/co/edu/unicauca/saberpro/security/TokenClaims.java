package co.edu.unicauca.saberpro.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lee los datos del usuario desde el token. Keycloak deja los roles en realm_access.roles
 * y el login en preferred_username; el proveedor local (despliegue pequeno) emite los mismos claims.
 * Se acepta tambien el claim "role" del Corte 2 para no romper tokens viejos en pruebas.
 */
public final class TokenClaims {

    public static final String REALM_ACCESS = "realm_access";
    public static final String ROLES = "roles";
    public static final String USERNAME = "preferred_username";

    private TokenClaims() {
    }

    /** Roles conocidos de la aplicacion, en el orden en que llegan. Ignora default-roles-*, offline_access, etc. */
    public static List<AppRole> roles(Jwt jwt) {
        Set<AppRole> result = new LinkedHashSet<>();
        Object realmAccess = jwt.getClaim(REALM_ACCESS);
        if (realmAccess instanceof Map<?, ?> map && map.get(ROLES) instanceof Collection<?> list) {
            for (Object r : list) {
                AppRole.tryParse(String.valueOf(r)).ifPresent(result::add);
            }
        }
        AppRole.tryParse(jwt.getClaimAsString("role")).ifPresent(result::add);
        return new ArrayList<>(result);
    }

    /**
     * Rol principal: cada cuenta tiene un solo rol de negocio, pero si por error tiene varios
     * se toma el de mayor privilegio para no dejar al usuario sin acceso.
     */
    public static String primaryRole(Jwt jwt) {
        return roles(jwt).stream().min(Enum::compareTo).map(Enum::name).orElse(null);
    }

    public static String login(Jwt jwt) {
        String login = jwt.getClaimAsString(USERNAME);
        return login != null ? login : jwt.getClaimAsString("login");
    }
}
