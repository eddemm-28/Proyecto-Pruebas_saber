# ADR-009 · Revisión por pares como servicio de dominio

**Estado.** Aceptada.

**Contexto.** Asignación, evaluaciones, decisión y auditoría tienen un ciclo propio y deben conservarse por ronda.

**Decisión.** `review-service` usa puertos y adaptadores con PostgreSQL propio. RabbitMQ comunica el envío y el resultado de revisión. El outbox enlaza cada resultado persistido con su publicación posterior.

**Alternativas.** Añadir la ronda directamente a Preguntas o invocar una aprobación remota síncrona desde Revisión.

**Consecuencias.** Cada servicio controla su modelo y sus migraciones. El estado de la pregunta alcanza consistencia eventual tras la decisión. El historial permite reconstruir las decisiones de revisión.
