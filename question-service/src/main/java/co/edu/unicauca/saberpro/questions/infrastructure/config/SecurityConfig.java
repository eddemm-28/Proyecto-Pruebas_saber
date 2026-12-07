package co.edu.unicauca.saberpro.questions.infrastructure.config;

import co.edu.unicauca.saberpro.security.JwtDecoders;
import co.edu.unicauca.saberpro.security.RolesAuthoritiesConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Resource server JWT (defensa en profundidad detrás del gateway). */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/questions/**", "/api/plugins/**")
                            .hasAnyRole("ADMINISTRADOR", "AUTOR", "REVISOR", "DOCENTE")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(RolesAuthoritiesConverter.servlet())));
        return http.build();
    }

    /** Valida la firma RS256 contra el JWKS de Keycloak (o del proveedor local en el despliegue pequeño). */
    @Bean
    JwtDecoder jwtDecoder(@Value("${security.jwt.jwk-set-uri}") String jwkSetUri,
                          @Value("${security.jwt.issuer:}") String issuer) {
        return JwtDecoders.servlet(new JwtDecoders.JwtProperties(jwkSetUri, issuer));
    }
}
