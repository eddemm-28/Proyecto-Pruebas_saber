package co.edu.unicauca.saberpro.reviews.infrastructure.web;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.security.TokenClaims;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

final class CurrentUser {

    private CurrentUser() {
    }

    static Actor from(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException("Se esperaba autenticación JWT");
        }
        Jwt jwt = token.getToken();
        return new Actor(UUID.fromString(jwt.getSubject()), TokenClaims.login(jwt), TokenClaims.primaryRole(jwt));
    }
}
