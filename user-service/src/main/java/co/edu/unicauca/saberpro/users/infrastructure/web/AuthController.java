package co.edu.unicauca.saberpro.users.infrastructure.web;

import co.edu.unicauca.saberpro.users.application.dto.LoginResult;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.in.AuthUseCases;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.LoginRequest;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.LoginResponse;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.RefreshRequest;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.RegisterRequest;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.TokenResponse;
import co.edu.unicauca.saberpro.users.infrastructure.web.dto.UserDtos.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * RF-01 y RF-02. El cliente no habla directo con Keycloak: pasa por aqui para que el login quede
 * auditado y para que cambiar de IdP no obligue a cambiar el cliente.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthUseCases auth;

    public AuthController(AuthUseCases auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest req) {
        return UserResponse.from(auth.register(req.login(), req.fullName(), req.email(), req.password()));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        LoginResult result = auth.login(req.login(), req.password(), clientIp(http), http.getHeader(HttpHeaders.USER_AGENT));
        TokenPair t = result.tokens();
        return new LoginResponse(t.accessToken(), t.refreshToken(), "Bearer", t.expiresInSeconds(), t.expiresAt(),
                UserResponse.from(result.user()));
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest req) {
        TokenPair t = auth.refresh(req.refreshToken());
        return new TokenResponse(t.accessToken(), t.refreshToken(), "Bearer", t.expiresInSeconds(), t.expiresAt());
    }

    private static String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return http.getRemoteAddr();
    }
}
