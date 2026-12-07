package co.edu.unicauca.saberpro.security;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Fabrica de decodificadores. Todos los componentes validan igual: firma RS256 contra el JWKS
 * del proveedor de identidad, expiracion y, si se configura, el emisor (iss).
 * Las claves publicas se descargan una vez y quedan en cache; no se llama al IdP en cada peticion.
 */
public final class JwtDecoders {

    private JwtDecoders() {
    }

    public static NimbusJwtDecoder servlet(JwtProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(props.jwkSetUri())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(validator(props));
        return decoder;
    }

    public static NimbusReactiveJwtDecoder reactive(JwtProperties props) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(props.jwkSetUri())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(validator(props));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> validator(JwtProperties props) {
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(new JwtTimestampValidator(Duration.ofSeconds(30)));
        if (props.issuer() != null && !props.issuer().isBlank()) {
            validators.add(new JwtIssuerValidator(props.issuer()));
        }
        return new DelegatingOAuth2TokenValidator<>(validators);
    }

    /** jwkSetUri: p. ej. http://keycloak:8080/realms/saberpro/protocol/openid-connect/certs */
    public record JwtProperties(String jwkSetUri, String issuer) {
        public JwtProperties {
            if (jwkSetUri == null || jwkSetUri.isBlank()) {
                throw new IllegalStateException("Falta security.jwt.jwk-set-uri (JWK_SET_URI)");
            }
        }
    }
}
