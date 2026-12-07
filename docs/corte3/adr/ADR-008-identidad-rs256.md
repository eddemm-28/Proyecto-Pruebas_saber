# ADR-008 · Identidad con RS256 y JWKS

**Estado.** Aceptada. Actualiza ADR-006 del Corte 2.

**Contexto.** El gateway y los servicios deben autenticar tokens sin compartir material privado de firma. El entorno pequeño necesita funcionar con menos infraestructura.

**Decisión.** `user-service` delega a `IdentityProvider`. El adaptador local guarda credenciales BCrypt y firma RS256 con una clave local. En mediano y grande Keycloak autentica y emite tokens. Los validadores consultan JWKS y comprueban el emisor configurado. El cliente Swing conserva la API de autenticación del gateway.

**Alternativas.** Mantener HS256 con secreto en todos los servicios, o exigir Keycloak en todos los tamaños.

**Consecuencias.** La firma queda bajo control del proveedor. En pequeño el reinicio genera otra clave y requiere iniciar sesión otra vez. Las cuentas de cada tamaño viven en sus propios volúmenes.
