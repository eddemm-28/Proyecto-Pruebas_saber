-- Corte 3: el question-service ahora consume eventos del review-service (HU05).
-- Tabla para no aplicar dos veces el mismo evento (la entrega de RabbitMQ es at-least-once).

CREATE TABLE processed_events (
    event_id     UUID        PRIMARY KEY,
    event_type   VARCHAR(50) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);
