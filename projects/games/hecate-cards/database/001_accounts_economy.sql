-- HÉCATE CARDS: esquema inicial PostgreSQL.
-- Aplicar solo después de crear players y revisar migraciones en un entorno de prueba.
-- No almacena contraseñas en claro ni tokens de sesión en claro.

CREATE TABLE IF NOT EXISTS user_accounts (
    player_id UUID PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    account_status VARCHAR(20) NOT NULL DEFAULT 'active'
        CHECK (account_status IN ('active', 'locked', 'suspended', 'closed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS user_roles (
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    role VARCHAR(30) NOT NULL
        CHECK (role IN ('player', 'moderator', 'content_manager', 'admin', 'owner')),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    granted_by UUID REFERENCES players(id),
    PRIMARY KEY (player_id, role)
);

CREATE TABLE IF NOT EXISTS user_sessions (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    refresh_token_hash TEXT NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_sessions_player
    ON user_sessions(player_id);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    token_hash TEXT NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS account_audit_log (
    id UUID PRIMARY KEY,
    actor_id UUID REFERENCES players(id),
    target_id UUID REFERENCES players(id),
    action VARCHAR(80) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS player_wallets (
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    currency VARCHAR(30) NOT NULL
        CHECK (currency IN ('moon_shards', 'ancient_gold', 'premium_crystals')),
    balance BIGINT NOT NULL DEFAULT 0 CHECK (balance >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (player_id, currency)
);

CREATE TABLE IF NOT EXISTS wallet_ledger (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    currency VARCHAR(30) NOT NULL,
    amount BIGINT NOT NULL CHECK (amount <> 0),
    reason VARCHAR(80) NOT NULL,
    reference_id VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (player_id, currency, reason, reference_id)
);

CREATE TABLE IF NOT EXISTS purchases (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL REFERENCES players(id),
    provider VARCHAR(30) NOT NULL
        CHECK (provider IN ('shopify', 'google_play')),
    provider_order_id VARCHAR(200) NOT NULL,
    product_id VARCHAR(120) NOT NULL,
    amount_minor_units BIGINT NOT NULL CHECK (amount_minor_units >= 0),
    currency CHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL
        CHECK (status IN ('pending', 'confirmed', 'refunded', 'revoked', 'failed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (provider, provider_order_id)
);

CREATE TABLE IF NOT EXISTS webhook_deliveries (
    provider VARCHAR(30) NOT NULL,
    delivery_id VARCHAR(200) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (provider, delivery_id)
);

-- La concesión de contenido se registra una sola vez por compra y artículo.
CREATE TABLE IF NOT EXISTS purchase_entitlements (
    purchase_id UUID NOT NULL REFERENCES purchases(id),
    player_id UUID NOT NULL REFERENCES players(id),
    item_id VARCHAR(120) NOT NULL,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (purchase_id, item_id)
);

-- Importante:
-- * Las actualizaciones de wallet, ledger y recompensas deben ser transacciones atómicas.
-- * Los webhooks deben verificar firma sobre el cuerpo bruto antes de procesarse.
-- * Los reintentos deben ser idempotentes.
-- * Los reembolsos requieren un flujo explícito de revocación/auditoría.
-- * Este archivo depende de players(id), que debe existir previamente.
