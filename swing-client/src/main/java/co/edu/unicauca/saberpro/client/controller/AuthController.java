package co.edu.unicauca.saberpro.client.controller;

import co.edu.unicauca.saberpro.client.infra.ApiClient;
import co.edu.unicauca.saberpro.client.infra.ApiException;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.model.Session;

/** Login (RF-02) y registro (RF-01) contra /api/auth. */
public class AuthController {

    private final ApiClient api;
    private final Session session;

    public AuthController(ApiClient api, Session session) {
        this.api = api;
        this.session = session;
    }

    public Dtos.User login(String login, String password) {
        Dtos.LoginResponse resp = api.post("/api/auth/login", new Dtos.LoginRequest(login, password), Dtos.LoginResponse.class);
        session.start(resp);
        return resp.user();
    }

    public Dtos.User register(String login, String fullName, String email, String password) {
        return api.post("/api/auth/register", new Dtos.RegisterRequest(login, fullName, email, password), Dtos.User.class);
    }

    /** @return true si se pudo renovar el access token con el refresh token */
    public boolean refresh() {
        String refresh = session.refreshToken();
        if (refresh == null) {
            return false;
        }
        try {
            session.renew(api.post("/api/auth/refresh", new Dtos.RefreshRequest(refresh), Dtos.TokenResponse.class));
            return true;
        } catch (ApiException e) {
            return false;
        }
    }

    public void logout() {
        session.end();
    }
}
