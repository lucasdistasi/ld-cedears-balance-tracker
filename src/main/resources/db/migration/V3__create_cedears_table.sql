CREATE TABLE cedears
(
    id        UUID PRIMARY KEY,
    ticker    VARCHAR(12) NOT NULL,
    quantity  BIGINT      NOT NULL,
    broker_id UUID        NOT NULL,
    version   BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT fk_cedears_broker
        FOREIGN KEY (broker_id)
            REFERENCES brokers (id)
            ON DELETE RESTRICT,
    CONSTRAINT uq_cedears_ticker_broker
        UNIQUE (ticker, broker_id),
    CONSTRAINT ck_cedears_quantity_non_negative
        CHECK (quantity >= 0)
);

CREATE INDEX idx_cedears_broker_id ON cedears (broker_id);
