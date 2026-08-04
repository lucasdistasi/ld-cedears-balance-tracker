ALTER TABLE cedears
    ADD CONSTRAINT uq_cedears_ticker_broker UNIQUE (ticker, broker_id);
