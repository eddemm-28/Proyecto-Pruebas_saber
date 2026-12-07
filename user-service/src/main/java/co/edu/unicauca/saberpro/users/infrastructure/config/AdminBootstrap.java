package co.edu.unicauca.saberpro.users.infrastructure.config;

import co.edu.unicauca.saberpro.users.application.dto.NewIdentity;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Crea el administrador inicial si no hay ninguno activo. Las credenciales salen de variables de
 * entorno. Si Keycloak todavia esta arrancando se reintenta unas veces antes de rendirse.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserAccountRepository users;
    private final IdentityProvider idp;
    private final String login;
    private final String password;
    private final String email;
    private final int attempts;

    public AdminBootstrap(UserAccountRepository users, IdentityProvider idp,
                          @Value("${security.bootstrap-admin.login}") String login,
                          @Value("${security.bootstrap-admin.password}") String password,
                          @Value("${security.bootstrap-admin.email}") String email,
                          @Value("${security.bootstrap-admin.attempts:20}") int attempts) {
        this.users = users;
        this.idp = idp;
        this.login = login;
        this.password = password;
        this.email = email;
        this.attempts = attempts;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        if (users.countActiveAdmins() > 0 || users.existsByLogin(login)) {
            return;
        }
        for (int i = 1; i <= attempts; i++) {
            try {
                UUID id = idp.findIdByLogin(login).orElseGet(() -> idp.createIdentity(
                        new NewIdentity(login, email, "Administrador del sistema", password, Role.ADMINISTRADOR)));
                users.save(UserAccount.create(id, login, "Administrador del sistema", email, Role.ADMINISTRADOR));
                log.warn("Administrador inicial '{}' creado en el IdP '{}'. Cambie la contraseña por defecto.", login, idp.name());
                return;
            } catch (IdentityProvider.IdentityProviderUnavailableException e) {
                log.info("El IdP '{}' aún no responde (intento {}/{}): {}", idp.name(), i, attempts, e.getMessage());
                Thread.sleep(3000);
            }
        }
        log.error("No se pudo crear el administrador inicial: el IdP no respondió");
    }
}
