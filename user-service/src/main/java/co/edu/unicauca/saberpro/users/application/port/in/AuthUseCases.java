package co.edu.unicauca.saberpro.users.application.port.in;

import co.edu.unicauca.saberpro.users.application.dto.LoginResult;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;

/** Puerto de entrada: registro (RF-01) e inicio de sesion (RF-02). */
public interface AuthUseCases {

    UserAccount register(String login, String fullName, String email, String rawPassword);

    LoginResult login(String login, String rawPassword, String ip, String clientAgent);

    TokenPair refresh(String refreshToken);
}
