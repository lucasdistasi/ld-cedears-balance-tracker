CREATE TABLE cedear_transaction_idempotency
(
    idempotency_key     VARCHAR(255) PRIMARY KEY,
    request_fingerprint CHAR(64)     NOT NULL,
    created_at          TIMESTAMP    NOT NULL
);

CREATE INDEX idx_cedear_transaction_idempotency_created_at ON cedear_transaction_idempotency (created_at);
