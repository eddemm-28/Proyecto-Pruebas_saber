# Despliegue local del Corte 3

Se requiere Docker Compose 2.24.4+ para la variante grande, Java 17 para abrir Swing y Maven 3.9 para compilarlo. Ejecute desde la raíz. Copie `.env.example` a `.env` y cambie las contraseñas de ejemplo. El usuario inicial se configura con `ADMIN_LOGIN` y `ADMIN_PASSWORD`.

| Tamaño | Comando | Identidad y topología |
|---|---|---|
| Pequeño | `docker compose -p saberpro-peq up -d --build` | Una instancia de cada servicio, PostgreSQL por servicio, RabbitMQ y proveedor local RS256. |
| Mediano | `docker compose -p saberpro-med -f docker-compose.yml -f docker-compose.medium.yml up -d --build` | Mismos servicios con Keycloak y su propia base PostgreSQL. |
| Grande | `docker compose -p saberpro-gra -f docker-compose.yml -f docker-compose.medium.yml -f docker-compose.large.yml up -d --build` | Nginx distribuye tráfico entre dos gateways. Las bases, el broker y los servicios de dominio siguen en un solo host. |

Ejecute un tamaño a la vez porque comparten puertos. Consulte `ps` y detenga con `down` usando los mismos archivos y nombre de proyecto. Los volúmenes conservan bases y realm. El importador inicial de Keycloak usa `KEYCLOAK_CLIENT_SECRET` al crear el realm. Cambiar la variable después requiere actualizar también el secreto del cliente en el realm existente. El perfil grande permite escalar la entrada, con disponibilidad limitada por el único host y las instancias de datos compartidas.

El gateway escucha en `http://localhost:8080`. La consola RabbitMQ usa `http://localhost:15672`. Para Swing, ejecute `mvn -pl swing-client -am package` y `java -jar swing-client/target/swing-client-3.0.0-SNAPSHOT.jar`. El gateway se puede configurar mediante `SABERPRO_API_URL`. Use `mvn verify` para el reactor completo con Docker activo.
