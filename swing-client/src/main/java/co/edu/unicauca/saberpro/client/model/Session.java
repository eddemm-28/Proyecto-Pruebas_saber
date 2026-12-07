package co.edu.unicauca.saberpro.client.model;

import co.edu.unicauca.saberpro.client.observer.Subject;

/** Sesión en memoria (el JWT nunca se guarda en disco). Notifica LOGIN / LOGOUT. */
public class Session extends Subject {

    public static final String LOGIN = "LOGIN";
    public static final String LOGOUT = "LOGOUT";

    private volatile String token;
    private volatile String refreshToken;
    private volatile Dtos.User user;

    public void start(Dtos.LoginResponse response) {
        this.token = response.accessToken();
        this.refreshToken = response.refreshToken();
        this.user = response.user();
        notifyObservers(LOGIN, user);
    }

    /** El access token de Keycloak dura poco; con el refresh token se renueva sin pedir la clave. */
    public void renew(Dtos.TokenResponse tokens) {
        this.token = tokens.accessToken();
        if (tokens.refreshToken() != null) {
            this.refreshToken = tokens.refreshToken();
        }
    }

    public void end() {
        this.token = null;
        this.refreshToken = null;
        this.user = null;
        notifyObservers(LOGOUT, null);
    }

    public String token() {
        return token;
    }

    public String refreshToken() {
        return refreshToken;
    }

    public Dtos.User user() {
        return user;
    }

    public boolean hasRole(String... roles) {
        if (user == null) return false;
        for (String r : roles) {
            if (r.equals(user.role())) return true;
        }
        return false;
    }
}
