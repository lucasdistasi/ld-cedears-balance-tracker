CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE cedears
(
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticker    VARCHAR(12) NOT NULL,
    quantity  BIGINT      NOT NULL,
    broker_id BIGINT      NOT NULL,
    CONSTRAINT fk_broker
        FOREIGN KEY (broker_id)
            REFERENCES brokers (id)
            ON DELETE CASCADE
);