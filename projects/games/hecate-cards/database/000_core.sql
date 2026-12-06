-- Core schema. Apply before 001_accounts_economy.sql.
CREATE TABLE IF NOT EXISTS players (
    id UUID PRIMARY KEY,
    username VARCHAR(32) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status VARCHAR(20) NOT NULL DEFAULT 'active'
        CHECK (status IN ('active', 'suspended', 'closed'))
);

CREATE TABLE IF NOT EXISTS matches (
    id UUID PRIMARY KEY,
    state JSONB NOT NULL,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'main'
        CHECK (status IN ('main', 'finished', 'cancelled')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS match_actions (
    match_id UUID NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    action_id VARCHAR(128) NOT NULL,
    actor_id UUID NOT NULL REFERENCES players(id),
    payload JSONB NOT NULL,
    events JSONB NOT NULL,
    resulting_version BIGINT NOT NULL CHECK (resulting_version > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (match_id, action_id)
);

CREATE INDEX IF NOT EXISTS idx_matches_status_created
    ON matches(status, created_at);

CREATE INDEX IF NOT EXISTS idx_match_actions_actor_created
    ON match_actions(actor_id, created_at);

-- Production repository locks the matches row with SELECT ... FOR UPDATE.
-- State update and action-log insert commit in the same transaction.
