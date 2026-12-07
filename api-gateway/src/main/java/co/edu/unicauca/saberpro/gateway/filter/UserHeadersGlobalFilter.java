package co.edu.unicauca.saberpro.gateway.filter;

import co.edu.unicauca.saberpro.security.TokenClaims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;

/**
 * Quita las cabeceras X-User-* que mande el cliente (para que nadie se haga pasar por otro)
 * y las vuelve a poner con los datos del token ya validado. Tambien asegura un X-Correlation-Id.
 */
@Component
public class UserHeadersGlobalFilter implements GlobalFilter, Ordered {

    public static final String USER_ID = "X-User-Id";
    public static final String USER_LOGIN = "X-User-Login";
    public static final String USER_ROLE = "X-User-Role";
    public static final String CORRELATION_ID = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID);
        String cid = (incoming == null || incoming.isBlank()) ? UUID.randomUUID().toString() : incoming;

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(auth -> Optional.of(((JwtAuthenticationToken) auth).getToken()))
                .defaultIfEmpty(Optional.empty())
                .flatMap(jwt -> chain.filter(withHeaders(exchange, cid, jwt.orElse(null))));
    }

    private ServerWebExchange withHeaders(ServerWebExchange exchange, String cid, Jwt jwt) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(exchange.getRequest().getHeaders());
        headers.remove(USER_ID);
        headers.remove(USER_LOGIN);
        headers.remove(USER_ROLE);
        headers.set(CORRELATION_ID, cid);
        if (jwt != null) {
            headers.set(USER_ID, jwt.getSubject());
            setIfPresent(headers, USER_LOGIN, TokenClaims.login(jwt));
            setIfPresent(headers, USER_ROLE, TokenClaims.primaryRole(jwt));
        }
        ServerHttpRequest request = new ServerHttpRequestDecorator(exchange.getRequest()) {
            @Override
            public HttpHeaders getHeaders() {
                return HttpHeaders.readOnlyHttpHeaders(headers);
            }
        };
        exchange.getResponse().getHeaders().set(CORRELATION_ID, cid);
        return exchange.mutate().request(request).build();
    }

    private static void setIfPresent(HttpHeaders h, String name, String value) {
        if (value != null) {
            h.set(name, value);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}

