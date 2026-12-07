package co.edu.unicauca.saberpro.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;

import java.util.Collection;

/** Convierte los roles del token en autoridades ROLE_X para poder usar hasRole(...). */
public class RolesAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        return TokenClaims.roles(jwt).stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.name()))
                .toList();
    }

    public static JwtAuthenticationConverter servlet() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new RolesAuthoritiesConverter());
        converter.setPrincipalClaimName(TokenClaims.USERNAME);
        return converter;
    }

    public static ReactiveJwtAuthenticationConverterAdapter reactive() {
        return new ReactiveJwtAuthenticationConverterAdapter(servlet());
    }
}
