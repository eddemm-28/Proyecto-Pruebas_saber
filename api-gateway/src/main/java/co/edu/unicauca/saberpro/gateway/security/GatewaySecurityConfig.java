package co.edu.unicauca.saberpro.gateway.security;

import co.edu.unicauca.saberpro.security.JwtDecoders;
import co.edu.unicauca.saberpro.security.RolesAuthoritiesConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;

/**
 * El gateway es el punto de aplicacion de politicas (PEP): valida la firma RS256 del token contra
 * el JWKS del proveedor de identidad (Keycloak) y aplica las reglas gruesas por rol.
 * El control fino (dueno del recurso, accion permitida segun el estado) lo hace cada servicio.
 */
@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/refresh").permitAll()
                        .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .pathMatchers("/actuator/**").hasRole("ADMINISTRADOR")
                        .pathMatchers("/api/simulations/**").hasAnyRole("ESTUDIANTE", "ADMINISTRADOR")
                        .pathMatchers("/api/tracking/reports/**").hasAnyRole("DOCENTE", "ADMINISTRADOR")
                        .pathMatchers("/api/questions/**", "/api/plugins/**")
                            .hasAnyRole("ADMINISTRADOR", "AUTOR", "REVISOR", "DOCENTE")
                        .pathMatchers("/api/reviews/**").hasAnyRole("ADMINISTRADOR", "REVISOR", "AUTOR")
                        .pathMatchers("/api/users/**", "/api/tracking/**").authenticated()
                        .anyExchange().denyAll())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(RolesAuthoritiesConverter.reactive()))
                        .authenticationEntryPoint(new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }

    @Bean
    ReactiveJwtDecoder reactiveJwtDecoder(@Value("${security.jwt.jwk-set-uri}") String jwkSetUri,
                                          @Value("${security.jwt.issuer:}") String issuer) {
        return JwtDecoders.reactive(new JwtDecoders.JwtProperties(jwkSetUri, issuer));
    }
}
