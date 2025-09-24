CREATE TABLE dates_balance
(
    id      BIGSERIAL PRIMARY KEY,
    balance NUMERIC(19, 4) NOT NULL,
    date    DATE           NOT NULL UNIQUE
);