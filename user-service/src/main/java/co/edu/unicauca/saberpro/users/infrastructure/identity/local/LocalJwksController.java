package co.edu.unicauca.saberpro.users.infrastructure.identity.local;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Publica la clave publica del proveedor local para que el gateway y los servicios verifiquen la firma. */
@RestController
@ConditionalOnProperty(name = "idp.provider", havingValue = "local")
public class LocalJwksController {

    private final LocalKeys keys;

    public LocalJwksController(LocalKeys keys) {
        this.keys = keys;
    }

    @GetMapping("/oauth2/jwks")
    public Map<String, Object> jwks() {
        return keys.publicJwkSet().toJSONObject();
    }
}
