package co.edu.unicauca.saberpro.users.application.port.out;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.domain.model.Role;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto hacia el proveedor de identidad. Lo implementan el adaptador de Keycloak (despliegues
 * mediano y grande) y un proveedor local con BCrypt + RS256 (despliegue pequeno y pruebas).
 * La aplicacion no sabe cual de los dos esta detras.
 */
public interface IdentityProvider {

    /** Crea la identidad con su contrasena y rol; devuelve el id que llevara el claim "sub". */
    UUID createIdentity(NewIdentity identity);

    /** Compensacion: borra una identidad recien creada si no se pudo guardar el perfil. */
    void deleteIdentity(UUID id);

    /** @throws InvalidCredentialsException si el usuario o la contrasena no coinciden */
    TokenPair authenticate(String login, String rawPassword);

    TokenPair refresh(String refreshToken);

    void changeRole(UUID id, Role oldRole, Role newRole);

    void setEnabled(UUID id, boolean enabled);

    Optional<UUID> findIdByLogin(String login);

    String name();

    class InvalidCredentialsException extends RuntimeException {
        public InvalidCredentialsException(String message) {
            super(message);
        }
    }

    /** El IdP no responde (caido, red). Se distingue de credenciales malas para no culpar al usuario. */
    class IdentityProviderUnavailableException extends RuntimeException {
        public IdentityProviderUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
