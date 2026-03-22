-- workflow_status: shared workflow read model (PostgreSQL, H2 in PostgreSQL compatibility mode).
CREATE TABLE IF NOT EXISTS workflow_status (
    basket_name VARCHAR(256) NOT NULL PRIMARY KEY,
    phase VARCHAR(32) NOT NULL,
    detail VARCHAR(1024),
    last_success_at TIMESTAMP WITH TIME ZONE,
    last_attempt_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);
