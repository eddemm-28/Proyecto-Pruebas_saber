package co.edu.unicauca.saberpro.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Registro de accesos (tactica Log & Audit): quien pidio que ruta y con que resultado.
 * Va a un logger propio ("security.access") para poder mandarlo a otro archivo o a un SIEM.
 * Los 401/403 los escribe el AccessDeniedLogger porque esos no llegan a las rutas.
 */
@Component
public class AccessLogGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger access = LoggerFactory.getLogger("security.access");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.nanoTime();
        return chain.filter(exchange).doFinally(signal -> {
            var req = exchange.getRequest();
            HttpStatusCode status = exchange.getResponse().getStatusCode();
            access.info("user={} role={} {} {} -> {} ({} ms) cid={}",
                    header(exchange, UserHeadersGlobalFilter.USER_LOGIN),
                    header(exchange, UserHeadersGlobalFilter.USER_ROLE),
                    req.getMethod(), req.getPath().value(),
                    status == null ? "-" : status.value(),
                    (System.nanoTime() - start) / 1_000_000,
                    header(exchange, UserHeadersGlobalFilter.CORRELATION_ID));
        });
    }

    private static String header(ServerWebExchange exchange, String name) {
        String v = exchange.getRequest().getHeaders().getFirst(name);
        return v == null ? "anonimo" : v;
    }

    @Override
    public int getOrder() {
        // despues de UserHeadersGlobalFilter para ver las cabeceras ya reescritas
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
