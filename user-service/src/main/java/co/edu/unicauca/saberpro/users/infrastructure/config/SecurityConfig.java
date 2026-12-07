package co.edu.unicauca.saberpro.users.infrastructure.config;

import co.edu.unicauca.saberpro.security.JwtDecoders;
import co.edu.unicauca.saberpro.security.RolesAuthoritiesConverter;
import co.edu.unicauca.saberpro.users.infrastructure.identity.local.LocalKeys;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Resource server: valida el token aunque la peticion ya haya pasado por el gateway (defensa en profundidad). */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/oauth2/jwks").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/users/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(RolesAuthoritiesConverter.servlet())));
        return http.build();
    }

    /** Con el proveedor local se valida con su propia clave publica; con Keycloak, contra su JWKS. */
    @Bean
    JwtDecoder jwtDecoder(ObjectProvider<LocalKeys> localKeys,
                          @Value("${security.jwt.jwk-set-uri:}") String jwkSetUri,
                          @Value("${security.jwt.issuer:}") String issuer) {
        LocalKeys keys = localKeys.getIfAvailable();
        if (keys != null) {
            return NimbusJwtDecoder.withPublicKey(keys.publicKey()).build();
        }
        return JwtDecoders.servlet(new JwtDecoders.JwtProperties(jwkSetUri, issuer));
    }
}
