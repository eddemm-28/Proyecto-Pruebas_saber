# Banco de Preguntas Saber Pro · Corte 3

Universidad del Cauca, FIET, Ingeniería de Sistemas, Ingeniería de Software II.

El cliente Swing se conecta al API Gateway. Los cinco servicios de dominio administran usuarios, preguntas, rondas de revisión, simulacros y seguimiento. Cada servicio tiene su PostgreSQL. RabbitMQ comunica el ciclo de revisión y los resultados de simulacros. En mediano y grande, Keycloak emite los tokens RS256.

## Arranque rápido en PowerShell

```powershell
Copy-Item .env.example .env
docker compose -p saberpro-peq up -d --build
docker compose -p saberpro-peq ps
mvn -pl swing-client -am package
java -jar swing-client/target/swing-client-3.0.0-SNAPSHOT.jar
```

Configure las credenciales iniciales en `.env` antes de arrancar. El gateway predeterminado es `http://localhost:8080`. En Swing, un administrador puede asignar revisores y resolver rondas que requieren decisión. Los revisores completan el formulario desde «Mis revisiones». El banco muestra el historial por pregunta.

## Documentación y pruebas

- [Documentación del Corte 3](docs/corte3/README.md) y [despliegues pequeño, mediano y grande](docs/corte3/despliegue.md).
- `mvn verify` compila el reactor y ejecuta pruebas unitarias y de integración. Las pruebas con Testcontainers requieren Docker.
- [Documentación histórica del Corte 2](docs/corte2/README.md).
