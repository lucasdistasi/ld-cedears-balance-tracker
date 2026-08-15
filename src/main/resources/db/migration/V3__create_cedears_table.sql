CREATE TABLE cedears
(
    id        UUID PRIMARY KEY,
    ticker    VARCHAR(12) NOT NULL,
    quantity  BIGINT      NOT NULL,
    broker_id UUID        NOT NULL,
    CONSTRAINT fk_cedears_broker
        FOREIGN KEY (broker_id)
            REFERENCES brokers (id)
            ON DELETE RESTRICT
);
