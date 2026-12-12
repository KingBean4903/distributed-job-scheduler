CREATE TABLE outbox_events (
	id UUID PRIMARY KEY,
	topic VARCHAR(255) NOT NULL,
	event_key VARCHAR(100) NOT NULL,
	event_type VARCHAR(255) NOT NULL,
	payload TEXT NOT NULL,
	status VARCHAR(30) NOT NULL,
	attempts INTEGER NOT NULL DEFAULT 0,
	next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,
	last_error TEXT,
	created_at TIMESTAMP WITH TIME ZONE NOT NULL,
	published_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_outbox_pending
ON  outbox_events(status, next_attempt_at);