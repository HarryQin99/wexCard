CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    card_id UUID NOT NULL REFERENCES cards(id),
    description VARCHAR(50) NOT NULL,
    transaction_date DATE NOT NULL,
    amount_in_cents BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_transactions_card_id ON transactions(card_id);
