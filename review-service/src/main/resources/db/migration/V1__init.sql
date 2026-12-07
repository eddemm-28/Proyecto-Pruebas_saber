-- db_reviews · review-service (Corte 3, HU05: RF-16 a RF-20)

CREATE TABLE review_rounds (
    id                UUID          PRIMARY KEY,
    question_id       UUID          NOT NULL,
    question_code     VARCHAR(20)   NOT NULL,
    author_id         UUID          NOT NULL,
    round             INT           NOT NULL,
    status            VARCHAR(25)   NOT NULL,
    question_snapshot JSONB         NOT NULL,
    assigned_by       VARCHAR(50)   NULL,
    created_at        TIMESTAMPTZ   NOT NULL,
    started_at        TIMESTAMPTZ   NULL,
    outcome           VARCHAR(20)   NULL,
    decision_reason   VARCHAR(2000) NULL,
    decision_rule     VARCHAR(30)   NULL,
    average_score     DOUBLE PRECISION NULL,
    decided_by        VARCHAR(50)   NULL,
    decided_at        TIMESTAMPTZ   NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_review_question_round UNIQUE (question_id, round),
    CONSTRAINT ck_review_status CHECK (status IN ('PENDIENTE_ASIGNACION','EN_CURSO','PENDIENTE_DECISION',
                                                  'APROBADA','RECHAZADA'))
);
CREATE INDEX ix_review_status ON review_rounds (status, created_at);
CREATE INDEX ix_review_question ON review_rounds (question_id, round);
-- solo puede haber una ronda abierta por pregunta
CREATE UNIQUE INDEX uk_review_open_round ON review_rounds (question_id)
    WHERE status IN ('PENDIENTE_ASIGNACION','EN_CURSO','PENDIENTE_DECISION');

CREATE TABLE review_assignments (
    id             BIGSERIAL    PRIMARY KEY,
    review_id      UUID         NOT NULL REFERENCES review_rounds (id) ON DELETE CASCADE,
    reviewer_id    UUID         NOT NULL,
    reviewer_login VARCHAR(50)  NOT NULL,
    assigned_at    TIMESTAMPTZ  NOT NULL,
    verdict        VARCHAR(10)  NULL,
    scores         JSONB        NULL,
    observations   JSONB        NULL,
    average_score  DOUBLE PRECISION NULL,
    submitted_at   TIMESTAMPTZ  NULL,
    CONSTRAINT uk_assignment UNIQUE (review_id, reviewer_id),
    CONSTRAINT ck_assignment_verdict CHECK (verdict IS NULL OR verdict IN ('APRUEBA','RECHAZA'))
);
CREATE INDEX ix_assignment_reviewer ON review_assignments (reviewer_id);

CREATE TABLE review_audit (
    id          BIGSERIAL     PRIMARY KEY,
    review_id   UUID          NOT NULL REFERENCES review_rounds (id),
    action      VARCHAR(20)   NOT NULL,
    actor_login VARCHAR(50)   NOT NULL,
    detail      VARCHAR(1000) NULL,
    at          TIMESTAMPTZ   NOT NULL
);
CREATE INDEX ix_review_audit ON review_audit (review_id, at);

CREATE TABLE processed_events (
    event_id     UUID        PRIMARY KEY,
    event_type   VARCHAR(50) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE outbox_events (
    id            UUID         PRIMARY KEY,
    aggregate_id  UUID         NOT NULL,
    event_type    VARCHAR(50)  NOT NULL,
    routing_key   VARCHAR(100) NOT NULL,
    payload       JSONB        NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    published_at  TIMESTAMPTZ  NULL,
    attempts      INT          NOT NULL DEFAULT 0,
    last_error    VARCHAR(500) NULL
);
CREATE INDEX ix_outbox_pending ON outbox_events (created_at) WHERE published_at IS NULL;
