CREATE TABLE order_servuice.outbox_events (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id VARCHAR(25) NOT NULL,
    topic VARCHAR(25) NOT NULL,
    event_type VARCHAR(25) NOT  NULL,
    payload TEXT NOT NULL,
    status,
    retry_count INT,
    created_at TIMESTAMPZ,
    sent_at TIMESTAMPZ
)