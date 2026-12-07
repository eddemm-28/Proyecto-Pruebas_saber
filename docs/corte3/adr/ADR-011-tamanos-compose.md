# ADR-011 · Despliegues Docker Compose por tamaño

**Estado.** Aceptada.

**Contexto.** La demostración local necesita tres perfiles con distinta infraestructura.

**Decisión.** Usar un Compose base con identidad local, un archivo adicional para Keycloak y otro para Nginx y dos réplicas del gateway. Conservar una instancia de cada servicio de dominio para evitar relays de outbox concurrentes en esta configuración.

**Alternativas.** Mantener tres archivos completos independientes o emplear un orquestador multinodo.

**Consecuencias.** Los tres perfiles comparten configuración y código. Escalar la entrada añade tolerancia al reinicio de una réplica. Las bases de datos, RabbitMQ y el host siguen siendo puntos únicos de fallo.
