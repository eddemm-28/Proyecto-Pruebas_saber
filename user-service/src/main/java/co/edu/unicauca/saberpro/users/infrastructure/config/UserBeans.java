package co.edu.unicauca.saberpro.users.infrastructure.config;

import co.edu.unicauca.saberpro.users.application.port.in.AuthUseCases;
import co.edu.unicauca.saberpro.users.application.port.in.UserAdminUseCases;
import co.edu.unicauca.saberpro.users.application.port.out.AuditLog;
import co.edu.unicauca.saberpro.users.application.port.out.IdentityProvider;
import co.edu.unicauca.saberpro.users.application.port.out.UserAccountRepository;
import co.edu.unicauca.saberpro.users.application.service.AuthService;
import co.edu.unicauca.saberpro.users.application.service.UserAdminService;
import co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak.KeycloakIdentityProvider;
import co.edu.unicauca.saberpro.users.infrastructure.identity.keycloak.KeycloakProperties;
import co.edu.unicauca.saberpro.users.infrastructure.identity.local.LocalIdentityProvider;
import co.edu.unicauca.saberpro.users.infrastructure.identity.local.LocalKeys;
import co.edu.unicauca.saberpro.users.infrastructure.persistence.repository.LocalCredentialJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.RestClient;

/**
 * Aqui se arma el hexagono: los casos de uso son clases sin Spring y reciben sus puertos de salida.
 * El adaptador de identidad se escoge con idp.provider (keycloak por defecto, local para el despliegue pequeno).
 */
@Configuration

public class UserBeans {

    @Bean
    AuthUseCases authUseCases(UserAccountRepository users, IdentityProvider idp, AuditLog audit,
                              PlatformTransactionManager tx) {
        return TransactionalPorts.wrap(AuthUseCases.class, new AuthService(users, idp, audit), tx);
    }

    @Bean
    UserAdminUseCases userAdminUseCases(UserAccountRepository users, IdentityProvider idp, AuditLog audit,
                                        PlatformTransactionManager tx) {
        return TransactionalPorts.wrap(UserAdminUseCases.class, new UserAdminService(users, idp, audit), tx);
    }

    @Bean
    @ConditionalOnProperty(name = "idp.provider", havingValue = "keycloak", matchIfMissing = true)
    IdentityProvider keycloakIdentityProvider(KeycloakProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);
        return new KeycloakIdentityProvider(props, RestClient.builder().requestFactory(factory));
    }

    @Bean
    @ConditionalOnProperty(name = "idp.provider", havingValue = "local")
    LocalKeys localKeys() {
        return new LocalKeys();
    }

    @Bean
    @ConditionalOnProperty(name = "idp.provider", havingValue = "local")
    IdentityProvider localIdentityProvider(LocalCredentialJpaRepository credentials, PasswordEncoder encoder,
                                           LocalKeys keys,
                                           @Value("${idp.local.issuer:saberpro-local}") String issuer,
                                           @Value("${idp.local.token-minutes:120}") long minutes) {
        return new LocalIdentityProvider(credentials, encoder, keys, issuer, minutes * 60);
    }

    /** RNF-08: BCrypt, solo lo usa el proveedor local. */
    @Bean
    PasswordEncoder passwordEncoder(@Value("${security.bcrypt-strength:10}") int strength) {
        return new BCryptPasswordEncoder(strength);
    }
}
