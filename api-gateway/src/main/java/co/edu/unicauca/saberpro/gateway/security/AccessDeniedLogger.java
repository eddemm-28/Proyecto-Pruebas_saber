package co.edu.unicauca.saberpro.gateway.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Deja rastro de los intentos rechazados (401 y 403) con la IP de origen. */
@Component
public class AccessDeniedLogger implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger("security.access");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return chain.filter(exchange).doFinally(s -> {
            var status = exchange.getResponse().getStatusCode();
            if (status != null && (status.value() == HttpStatus.UNAUTHORIZED.value()
                    || status.value() == HttpStatus.FORBIDDEN.value())) {
                var remote = exchange.getRequest().getRemoteAddress();
                log.warn("RECHAZADO {} {} {} desde {}", status.value(), exchange.getRequest().getMethod(),
                        exchange.getRequest().getPath().value(), remote == null ? "?" : remote.getAddress().getHostAddress());
            }
        });
    }
}
