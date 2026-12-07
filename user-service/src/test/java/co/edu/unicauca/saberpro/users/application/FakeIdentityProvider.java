package co.edu.unicauca.saberpro.users.application;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.domain.model.Role;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** IdP en memoria para probar los casos de uso sin Keycloak. */
class FakeIdentityProvider implements IdentityProvider {

    record Identity(UUID id, String login, String password, Role role, boolean enabled) {
    }

    final Map<UUID, Identity> identities = new HashMap<>();
    boolean down;

    @Override
    public UUID createIdentity(NewIdentity n) {
        UUID id = UUID.randomUUID();
        identities.put(id, new Identity(id, n.login(), n.password(), n.role(), true));
        return id;
    }

    @Override
    public void deleteIdentity(UUID id) {
        identities.remove(id);
    }

    @Override
    public TokenPair authenticate(String login, String rawPassword) {
        if (down) {
            throw new IdentityProviderUnavailableException("caido", null);
        }
        return identities.values().stream()
                .filter(i -> i.login().equalsIgnoreCase(login) && i.password().equals(rawPassword) && i.enabled())
                .findFirst()
                .map(i -> new TokenPair("token-" + i.login() + "-" + i.role(), "refresh", 300, Instant.now().plusSeconds(300)))
                .orElseThrow(() -> new InvalidCredentialsException("malas"));
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        if (!"refresh".equals(refreshToken)) {
            throw new InvalidCredentialsException("vencido");
        }
        return new TokenPair("nuevo", "refresh2", 300, Instant.now().plusSeconds(300));
    }

    @Override
    public void changeRole(UUID id, Role oldRole, Role newRole) {
        Identity i = identities.get(id);
        identities.put(id, new Identity(id, i.login(), i.password(), newRole, i.enabled()));
    }

    @Override
    public void setEnabled(UUID id, boolean enabled) {
        Identity i = identities.get(id);
        identities.put(id, new Identity(id, i.login(), i.password(), i.role(), enabled));
    }

    @Override
    public Optional<UUID> findIdByLogin(String login) {
        return identities.values().stream().filter(i -> i.login().equalsIgnoreCase(login)).map(Identity::id).findFirst();
    }

    @Override
    public String name() {
        return "fake";
    }
}
