package co.edu.unicauca.saberpro.users.application.service;

import co.edu.unicauca.saberpro.users.application.dto.LoginResult;
import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.dto.TokenPair;
import co.edu.unicauca.saberpro.users.application.port.in.AuthUseCases;
import co.edu.unicauca.saberpro.users.application.port.out.AuditLog;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider.IdentityProviderUnavailableException;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider.InvalidCredentialsException;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.domain.exception.UserException;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt;
import co.edu.unicauca.saberpro.users.domain.model.LoginAttempt.FailureReason;
import co.edu.unicauca.saberpro.users.domain.model.PasswordPolicy;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Registro e inicio de sesion. La verificacion de la contrasena la hace el proveedor de identidad;
 * aqui se valida el perfil, se revisa que la cuenta este activa y se audita cada intento.
 */
public class AuthService implements AuthUseCases {

    private static final Pattern LOGIN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final UserAccountRepository users;
    private final IdentityProvider idp;
    private final AuditLog audit;

    public AuthService(UserAccountRepository users, IdentityProvider idp, AuditLog audit) {
        this.users = users;
        this.idp = idp;
        this.audit = audit;
    }

    /** Toda cuenta nueva nace como ESTUDIANTE; los demas roles los asigna un administrador. */
    @Override
    public UserAccount register(String login, String fullName, String email, String rawPassword) {
        List<String> errors = new ArrayList<>();
        if (login == null || !LOGIN.matcher(login.trim()).matches()) {
            errors.add("El login debe tener entre 3 y 50 caracteres (letras, números, punto, guion o guion bajo).");
        }
        if (fullName == null || fullName.isBlank() || fullName.trim().length() > 120) {
            errors.add("El nombre completo es obligatorio (máximo 120 caracteres).");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            errors.add("El correo electrónico no es válido.");
        }
        errors.addAll(PasswordPolicy.validate(rawPassword));
        if (!errors.isEmpty()) {
            throw UserException.validation(errors);
        }
        if (users.existsByLogin(login.trim())) {
            throw UserException.conflict("El nombre de usuario (login) ya existe.");
        }
        if (users.existsByEmail(email.trim())) {
            throw UserException.conflict("El correo electrónico ya está registrado.");
        }

        UUID id = idp.createIdentity(new NewIdentity(login.trim(), email.trim().toLowerCase(), fullName.trim(),
                rawPassword, Role.ESTUDIANTE));
        try {
            return users.save(UserAccount.create(id, login, fullName, email, Role.ESTUDIANTE));
        } catch (RuntimeException e) {
            // si el perfil no se pudo guardar, no se deja una identidad huerfana en el IdP
            idp.deleteIdentity(id);
            throw e;
        }
    }

    @Override
    public LoginResult login(String login, String rawPassword, String ip, String clientAgent) {
        String attempted = login == null ? "" : login.trim();
        Optional<UserAccount> found = users.findByLogin(attempted);
        if (found.isEmpty()) {
            audit.recordLogin(LoginAttempt.failure(null, attempted, FailureReason.USER_NOT_FOUND, ip, clientAgent));
            throw UserException.unauthorized("Usuario o contraseña incorrectos.");
        }
        UserAccount user = found.get();
        if (!user.isActive()) {
            audit.recordLogin(LoginAttempt.failure(user.getId(), attempted, FailureReason.USER_INACTIVE, ip, clientAgent));
            throw UserException.forbidden("El usuario está inactivo. Contacte al administrador.");
        }
        TokenPair tokens;
        try {
            tokens = idp.authenticate(user.getLogin(), rawPassword == null ? "" : rawPassword);
        } catch (InvalidCredentialsException e) {
            audit.recordLogin(LoginAttempt.failure(user.getId(), attempted, FailureReason.BAD_CREDENTIALS, ip, clientAgent));
            throw UserException.unauthorized("Usuario o contraseña incorrectos.");
        } catch (IdentityProviderUnavailableException e) {
            throw new UserException(UserException.Kind.UNAVAILABLE,
                    "El servicio de autenticación no está disponible. Intente en unos minutos.");
        }
        audit.recordLogin(LoginAttempt.success(user.getId(), attempted, ip, clientAgent));
        return new LoginResult(user, tokens);
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw UserException.unauthorized("Falta el refresh token.");
        }
        try {
            return idp.refresh(refreshToken);
        } catch (InvalidCredentialsException e) {
            throw UserException.unauthorized("La sesión expiró. Inicie sesión de nuevo.");
        }
    }
}
