package co.edu.unicauca.saberpro.users.application.dto;

import co.edu.unicauca.saberpro.users.domain.model.Role;

/** Datos para crear la identidad en el IdP. La contrasena solo pasa por aqui, no se guarda en la app. */
public record NewIdentity(String login, String email, String fullName, String password, Role role) {

    @Override
    public String toString() {
        return "NewIdentity[login=" + login + ", email=" + email + ", role=" + role + "]";
    }
}
