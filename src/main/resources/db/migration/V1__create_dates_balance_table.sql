CREATE TABLE dates_balance
(
    id          UUID PRIMARY KEY,
    balance     NUMERIC(19, 4) NOT NULL,
    usd_balance NUMERIC(19, 4) NOT NULL,
    date        DATE           NOT NULL UNIQUE
);
