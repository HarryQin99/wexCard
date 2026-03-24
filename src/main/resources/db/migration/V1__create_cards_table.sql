CREATE TABLE cards (
    id UUID PRIMARY KEY,
    credit_limit_in_cents BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
