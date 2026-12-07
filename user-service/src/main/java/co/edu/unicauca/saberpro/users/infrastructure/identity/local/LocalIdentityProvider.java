package co.edu.unicauca.saberpro.users.infrastructure.identity.local;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.entity.LocalCredentialEntity;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.repository.LocalCredentialJpaRepository;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Proveedor de identidad minimo para el despliegue pequeno (menos de 50 usuarios) y para pruebas:
 * BCrypt para las contrasenas y tokens RS256 con los mismos claims que pone Keycloak
 * (preferred_username y realm_access.roles). Asi el gateway y los servicios no cambian.
 */
public class LocalIdentityProvider implements IdentityProvider {

    private final LocalCredentialJpaRepository credentials;
    private final PasswordEncoder encoder;
    private final LocalKeys keys;
    private final NimbusJwtEncoder jwtEncoder;
    private final String issuer;
    private final long ttlSeconds;
    private final String dummyHash;

    public LocalIdentityProvider(LocalCredentialJpaRepository credentials, PasswordEncoder encoder, LocalKeys keys,
                                 String issuer, long ttlSeconds) {
        this.credentials = credentials;
        this.encoder = encoder;
        this.keys = keys;
        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(keys.rsaKey())));
        this.issuer = issuer;
        this.ttlSeconds = ttlSeconds;
        this.dummyHash = encoder.encode("usuario-inexistente");
    }

    @Override
    public String name() {
        return "local";
    }

    @Override
    public UUID createIdentity(NewIdentity identity) {
        if (credentials.findByLoginIgnoreCase(identity.login()).isPresent()) {
            throw UserException.conflict("El nombre de usuario (login) ya existe.");
        }
        LocalCredentialEntity e = new LocalCredentialEntity();
        e.userId = UUID.randomUUID();
        e.login = identity.login();
        e.fullName = identity.fullName();
        e.passwordHash = encoder.encode(identity.password());
        e.role = identity.role();
        e.enabled = true;
        credentials.save(e);
        return e.userId;
    }

    @Override
    public void deleteIdentity(UUID id) {
        credentials.deleteById(id);
    }

    @Override
    public TokenPair authenticate(String login, String rawPassword) {
        Optional<LocalCredentialEntity> found = credentials.findByLoginIgnoreCase(login);
        if (found.isEmpty()) {
            encoder.matches(rawPassword, dummyHash); // mismo tiempo de respuesta que con un usuario real
            throw new InvalidCredentialsException("usuario no encontrado");
        }
        LocalCredentialEntity c = found.get();
        if (!encoder.matches(rawPassword, c.passwordHash) || !c.enabled) {
            throw new InvalidCredentialsException("credenciales invalidas");
        }
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(ttlSeconds);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(c.userId.toString())
                .issuedAt(now)
                .expiresAt(exp)
                .claim("preferred_username", c.login)
                .claim("name", c.fullName == null ? c.login : c.fullName)
                .claim("realm_access", Map.of("roles", List.of(c.role.name())))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keys.rsaKey().getKeyID()).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenPair(token, null, ttlSeconds, exp);
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        throw new InvalidCredentialsException("El proveedor local no maneja refresh tokens");
    }

    @Override
    public void changeRole(UUID id, Role oldRole, Role newRole) {
        LocalCredentialEntity c = credentials.findById(id)
                .orElseThrow(() -> UserException.notFound("La cuenta no tiene credenciales locales."));
        c.role = newRole;
        credentials.save(c);
    }

    @Override
    public void setEnabled(UUID id, boolean enabled) {
        credentials.findById(id).ifPresent(c -> {
            c.enabled = enabled;
            credentials.save(c);
        });
    }

    @Override
    public Optional<UUID> findIdByLogin(String login) {
        return credentials.findByLoginIgnoreCase(login).map(c -> c.userId);
    }
}
