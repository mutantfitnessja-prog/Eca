"""HÉCATE PET PvP MVP: authenticated human-vs-human queue and server-owned turns.

Only real players are matched. The server validates BASIC_ATTACK, ELEMENTAL_SKILL,
GUARD, SWITCH and SURRENDER, persists match state, handles reconnection and settles
competitive results. No PvE or bot battle queue is exposed.
"""
from __future__ import annotations

import hashlib
import hmac
import json
import math
import os
import re
import secrets
import sqlite3
import time
import uuid
from pathlib import Path
from typing import Annotated

import jwt
from fastapi import Depends, FastAPI, Header, HTTPException, Request, Response
from pydantic import BaseModel, ConfigDict, Field

DATA_HOME = Path(os.getenv("XDG_DATA_HOME", str(Path.home() / ".local" / "share")))
DB_PATH = os.getenv("HECATE_PVP_DB", str(DATA_HOME / "hecate-pet" / "hecate-pvp.sqlite3"))
JWT_SECRET = os.getenv("HECATE_PVP_JWT_SECRET", "")
JWT_ISSUER = "hecate-pet-pvp"
TOKEN_TTL_SECONDS = 3600
DISCONNECT_GRACE_SECONDS = 90
QUEUE_TICKET_TTL_SECONDS = 600
USERNAME_RE = re.compile(r"^[A-Za-z0-9_]{3,24}$")
CATALOG_PATH = Path(__file__).with_name("catalog.json")
CATALOG_DATA = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
CREATURES = {item["id"]: item for item in CATALOG_DATA["creatures"]}


def connect() -> sqlite3.Connection:
    # Keep local development data across restarts; /tmp is intentionally not used
    # as the implicit default because Android/container restarts may clear it.
    db_path = Path(DB_PATH).expanduser()
    db_path.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
    db = sqlite3.connect(str(db_path), timeout=10, isolation_level=None)
    try:
        os.chmod(db_path, 0o600)
    except OSError:
        # Some filesystems do not expose POSIX permissions; production must use
        # managed PostgreSQL and platform-level secret/storage controls.
        pass
    db.row_factory = sqlite3.Row
    db.execute("PRAGMA foreign_keys = ON")
    db.execute("PRAGMA journal_mode = WAL")
    return db


def init_db() -> None:
    with connect() as db:
        db.executescript("""
        CREATE TABLE IF NOT EXISTS players (
          id TEXT PRIMARY KEY, username TEXT NOT NULL UNIQUE COLLATE NOCASE,
          password_salt BLOB NOT NULL, password_hash BLOB NOT NULL,
          rating INTEGER NOT NULL DEFAULT 1000, created_at INTEGER NOT NULL,
          wins INTEGER NOT NULL DEFAULT 0, losses INTEGER NOT NULL DEFAULT 0,
          pvp_points INTEGER NOT NULL DEFAULT 0, matches_played INTEGER NOT NULL DEFAULT 0
        );
        CREATE TABLE IF NOT EXISTS auth_login_limits (
          key_hash TEXT PRIMARY KEY,
          window_started_at INTEGER NOT NULL,
          attempts INTEGER NOT NULL CHECK(attempts >= 0)
        );
        CREATE TABLE IF NOT EXISTS store_entitlements (
          id TEXT PRIMARY KEY,
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          product_id TEXT NOT NULL,
          provider TEXT NOT NULL,
          provider_transaction_id TEXT NOT NULL UNIQUE,
          status TEXT NOT NULL CHECK(status IN ('ACTIVE','REVOKED')),
          granted_at INTEGER NOT NULL,
          revoked_at INTEGER
        );
        CREATE INDEX IF NOT EXISTS idx_store_entitlements_player_status
          ON store_entitlements(player_id,status);
        CREATE TABLE IF NOT EXISTS player_inventory (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          item_id TEXT NOT NULL,
          quantity INTEGER NOT NULL CHECK(quantity >= 0),
          updated_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,item_id)
        );
        CREATE INDEX IF NOT EXISTS idx_player_inventory_player
          ON player_inventory(player_id);
        CREATE TABLE IF NOT EXISTS battle_pass_progress (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          season_id TEXT NOT NULL,
          season_xp INTEGER NOT NULL DEFAULT 0 CHECK(season_xp >= 0),
          updated_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,season_id)
        );
        CREATE TABLE IF NOT EXISTS battle_pass_claims (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          season_id TEXT NOT NULL,
          reward_id TEXT NOT NULL,
          claimed_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,season_id,reward_id)
        );
        CREATE TABLE IF NOT EXISTS mission_claims (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          period TEXT NOT NULL CHECK(period IN ('daily','weekly')),
          period_key TEXT NOT NULL,
          mission_id TEXT NOT NULL,
          claimed_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,period,period_key,mission_id)
        );
        CREATE INDEX IF NOT EXISTS idx_mission_claims_player_period
          ON mission_claims(player_id,period,period_key);
        CREATE TABLE IF NOT EXISTS queue (
          player_id TEXT PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
          joined_at INTEGER NOT NULL,
          mode TEXT NOT NULL DEFAULT '3v3' CHECK(mode IN ('1v1','3v3'))
        );
        CREATE TABLE IF NOT EXISTS player_mode_ratings (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          mode TEXT NOT NULL CHECK(mode IN ('1v1','3v3')),
          rating INTEGER NOT NULL DEFAULT 1000 CHECK(rating >= 0),
          wins INTEGER NOT NULL DEFAULT 0,
          losses INTEGER NOT NULL DEFAULT 0,
          matches_played INTEGER NOT NULL DEFAULT 0,
          updated_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,mode)
        );

        CREATE TABLE IF NOT EXISTS player_teams (
          player_id TEXT PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
          creature_ids_json TEXT NOT NULL,
          updated_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS player_mode_teams (
          player_id TEXT NOT NULL REFERENCES players(id) ON DELETE CASCADE,
          mode TEXT NOT NULL CHECK(mode IN ('1v1','3v3')),
          creature_ids_json TEXT NOT NULL,
          updated_at INTEGER NOT NULL,
          PRIMARY KEY(player_id,mode)
        );
        INSERT OR IGNORE INTO player_mode_teams(player_id,mode,creature_ids_json,updated_at)
          SELECT player_id,'3v3',creature_ids_json,updated_at FROM player_teams;
        CREATE TABLE IF NOT EXISTS matches (
          id TEXT PRIMARY KEY, player_a TEXT NOT NULL REFERENCES players(id),
          player_b TEXT NOT NULL REFERENCES players(id), state_json TEXT NOT NULL,
          created_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS actions (
          action_id TEXT PRIMARY KEY, match_id TEXT NOT NULL REFERENCES matches(id),
          player_id TEXT NOT NULL REFERENCES players(id), result_json TEXT NOT NULL,
          request_json TEXT NOT NULL DEFAULT ''
        );
        CREATE TABLE IF NOT EXISTS settlements (
          match_id TEXT PRIMARY KEY REFERENCES matches(id),
          winner_id TEXT NOT NULL REFERENCES players(id),
          loser_id TEXT NOT NULL REFERENCES players(id),
          winner_rating_delta INTEGER NOT NULL, loser_rating_delta INTEGER NOT NULL,
          winner_points INTEGER NOT NULL, loser_points INTEGER NOT NULL,
          settled_at INTEGER NOT NULL
        );
        CREATE INDEX IF NOT EXISTS idx_queue_joined_at_player ON queue(joined_at,player_id);
        CREATE INDEX IF NOT EXISTS idx_matches_player_a_created ON matches(player_a,created_at DESC);
        CREATE INDEX IF NOT EXISTS idx_matches_player_b_created ON matches(player_b,created_at DESC);
        CREATE INDEX IF NOT EXISTS idx_actions_match_id ON actions(match_id);
        CREATE INDEX IF NOT EXISTS idx_settlements_winner_time ON settlements(winner_id,settled_at);
        CREATE INDEX IF NOT EXISTS idx_settlements_loser_time ON settlements(loser_id,settled_at);
        """)
        queue_columns = {row["name"] for row in db.execute("PRAGMA table_info(queue)")}
        if "mode" not in queue_columns:
            db.execute("ALTER TABLE queue ADD COLUMN mode TEXT NOT NULL DEFAULT '3v3'")
        db.execute("CREATE INDEX IF NOT EXISTS idx_queue_mode_joined ON queue(mode,joined_at,player_id)")
        # Backfill legacy competitive ratings into the original 3v3 ladder.
        db.execute(
            "INSERT OR IGNORE INTO player_mode_ratings(player_id,mode,rating,wins,losses,matches_played,updated_at) "
            "SELECT id,'3v3',rating,wins,losses,matches_played,created_at FROM players"
        )
        db.execute(
            "INSERT OR IGNORE INTO player_mode_ratings(player_id,mode,rating,updated_at) "
            "SELECT id,'1v1',1000,created_at FROM players"
        )
        player_columns = {row["name"] for row in db.execute("PRAGMA table_info(players)")}
        for column, definition in (
            ("wins", "INTEGER NOT NULL DEFAULT 0"),
            ("losses", "INTEGER NOT NULL DEFAULT 0"),
            ("pvp_points", "INTEGER NOT NULL DEFAULT 0"),
            ("matches_played", "INTEGER NOT NULL DEFAULT 0"),
        ):
            if column not in player_columns:
                db.execute(f"ALTER TABLE players ADD COLUMN {column} {definition}")
        action_columns = {row["name"] for row in db.execute("PRAGMA table_info(actions)")}
        if "request_json" not in action_columns:
            db.execute("ALTER TABLE actions ADD COLUMN request_json TEXT NOT NULL DEFAULT ''")


def password_digest(password: str, salt: bytes) -> bytes:
    return hashlib.scrypt(password.encode("utf-8"), salt=salt, n=2**14, r=8, p=1, dklen=32)


def issue_token(player_id: str) -> str:
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada: define HECATE_PVP_JWT_SECRET (mínimo 32 caracteres).")
    now = int(time.time())
    return jwt.encode({"sub": player_id, "iss": JWT_ISSUER, "iat": now, "exp": now + TOKEN_TTL_SECONDS}, JWT_SECRET, algorithm="HS256")


def current_player(authorization: Annotated[str | None, Header()] = None) -> str:
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Se requiere Bearer token.")
    try:
        claims = jwt.decode(authorization[7:], JWT_SECRET, algorithms=["HS256"], issuer=JWT_ISSUER)
        player_id = claims.get("sub")
        if not isinstance(player_id, str) or not player_id:
            raise ValueError("missing subject")
    except (jwt.PyJWTError, ValueError):
        raise HTTPException(401, "Token inválido o caducado.")
    with connect() as db:
        if not db.execute("SELECT 1 FROM players WHERE id=?", (player_id,)).fetchone():
            raise HTTPException(401, "Cuenta inexistente.")
    return player_id


Player = Annotated[str, Depends(current_player)]


class Credentials(BaseModel):
    model_config = ConfigDict(extra="forbid")
    username: str = Field(min_length=3, max_length=24, pattern=r"^[A-Za-z0-9_]+$")
    password: str = Field(min_length=10, max_length=128)


class ActionRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    actionId: str
    expectedRevision: int = Field(ge=0)
    type: str
    targetSlot: int | None = Field(default=None, ge=0, le=2)
    switchTo: int | None = Field(default=None, ge=0, le=2)


class TeamRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    creatureIds: list[str] = Field(min_length=1, max_length=3)

class BattlePassClaimRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    seasonId: str = Field(min_length=1, max_length=40, pattern=r"^[A-Za-z0-9_-]+$")
    tier: int = Field(ge=1, le=100)
    track: str = Field(default="FREE", pattern=r"^FREE$")

class MissionClaimRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    period: str = Field(pattern=r"^(daily|weekly)$")
    missionId: str = Field(min_length=1, max_length=40, pattern=r"^[a-z0-9_-]+$")


STORE_PRODUCTS = [
    {"id": "pass-premium", "name": "Pase Eclipse Premium", "category": "pass",
     "priceCents": 999, "currency": "EUR", "delivery": "season_entitlement",
     "competitiveImpact": "none"},
    {"id": "skin-eclipse", "name": "Aspecto Guardián Umbrío", "category": "cosmetic",
     "priceCents": 649, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
    {"id": "crystal-pack", "name": "Saco de cristales lunares", "category": "currency",
     "priceCents": 349, "currency": "EUR", "delivery": "cosmetic_currency",
     "competitiveImpact": "none"},
    {"id": "emote-moon", "name": "Emote Danza Lunar", "category": "cosmetic",
     "priceCents": 249, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
    {"id": "banner-lunar-wolf", "name": "Estandarte Lobo Lunar", "category": "cosmetic",
     "priceCents": 199, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
    {"id": "frame-obsidian", "name": "Marco Ónice", "category": "cosmetic",
     "priceCents": 299, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
    {"id": "trail-moonlight", "name": "Estela Luz de Luna", "category": "cosmetic",
     "priceCents": 299, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
    {"id": "emote-guardian", "name": "Emote Guardián del Eclipse", "category": "cosmetic",
     "priceCents": 199, "currency": "EUR", "delivery": "cosmetic",
     "competitiveImpact": "none"},
]
STORE_PRODUCT_IDS = {item["id"] for item in STORE_PRODUCTS}

# Fulfilment is callable only after a payment provider's signature and payment
# status have been verified by a future webhook. It is deliberately not exposed
# as a player-facing endpoint.
STORE_DELIVERIES = {
    "skin-eclipse": ("skin-eclipse", 1),
    "crystal-pack": ("crystal-lunar", 100),
    "emote-moon": ("emote-moon", 1),
    "banner-lunar-wolf": ("banner-lunar-wolf", 1),
    "frame-obsidian": ("frame-obsidian", 1),
    "trail-moonlight": ("trail-moonlight", 1),
    "emote-guardian": ("emote-guardian", 1),
}


def fulfill_verified_store_purchase(
    player_id: str, product_id: str, provider: str, provider_transaction_id: str
) -> dict:
    if product_id not in STORE_PRODUCT_IDS:
        raise HTTPException(404, "Producto inexistente.")
    if product_id == "pass-premium":
        raise HTTPException(409, "El pase prémium aún no está habilitado.")
    if not provider or len(provider) > 40 or not re.fullmatch(r"[A-Za-z0-9_-]+", provider):
        raise HTTPException(422, "Proveedor de pago no válido.")
    if not provider_transaction_id or len(provider_transaction_id) > 180:
        raise HTTPException(422, "Identificador de transacción no válido.")

    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        existing = db.execute(
            "SELECT player_id,product_id,provider FROM store_entitlements "
            "WHERE provider_transaction_id=?", (provider_transaction_id,)
        ).fetchone()
        if existing:
            db.rollback()
            if (existing["player_id"], existing["product_id"], existing["provider"]) == (
                player_id, product_id, provider
            ):
                return {"fulfilled": True, "duplicate": True, "productId": product_id}
            raise HTTPException(409, "La transacción ya está vinculada a otra compra.")

        if not db.execute("SELECT 1 FROM players WHERE id=?", (player_id,)).fetchone():
            db.rollback()
            raise HTTPException(404, "Jugador inexistente.")

        delivery = STORE_DELIVERIES[product_id]
        item_id, amount = delivery
        current = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id=?",
            (player_id, item_id),
        ).fetchone()
        quantity = (int(current["quantity"]) if current else 0) + amount
        if quantity > 9999:
            db.rollback()
            raise HTTPException(409, "El inventario ha alcanzado el límite del objeto.")

        now = int(time.time())
        db.execute(
            "INSERT INTO store_entitlements(id,player_id,product_id,provider,"
            "provider_transaction_id,status,granted_at) VALUES(?,?,?,?,?,'ACTIVE',?)",
            (str(uuid.uuid4()), player_id, product_id, provider, provider_transaction_id, now),
        )
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?) "
            "ON CONFLICT(player_id,item_id) DO UPDATE SET quantity=excluded.quantity,updated_at=excluded.updated_at",
            (player_id, item_id, quantity, now),
        )
        db.commit()
    return {"fulfilled": True, "duplicate": False, "productId": product_id,
            "itemId": item_id, "quantityGranted": amount}


app = FastAPI(title="HÉCATE PET PvP API", version="0.1.0")
init_db()


@app.get("/v1/auth/me")
def authenticated_identity(player_id: Player):
    with connect() as db:
        row = db.execute("SELECT username FROM players WHERE id=?", (player_id,)).fetchone()
    if not row:
        raise HTTPException(401, "Cuenta inexistente.")
    return {"playerId": player_id, "username": row["username"]}


@app.get("/v1/store/catalog")
def store_catalog():
    """Public, server-owned catalog; prices are integer minor units."""
    return {"currency": "EUR", "products": STORE_PRODUCTS, "paymentsEnabled": False}


@app.get("/v1/store/entitlements")
def store_entitlements(player_id: Player):
    """Return only active entitlements belonging to the authenticated player."""
    with connect() as db:
        rows = db.execute(
            "SELECT product_id,provider,provider_transaction_id,granted_at "
            "FROM store_entitlements WHERE player_id=? AND status='ACTIVE' "
            "ORDER BY granted_at DESC", (player_id,)
        ).fetchall()
    return {"entitlements": [
        {"productId": row["product_id"], "provider": row["provider"],
         "transactionId": row["provider_transaction_id"], "grantedAt": row["granted_at"]}
        for row in rows
    ]}


@app.get("/v1/store/history")
def store_purchase_history(player_id: Player):
    """Return sanitized purchase/entitlement history for the authenticated account."""
    product_prices = {item["id"]: item["priceCents"] for item in STORE_PRODUCTS}
    with connect() as db:
        rows = db.execute(
            "SELECT product_id,provider,provider_transaction_id,status,granted_at,revoked_at "
            "FROM store_entitlements WHERE player_id=? ORDER BY granted_at DESC",
            (player_id,),
        ).fetchall()
    return {"currency": "EUR", "transactions": [
        {
            "productId": row["product_id"],
            "provider": row["provider"],
            "transactionId": row["provider_transaction_id"],
            "status": row["status"],
            "amountCents": product_prices.get(row["product_id"]),
            "grantedAt": row["granted_at"],
            "revokedAt": row["revoked_at"],
        }
        for row in rows
    ]}


@app.get("/v1/store/inventory")
def store_inventory(player_id: Player):
    """Return the authenticated player's server-owned item balances."""
    with connect() as db:
        rows = db.execute(
            "SELECT item_id,quantity,updated_at FROM player_inventory "
            "WHERE player_id=? AND quantity>0 ORDER BY item_id", (player_id,)
        ).fetchall()
    return {"items": [
        {"itemId": row["item_id"], "quantity": row["quantity"], "updatedAt": row["updated_at"]}
        for row in rows
    ]}


def battle_pass_required_xp(tier: int) -> int:
    n = tier - 1
    return 1_000 * tier + 25 * n * (n + 1)


def battle_pass_reward(tier: int) -> dict:
    milestone = tier % 10 == 0
    item_id = "polvo-lunar" if milestone else None
    return {
        "id": f"season_free_tier_{tier}",
        "tier": tier,
        "track": "FREE",
        "requiredXp": battle_pass_required_xp(tier),
        "coins": 35 + tier * 2,
        "pvpPoints": 0,
        "itemId": item_id,
        "itemQuantity": 5 if milestone else 0,
    }


MISSION_DEFINITIONS = {
    "daily": [
        {"id": "play_one", "title": "Primer duelo", "target": 1, "metric": "matches", "coins": 100},
        {"id": "win_one", "title": "Victoria diaria", "target": 1, "metric": "wins", "coins": 150},
    ],
    "weekly": [
        {"id": "play_five", "title": "Combatiente semanal", "target": 5, "metric": "matches", "coins": 500},
        {"id": "win_three", "title": "Tres victorias", "target": 3, "metric": "wins", "coins": 600},
    ],
}


def mission_period(period: str, now: int | None = None) -> tuple[str, int, int]:
    timestamp = int(time.time()) if now is None else int(now)
    utc = time.gmtime(timestamp)
    day_start = timestamp - (utc.tm_hour * 3600 + utc.tm_min * 60 + utc.tm_sec)
    if period == "daily":
        return time.strftime("%Y-%m-%d", utc), day_start, day_start + 86400
    if period == "weekly":
        monday_start = day_start - ((utc.tm_wday) * 86400)
        return time.strftime("%G-W%V", time.gmtime(monday_start)), monday_start, monday_start + 7 * 86400
    raise HTTPException(422, "Periodo de misión no válido.")


def mission_progress(db: sqlite3.Connection, player_id: str, metric: str, start: int, end: int) -> int:
    if metric == "matches":
        row = db.execute(
            "SELECT COUNT(*) AS amount FROM settlements WHERE settled_at>=? AND settled_at<? "
            "AND (winner_id=? OR loser_id=?)", (start, end, player_id, player_id)
        ).fetchone()
    elif metric == "wins":
        row = db.execute(
            "SELECT COUNT(*) AS amount FROM settlements WHERE settled_at>=? AND settled_at<? "
            "AND winner_id=?", (start, end, player_id)
        ).fetchone()
    else:
        raise HTTPException(500, "Métrica de misión desconocida.")
    return int(row["amount"])


@app.get("/v1/missions")
def missions_status(player_id: Player):
    now = int(time.time())
    result = {}
    with connect() as db:
        for period in ("daily", "weekly"):
            period_key, start, end = mission_period(period, now)
            claims = {row["mission_id"] for row in db.execute(
                "SELECT mission_id FROM mission_claims WHERE player_id=? AND period=? AND period_key=?",
                (player_id, period, period_key),
            ).fetchall()}
            missions = []
            for definition in MISSION_DEFINITIONS[period]:
                progress = mission_progress(db, player_id, definition["metric"], start, end)
                missions.append({
                    "id": definition["id"], "title": definition["title"],
                    "progress": min(progress, definition["target"]),
                    "target": definition["target"], "coins": definition["coins"],
                    "completed": progress >= definition["target"],
                    "claimed": definition["id"] in claims,
                })
            result[period] = {"periodKey": period_key, "resetsAt": end, "missions": missions}
    return result


@app.post("/v1/missions/claim")
def claim_mission(body: MissionClaimRequest, player_id: Player):
    period_key, start, end = mission_period(body.period)
    definition = next((item for item in MISSION_DEFINITIONS[body.period]
                       if item["id"] == body.missionId), None)
    if definition is None:
        raise HTTPException(404, "Misión inexistente.")
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        progress = mission_progress(db, player_id, definition["metric"], start, end)
        if progress < definition["target"]:
            db.rollback()
            raise HTTPException(409, "La misión todavía no está completada.")
        already = db.execute(
            "SELECT 1 FROM mission_claims WHERE player_id=? AND period=? AND period_key=? AND mission_id=?",
            (player_id, body.period, period_key, body.missionId),
        ).fetchone()
        if already:
            db.rollback()
            raise HTTPException(409, "La recompensa de esta misión ya fue reclamada.")
        balance = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id='coins'",
            (player_id,),
        ).fetchone()
        next_balance = (int(balance["quantity"]) if balance else 0) + definition["coins"]
        if next_balance > 2_147_483_647:
            db.rollback()
            raise HTTPException(409, "El saldo de monedas alcanzó el límite.")
        now = int(time.time())
        db.execute(
            "INSERT INTO mission_claims(player_id,period,period_key,mission_id,claimed_at) VALUES(?,?,?,?,?)",
            (player_id, body.period, period_key, body.missionId, now),
        )
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?) "
            "ON CONFLICT(player_id,item_id) DO UPDATE SET quantity=excluded.quantity,updated_at=excluded.updated_at",
            (player_id, "coins", next_balance, now),
        )
        db.commit()
    return {"claimed": True, "missionId": body.missionId, "period": body.period,
            "coinsGranted": definition["coins"], "newCoinBalance": next_balance}


@app.get("/v1/battle-pass/{season_id}")
def battle_pass_status(season_id: str, player_id: Player):
    if not re.fullmatch(r"[A-Za-z0-9_-]{1,40}", season_id):
        raise HTTPException(422, "Temporada no válida.")
    with connect() as db:
        progress = db.execute(
            "SELECT season_xp FROM battle_pass_progress WHERE player_id=? AND season_id=?",
            (player_id, season_id),
        ).fetchone()
        claims = db.execute(
            "SELECT reward_id FROM battle_pass_claims WHERE player_id=? AND season_id=? ORDER BY reward_id",
            (player_id, season_id),
        ).fetchall()
    xp = int(progress["season_xp"]) if progress else 0
    tier = 0
    for candidate in range(1, 101):
        if battle_pass_required_xp(candidate) <= xp:
            tier = candidate
        else:
            break
    return {
        "seasonId": season_id, "seasonXp": xp, "tier": tier,
        "premiumOwned": False, "claimedRewardIds": [row["reward_id"] for row in claims],
        "premiumTrackEnabled": False,
    }


@app.post("/v1/battle-pass/claim")
def claim_battle_pass_reward(body: BattlePassClaimRequest, player_id: Player):
    reward = battle_pass_reward(body.tier)
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        progress = db.execute(
            "SELECT season_xp FROM battle_pass_progress WHERE player_id=? AND season_id=?",
            (player_id, body.seasonId),
        ).fetchone()
        season_xp = int(progress["season_xp"]) if progress else 0
        if season_xp < reward["requiredXp"]:
            db.rollback()
            raise HTTPException(409, "Aún no has alcanzado este nivel del pase.")
        already = db.execute(
            "SELECT 1 FROM battle_pass_claims WHERE player_id=? AND season_id=? AND reward_id=?",
            (player_id, body.seasonId, reward["id"]),
        ).fetchone()
        if already:
            db.rollback()
            raise HTTPException(409, "Esta recompensa ya fue reclamada.")
        coins = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id='coins'",
            (player_id,),
        ).fetchone()
        next_coins = (int(coins["quantity"]) if coins else 0) + reward["coins"]
        if next_coins > 2_147_483_647:
            db.rollback()
            raise HTTPException(409, "El saldo de monedas alcanzó el límite.")
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?) "
            "ON CONFLICT(player_id,item_id) DO UPDATE SET quantity=excluded.quantity,updated_at=excluded.updated_at",
            (player_id, "coins", next_coins, int(time.time())),
        )
        if reward["itemId"]:
            item = db.execute(
                "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id=?",
                (player_id, reward["itemId"]),
            ).fetchone()
            quantity = (int(item["quantity"]) if item else 0) + reward["itemQuantity"]
            if quantity > 9999:
                db.rollback()
                raise HTTPException(409, "No hay espacio para el objeto de temporada.")
            db.execute(
                "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?) "
                "ON CONFLICT(player_id,item_id) DO UPDATE SET quantity=excluded.quantity,updated_at=excluded.updated_at",
                (player_id, reward["itemId"], quantity, int(time.time())),
            )
        db.execute(
            "INSERT INTO battle_pass_claims(player_id,season_id,reward_id,claimed_at) VALUES(?,?,?,?)",
            (player_id, body.seasonId, reward["id"], int(time.time())),
        )
        db.commit()
    return {
        "claimed": True,
        "seasonId": body.seasonId,
        "reward": reward,
        "pvpPointsGranted": 0,
        "newCoinBalance": next_coins,
    }


@app.get("/health")
def health():
    return {"status": "ok", "service": "hecate-pet-pvp", "mode": "early-mvp"}


@app.get("/health/ready")
def readiness():
    """Readiness probe: verifies persistence and mandatory auth configuration."""
    try:
        with connect() as db:
            db.execute("SELECT 1").fetchone()
    except sqlite3.Error:
        raise HTTPException(503, "Base de datos no disponible.")
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    return {"status": "ready", "database": "ok", "authentication": "configured"}


@app.get("/v1/catalog/creatures")
def get_creature_catalog():
    return {"source": CATALOG_DATA["source"], "count": len(CREATURES), "creatures": CATALOG_DATA["creatures"]}


@app.get("/v1/catalog/evolution-materials")
def get_evolution_material_catalog():
    """Expose every material and its authoritative evolution requirement."""
    materials = []
    for creature in CATALOG_DATA["creatures"]:
        target_id = creature.get("evolutionId")
        item_id = creature.get("evolutionItem")
        if not target_id or not item_id:
            continue
        target = CREATURES.get(target_id)
        if target is None:
            continue
        materials.append({
            "itemId": item_id,
            "sourceCreatureId": creature["id"],
            "sourceCreatureName": creature["name"],
            "evolvedCreatureId": target_id,
            "evolvedCreatureName": target["name"],
            "element": creature["element"],
            "requiredLevel": creature["evolutionLevel"],
            "requiredPvpPoints": creature["evolutionPvpPoints"],
        })
    return {"count": len(materials), "materials": materials}


@app.get("/v1/pvp/team")
def get_player_team(player_id: Player, mode: str = "3v3"):
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(422, "Modo PvP no válido. Usa 1v1 o 3v3.")
    with connect() as db:
        row = db.execute(
            "SELECT creature_ids_json,updated_at FROM player_mode_teams WHERE player_id=? AND mode=?",
            (player_id, mode),
        ).fetchone()
    if row is None:
        return {"configured": False, "mode": mode, "creatureIds": [], "updatedAt": None}
    return {"configured": True, "mode": mode, "creatureIds": json.loads(row["creature_ids_json"]), "updatedAt": row["updated_at"]}


@app.put("/v1/pvp/team")
def set_player_team(body: TeamRequest, player_id: Player, mode: str = "3v3"):
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(422, "Modo PvP no válido. Usa 1v1 o 3v3.")
    required_size = 1 if mode == "1v1" else 3
    if len(body.creatureIds) != required_size:
        label = "una criatura" if required_size == 1 else "tres criaturas"
        raise HTTPException(422, f"El equipo de {mode} debe contener {label}.")
    if len(set(body.creatureIds)) != len(body.creatureIds):
        raise HTTPException(422, "El equipo no puede repetir criaturas.")
    unknown = [creature_id for creature_id in body.creatureIds if creature_id not in CREATURES]
    if unknown:
        raise HTTPException(422, "El equipo contiene criaturas que no pertenecen al catálogo oficial.")
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        queued = db.execute("SELECT 1 FROM queue WHERE player_id=? AND mode=?", (player_id, mode)).fetchone()
        if queued:
            db.rollback()
            raise HTTPException(409, "Cancela la cola de este modo antes de cambiar tu equipo.")
        active = db.execute("SELECT state_json FROM matches WHERE player_a=? OR player_b=?", (player_id, player_id)).fetchall()
        if any(json.loads(row["state_json"])["status"] == "ACTIVE" for row in active):
            db.rollback()
            raise HTTPException(409, "No puedes cambiar el equipo durante una partida.")
        db.execute(
            "INSERT INTO player_mode_teams(player_id,mode,creature_ids_json,updated_at) VALUES(?,?,?,?) "
            "ON CONFLICT(player_id,mode) DO UPDATE SET creature_ids_json=excluded.creature_ids_json,updated_at=excluded.updated_at",
            (player_id, mode, json.dumps(body.creatureIds), int(time.time())),
        )
        db.commit()
    return {"playerId": player_id, "mode": mode, "creatureIds": body.creatureIds}


@app.put("/v1/pvp/team")
def set_player_team(body: TeamRequest, player_id: Player):
    if len(body.creatureIds) not in (1, 3):
        raise HTTPException(422, "El equipo debe contener una criatura para 1v1 o tres para 3v3.")
    if len(set(body.creatureIds)) != len(body.creatureIds):
        raise HTTPException(422, "El equipo no puede repetir criaturas.")
    unknown = [creature_id for creature_id in body.creatureIds if creature_id not in CREATURES]
    if unknown:
        raise HTTPException(422, "El equipo contiene criaturas que no pertenecen al catálogo oficial.")
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        queued = db.execute("SELECT 1 FROM queue WHERE player_id=?", (player_id,)).fetchone()
        if queued:
            db.rollback()
            raise HTTPException(409, "Cancela la cola antes de cambiar tu equipo.")
        active = db.execute(
            "SELECT state_json FROM matches WHERE (player_a=? OR player_b=?)",
            (player_id, player_id),
        ).fetchall()
        if any(json.loads(row["state_json"])["status"] == "ACTIVE" for row in active):
            db.rollback()
            raise HTTPException(409, "No puedes cambiar el equipo durante una partida.")
        db.execute(
            "INSERT INTO player_teams(player_id,creature_ids_json,updated_at) VALUES(?,?,?) "
            "ON CONFLICT(player_id) DO UPDATE SET creature_ids_json=excluded.creature_ids_json,updated_at=excluded.updated_at",
            (player_id, json.dumps(body.creatureIds), int(time.time())),
        )
        db.commit()
    return {"playerId": player_id, "creatureIds": body.creatureIds}


@app.post("/v1/auth/register", status_code=201)
def register(body: Credentials, request: Request):
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    # A separate IP bucket limits mass account creation even when an attacker
    # rotates usernames. Only a one-way hash of the key is stored.
    client_host = request.client.host if request.client else "unknown"
    _consume_login_attempt("__registration_ip__", client_host, int(time.time()))
    salt = secrets.token_bytes(16)
    player_id = str(uuid.uuid4())
    try:
        with connect() as db:
            created_at = int(time.time())
            db.execute("INSERT INTO players(id,username,password_salt,password_hash,created_at) VALUES(?,?,?,?,?)",
                       (player_id, body.username, salt, password_digest(body.password, salt), created_at))
            db.executemany(
                "INSERT INTO player_mode_ratings(player_id,mode,rating,updated_at) VALUES(?,?,1000,?)",
                ((player_id, "1v1", created_at), (player_id, "3v3", created_at)),
            )
    except sqlite3.IntegrityError:
        raise HTTPException(409, "Nombre de jugador no disponible.")
    return {"playerId": player_id, "username": body.username}


def _consume_login_attempt(username: str, client_host: str, now: int) -> tuple[str, int]:
    """Count attempts per normalized username and client address without storing raw IPs."""
    key_material = f"{username.casefold()}|{client_host}".encode("utf-8")
    key_hash = hashlib.sha256(key_material).hexdigest()
    window_seconds = 900
    maximum_attempts = 5
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        db.execute(
            "DELETE FROM auth_login_limits WHERE window_started_at < ?",
            (now - 86_400,),
        )
        row = db.execute(
            "SELECT window_started_at,attempts FROM auth_login_limits WHERE key_hash=?",
            (key_hash,),
        ).fetchone()
        if row and now - row["window_started_at"] < window_seconds:
            started_at = row["window_started_at"]
            attempts = row["attempts"]
        else:
            started_at = now
            attempts = 0
        if attempts >= maximum_attempts:
            retry_after = max(1, window_seconds - (now - started_at))
            db.rollback()
            raise HTTPException(
                429,
                "Demasiados intentos de acceso. Espera antes de volver a intentarlo.",
                headers={"Retry-After": str(retry_after)},
            )
        db.execute(
            "INSERT INTO auth_login_limits(key_hash,window_started_at,attempts) VALUES(?,?,?) "
            "ON CONFLICT(key_hash) DO UPDATE SET "
            "window_started_at=excluded.window_started_at,attempts=excluded.attempts",
            (key_hash, started_at, attempts + 1),
        )
        db.commit()
    return key_hash, window_seconds


@app.post("/v1/auth/login")
def login(body: Credentials, request: Request):
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    client_host = request.client.host if request.client else "unknown"
    rate_key, _ = _consume_login_attempt(body.username, client_host, int(time.time()))
    with connect() as db:
        row = db.execute("SELECT id,password_salt,password_hash FROM players WHERE username=? COLLATE NOCASE",
                         (body.username,)).fetchone()
    # Always run scrypt, even for an unknown username, to reduce account-enumeration timing leaks.
    dummy_salt = b"hecate-pvp-dummy!"
    candidate = password_digest(body.password, row["password_salt"] if row else dummy_salt)
    expected = row["password_hash"] if row else bytes(32)
    if not row or not hmac.compare_digest(candidate, expected):
        raise HTTPException(401, "Credenciales incorrectas.")
    with connect() as db:
        db.execute("DELETE FROM auth_login_limits WHERE key_hash=?", (rate_key,))
    return {"accessToken": issue_token(row["id"]), "tokenType": "bearer"}


def settle_match(db: sqlite3.Connection, match_id: str, state: dict) -> dict | None:
    """Apply one atomic Elo/stat/reward settlement for a finished human match."""
    if state.get("status") != "FINISHED":
        return None
    winner_id = state.get("winnerPlayerId")
    participants = [team["playerId"] for team in state["teams"]]
    if winner_id not in participants or len(participants) != 2:
        raise HTTPException(500, "Resultado final inválido; no se puede liquidar.")
    loser_id = next(player_id for player_id in participants if player_id != winner_id)
    existing = db.execute("SELECT * FROM settlements WHERE match_id=?", (match_id,)).fetchone()
    if existing:
        return dict(existing)
    mode = state.get("mode", "3v3")
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(500, "Modo de clasificación inválido al liquidar.")
    for participant_id in (winner_id, loser_id):
        db.execute(
            "INSERT OR IGNORE INTO player_mode_ratings(player_id,mode,rating,updated_at) VALUES(?,?,1000,?)",
            (participant_id, mode, int(time.time())),
        )
    winner = db.execute(
        "SELECT rating FROM player_mode_ratings WHERE player_id=? AND mode=?",
        (winner_id, mode),
    ).fetchone()
    loser = db.execute(
        "SELECT rating FROM player_mode_ratings WHERE player_id=? AND mode=?",
        (loser_id, mode),
    ).fetchone()
    if not winner or not loser:
        raise HTTPException(500, "Participante inexistente al liquidar la partida.")
    expected_winner = 1.0 / (1.0 + 10 ** ((loser["rating"] - winner["rating"]) / 400.0))
    # Each format has its own Elo pool; a result never changes the other mode.
    winner_delta = min(loser["rating"], max(0, round(32 * (1.0 - expected_winner))))
    loser_delta = -winner_delta
    settled_at = int(time.time())
    db.execute(
        "UPDATE player_mode_ratings SET rating=rating+?,wins=wins+1,matches_played=matches_played+1,updated_at=? WHERE player_id=? AND mode=?",
        (winner_delta, settled_at, winner_id, mode),
    )
    db.execute(
        "UPDATE player_mode_ratings SET rating=MAX(0,rating+?),losses=losses+1,matches_played=matches_played+1,updated_at=? WHERE player_id=? AND mode=?",
        (loser_delta, settled_at, loser_id, mode),
    )
    # Keep legacy rating as the 3v3 compatibility field; global counters remain aggregate.
    winner_points, loser_points = 25, 5
    db.execute(
        "UPDATE players SET rating=CASE WHEN ?='3v3' THEN rating+? ELSE rating END,"
        "wins=wins+1,pvp_points=pvp_points+?,matches_played=matches_played+1 WHERE id=?",
        (mode, winner_delta, winner_points, winner_id),
    )
    db.execute(
        "UPDATE players SET rating=CASE WHEN ?='3v3' THEN MAX(0,rating+?) ELSE rating END,"
        "losses=losses+1,pvp_points=pvp_points+?,matches_played=matches_played+1 WHERE id=?",
        (mode, loser_delta, loser_points, loser_id),
    )
    # Competitive matches are the sole source of season XP; client values are never accepted.
    season_id = os.getenv("HECATE_CURRENT_SEASON", "eclipse-1")
    for participant_id, earned_xp in ((winner_id, 100), (loser_id, 60)):
        db.execute(
            "INSERT INTO battle_pass_progress(player_id,season_id,season_xp,updated_at) VALUES(?,?,?,?) "
            "ON CONFLICT(player_id,season_id) DO UPDATE SET "
            "season_xp=MIN(1000000,battle_pass_progress.season_xp+excluded.season_xp),"
            "updated_at=excluded.updated_at",
            (participant_id, season_id, earned_xp, settled_at),
        )
    db.execute(
        "INSERT INTO settlements(match_id,winner_id,loser_id,winner_rating_delta,loser_rating_delta,winner_points,loser_points,settled_at) VALUES(?,?,?,?,?,?,?,?)",
        (match_id, winner_id, loser_id, winner_delta, loser_delta, winner_points, loser_points, settled_at),
    )
    return {
        "matchId": match_id, "winnerPlayerId": winner_id, "loserPlayerId": loser_id,
        "winnerRatingDelta": winner_delta, "loserRatingDelta": loser_delta,
        "winnerPoints": winner_points, "loserPoints": loser_points, "settledAt": settled_at,
    }


def snapshot(match_id: str, state: dict) -> dict:
    return {"matchId": match_id, **state}


@app.post("/v1/pvp/queue")
def join_queue(player_id: Player, mode: str = "3v3"):
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(422, "Modo PvP no válido. Usa 1v1 o 3v3.")
    required_size = 1 if mode == "1v1" else 3
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        db.execute(
            "DELETE FROM queue WHERE joined_at < ?",
            (int(time.time()) - QUEUE_TICKET_TTL_SECONDS,),
        )
        active = db.execute("SELECT id FROM matches WHERE (player_a=? OR player_b=?)",
                            (player_id, player_id)).fetchall()
        for row in active:
            state = json.loads(db.execute("SELECT state_json FROM matches WHERE id=?", (row["id"],)).fetchone()[0])
            if state["status"] == "ACTIVE":
                db.rollback()
                raise HTTPException(409, "Ya tienes una partida activa.")
        own_team = db.execute("SELECT creature_ids_json FROM player_mode_teams WHERE player_id=? AND mode=?", (player_id, mode)).fetchone()
        if not own_team:
            db.rollback()
            raise HTTPException(409, "Configura primero tu equipo PvP.")
        if len(json.loads(own_team["creature_ids_json"])) != required_size:
            db.rollback()
            label = "una criatura" if required_size == 1 else "tres criaturas"
            raise HTTPException(409, f"Configura un equipo de {label} para el modo {mode}.")
        existing = db.execute("SELECT player_id FROM queue WHERE player_id=?", (player_id,)).fetchone()
        if existing:
            db.rollback()
            return {"ticketId": player_id, "status": "QUEUED"}
        # Match within an expanding Elo window: close skill first, wider search
        # for players who have waited longer. 1v1 and 3v3 remain isolated.
        now = int(time.time())
        db.execute(
            "INSERT OR IGNORE INTO player_mode_ratings(player_id,mode,rating,updated_at) VALUES(?,?,1000,?)",
            (player_id, mode, now),
        )
        own_rating = db.execute(
            "SELECT rating FROM player_mode_ratings WHERE player_id=? AND mode=?",
            (player_id, mode),
        ).fetchone()["rating"]
        opponent = db.execute(
            "SELECT q.player_id,ABS(COALESCE(r.rating,1000)-?) AS rating_gap "
            "FROM queue q LEFT JOIN player_mode_ratings r ON r.player_id=q.player_id AND r.mode=q.mode "
            "WHERE q.player_id<>? AND q.mode=? "
            "AND ABS(COALESCE(r.rating,1000)-?) <= MIN(800,200+MAX(0,?-q.joined_at)/15*50) "
            "ORDER BY rating_gap ASC,q.joined_at ASC,q.player_id ASC LIMIT 1",
            (own_rating, player_id, mode, own_rating, now),
        ).fetchone()
        if not opponent:
            db.execute("INSERT INTO queue(player_id,joined_at,mode) VALUES(?,?,?)",
                       (player_id, int(time.time()), mode))
            db.commit()
            return {"ticketId": player_id, "status": "QUEUED"}
        other = opponent["player_id"]
        opponent_team = db.execute("SELECT creature_ids_json FROM player_mode_teams WHERE player_id=? AND mode=?", (other, mode)).fetchone()
        if not opponent_team:
            db.rollback()
            raise HTTPException(409, "El rival todavía no tiene un equipo configurado.")
        db.execute("DELETE FROM queue WHERE player_id IN (?,?)", (player_id, other))
        match_id = str(uuid.uuid4())

        def build_fighters(creature_ids_json: str):
            fighters = []
            for creature_id in json.loads(creature_ids_json):
                creature = CREATURES[creature_id]
                max_hp = 90 + creature["basePower"] // 2
                fighters.append({
                    "creatureId": creature["id"], "name": creature["name"],
                    "element": creature["element"], "power": creature["basePower"],
                    "hp": max_hp, "maxHp": max_hp, "guard": 0,
                })
            return fighters

        if len(json.loads(opponent_team["creature_ids_json"])) != required_size:
            db.rollback()
            raise HTTPException(409, "El rival no tiene un equipo válido para este modo.")
        fighters_a = build_fighters(opponent_team["creature_ids_json"])
        fighters_b = build_fighters(own_team["creature_ids_json"])
        created_at = int(time.time())
        state = {"mode": mode, "revision": 0, "status": "ACTIVE", "turnPlayerId": other,
                 "presence": {other: created_at, player_id: created_at},
                 "disconnectGraceSeconds": DISCONNECT_GRACE_SECONDS,
                 "teams": [{"playerId": other, "fighters": fighters_a, "activeIndex": 0, "guard": False},
                           {"playerId": player_id, "fighters": fighters_b, "activeIndex": 0, "guard": False}]}
        db.execute("INSERT INTO matches(id,player_a,player_b,state_json,created_at) VALUES(?,?,?,?,?)",
                   (match_id, other, player_id, json.dumps(state), int(time.time())))
        db.commit()
    return {"ticketId": player_id, "status": "MATCHED", "matchId": match_id}


@app.delete("/v1/pvp/queue", status_code=204)
def leave_queue(player_id: Player):
    with connect() as db:
        db.execute("DELETE FROM queue WHERE player_id=?", (player_id,))
    return Response(status_code=204)


@app.get("/v1/pvp/queue/status")
def queue_status(player_id: Player):
    with connect() as db:
        db.execute(
            "DELETE FROM queue WHERE player_id=? AND joined_at < ?",
            (player_id, int(time.time()) - QUEUE_TICKET_TTL_SECONDS),
        )
        queued = db.execute("SELECT 1 FROM queue WHERE player_id=?", (player_id,)).fetchone()
        match = db.execute("SELECT id FROM matches WHERE player_a=? OR player_b=? ORDER BY created_at DESC LIMIT 1",
                           (player_id, player_id)).fetchone()
    if queued:
        return {"ticketId": player_id, "status": "QUEUED"}
    if match:
        with connect() as db:
            state = json.loads(db.execute("SELECT state_json FROM matches WHERE id=?", (match["id"],)).fetchone()[0])
        if state["status"] == "ACTIVE":
            return {"ticketId": player_id, "status": "MATCHED", "matchId": match["id"]}
        if state["status"] == "FINISHED":
            return {"ticketId": player_id, "status": "FINISHED", "matchId": match["id"]}
    return {"ticketId": player_id, "status": "CANCELLED"}


def get_authorized_match(db: sqlite3.Connection, match_id: str, player_id: str):
    row = db.execute("SELECT * FROM matches WHERE id=?", (match_id,)).fetchone()
    if not row:
        raise HTTPException(404, "Partida inexistente.")
    if player_id not in (row["player_a"], row["player_b"]):
        raise HTTPException(403, "No perteneces a esta partida.")
    return row


def update_presence(match_id: str, player_id: str) -> dict:
    now = int(time.time())
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        row = get_authorized_match(db, match_id, player_id)
        state = json.loads(row["state_json"])
        if state["status"] != "ACTIVE":
            db.rollback()
            return snapshot(match_id, state)
        presence = state.setdefault("presence", {
            row["player_a"]: row["created_at"], row["player_b"]: row["created_at"]
        })
        own_last_seen = int(presence.get(player_id, row["created_at"]))
        opponent_id = row["player_b"] if player_id == row["player_a"] else row["player_a"]
        opponent_last_seen = int(presence.get(opponent_id, row["created_at"]))
        # Only a player who was recently online can claim an inactivity win.
        # If both clients disappeared, the first one returning cannot steal a win.
        if now - own_last_seen <= DISCONNECT_GRACE_SECONDS and now - opponent_last_seen > DISCONNECT_GRACE_SECONDS:
            state["status"] = "FINISHED"
            state["winnerPlayerId"] = player_id
            state["finishReason"] = "OPPONENT_DISCONNECTED"
            state["turnPlayerId"] = None
            state["revision"] += 1
            settlement = settle_match(db, match_id, state)
            state["settlement"] = settlement
        else:
            # If both clients were away beyond the grace period, start a fresh
            # mutual-reconnect window. The first returning player must not win
            # merely by sending another heartbeat before the rival can reconnect.
            if (now - own_last_seen > DISCONNECT_GRACE_SECONDS
                    and now - opponent_last_seen > DISCONNECT_GRACE_SECONDS):
                presence[opponent_id] = now
            # Presence is transport metadata: it must not consume a combat turn
            # or change the revision observed by clients.
            presence[player_id] = now
            state["presence"] = presence
        db.execute("UPDATE matches SET state_json=? WHERE id=?", (json.dumps(state), match_id))
        db.commit()
    return snapshot(match_id, state)


@app.post("/v1/pvp/matches/{match_id}/heartbeat")
def match_heartbeat(match_id: str, player_id: Player):
    state = update_presence(match_id, player_id)
    return {"status": state["status"], "revision": state["revision"],
            "opponentDisconnected": state.get("finishReason") == "OPPONENT_DISCONNECTED",
            "match": state}


@app.post("/v1/pvp/matches/{match_id}/reconnect")
def reconnect_match(match_id: str, player_id: Player):
    state = update_presence(match_id, player_id)
    return {"reconnected": state["status"] == "ACTIVE", "status": state["status"], "match": state}


@app.get("/v1/pvp/matches/{match_id}")
def get_match(match_id: str, player_id: Player):
    with connect() as db:
        row = get_authorized_match(db, match_id, player_id)
        return snapshot(match_id, json.loads(row["state_json"]))


@app.post("/v1/pvp/matches/{match_id}/actions")
def submit_action(match_id: str, body: ActionRequest, player_id: Player):
    try:
        uuid.UUID(body.actionId)
    except ValueError:
        raise HTTPException(422, "actionId debe ser UUID.")
    if body.type not in {"BASIC_ATTACK", "ELEMENTAL_SKILL", "GUARD", "SWITCH", "SURRENDER"}:
        raise HTTPException(422, "Acción no reconocida.")
    if body.type != "SWITCH" and body.switchTo is not None:
        raise HTTPException(422, "switchTo solo se admite al cambiar de criatura.")
    if body.type != "BASIC_ATTACK" and body.targetSlot is not None:
        raise HTTPException(422, "targetSlot solo se admite al atacar.")
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        previous = db.execute(
            "SELECT result_json,request_json,player_id,match_id FROM actions WHERE action_id=?",
            (body.actionId,),
        ).fetchone()
        if previous:
            request_json = json.dumps(body.model_dump(mode="json"), sort_keys=True, separators=(",", ":"))
            if (previous["player_id"] != player_id or previous["match_id"] != match_id
                    or not previous["request_json"] or previous["request_json"] != request_json):
                db.rollback()
                raise HTTPException(409, "actionId ya utilizado con una solicitud diferente.")
            result = json.loads(previous["result_json"])
            db.rollback()
            result["replayed"] = True
            return result
        row = get_authorized_match(db, match_id, player_id)
        state = json.loads(row["state_json"])
        if state["status"] != "ACTIVE":
            db.rollback()
            raise HTTPException(409, "La partida no está activa.")
        if state["turnPlayerId"] != player_id:
            db.rollback()
            raise HTTPException(409, "No es tu turno.")
        if state["revision"] != body.expectedRevision:
            db.rollback()
            raise HTTPException(409, "Revisión obsoleta.")
        own = next(team for team in state["teams"] if team["playerId"] == player_id)
        enemy = next(team for team in state["teams"] if team["playerId"] != player_id)
        if body.type in {"BASIC_ATTACK", "ELEMENTAL_SKILL"}:
            own_index = own.get("activeIndex", 0)
            enemy_index = enemy.get("activeIndex", 0)
            attacker = own["fighters"][own_index]
            defender = enemy["fighters"][enemy_index]
            if attacker["hp"] <= 0 or defender["hp"] <= 0:
                db.rollback()
                raise HTTPException(409, "No hay criatura activa válida.")
            if body.targetSlot is not None and body.targetSlot != enemy_index:
                db.rollback()
                raise HTTPException(422, "Solo puedes atacar a la criatura rival activa.")
            skill = None
            if body.type == "ELEMENTAL_SKILL":
                if attacker.get("skillUsed", False):
                    db.rollback()
                    raise HTTPException(409, "Esta criatura ya ha usado su habilidad elemental.")
                skill = {
                    "SHADOW": (1.35, 0, 0, 0.5),
                    "MOON": (0.95, 16, 0, 0.0),
                    "FIRE": (1.55, 0, 0, 0.0),
                    "FROST": (0.8, 0, 22, 0.0),
                    "NATURE": (1.0, 22, 0, 0.0),
                    "STORM": (1.4, 0, 0, 0.0),
                }.get(attacker["element"])
                if skill is None:
                    db.rollback()
                    raise HTTPException(422, "Afinidad elemental no válida.")
                multiplier, heal, guard_bonus, guard_pierce = skill
            else:
                multiplier, heal, guard_bonus, guard_pierce = 1.0, 0, 0, 0.0
            advantages = {("FIRE", "NATURE"), ("NATURE", "STORM"), ("STORM", "FROST"), ("FROST", "FIRE"), ("SHADOW", "MOON")}
            if (attacker["element"], defender["element"]) in advantages:
                elemental_multiplier = 1.25
            elif (defender["element"], attacker["element"]) in advantages:
                elemental_multiplier = 0.8
            else:
                elemental_multiplier = 1.0
            raw_damage = max(1, int(attacker["power"] * multiplier * elemental_multiplier))
            effective_guard = int(defender.get("guard", 0) * (1.0 - guard_pierce))
            dealt = max(1, raw_damage - effective_guard)
            defender["hp"] = max(0, defender["hp"] - dealt)
            defender["guard"] = 0
            if skill:
                attacker["hp"] = min(attacker["maxHp"], attacker["hp"] + heal)
                attacker["guard"] = guard_bonus
                attacker["skillUsed"] = True
        elif body.type == "GUARD":
            actor = own["fighters"][own.get("activeIndex", 0)]
            if actor["hp"] <= 0:
                db.rollback()
                raise HTTPException(409, "La criatura activa está derrotada.")
            actor["guard"] = 30
        elif body.type == "SWITCH":
            target = body.switchTo
            if body.targetSlot is not None or target is None:
                db.rollback()
                raise HTTPException(422, "Indica switchTo para cambiar de criatura.")
            if target == own.get("activeIndex", 0) or own["fighters"][target]["hp"] <= 0:
                db.rollback()
                raise HTTPException(422, "No puedes cambiar a esa criatura.")
            own["activeIndex"] = target
        else:
            state["status"] = "FINISHED"
            state["winnerPlayerId"] = enemy["playerId"]
            state["turnPlayerId"] = None
        if body.type != "SURRENDER":
            if all(f["hp"] == 0 for f in enemy["fighters"]):
                state["status"] = "FINISHED"
                state["winnerPlayerId"] = player_id
                state["turnPlayerId"] = None
            else:
                if own["fighters"][own.get("activeIndex", 0)]["hp"] <= 0:
                    next_alive = next((i for i, fighter in enumerate(own["fighters"]) if fighter["hp"] > 0), None)
                    if next_alive is not None:
                        own["activeIndex"] = next_alive
                if enemy["fighters"][enemy.get("activeIndex", 0)]["hp"] <= 0:
                    next_alive = next((i for i, fighter in enumerate(enemy["fighters"]) if fighter["hp"] > 0), None)
                    if next_alive is not None:
                        enemy["activeIndex"] = next_alive
                state["turnPlayerId"] = enemy["playerId"]
        state["revision"] += 1
        settlement = settle_match(db, match_id, state)
        if settlement:
            # Persist settlement in the authoritative snapshot so reconnecting
            # clients receive the same result as the final action response.
            state["settlement"] = settlement
        result = {"actionId": body.actionId, "accepted": True, "revision": state["revision"],
                  "state": snapshot(match_id, state), "replayed": False}
        if settlement:
            result["settlement"] = settlement
        db.execute("UPDATE matches SET state_json=? WHERE id=?", (json.dumps(state), match_id))
        request_json = json.dumps(body.model_dump(mode="json"), sort_keys=True, separators=(",", ":"))
        db.execute(
            "INSERT INTO actions(action_id,match_id,player_id,result_json,request_json) VALUES(?,?,?,?,?)",
            (body.actionId, match_id, player_id, json.dumps(result), request_json),
        )
        db.commit()
    return result


@app.get("/v1/pvp/leaderboard")
def leaderboard(limit: int = 50, offset: int = 0, mode: str = "3v3"):
    if not 1 <= limit <= 100:
        raise HTTPException(422, "limit debe estar entre 1 y 100.")
    if not 0 <= offset <= 100_000:
        raise HTTPException(422, "offset debe estar entre 0 y 100000.")
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(422, "Modo de clasificación no válido.")
    with connect() as db:
        rows = db.execute(
            "SELECT p.id,p.username,r.rating,r.wins,r.losses,r.matches_played,p.pvp_points "
            "FROM players p JOIN player_mode_ratings r ON r.player_id=p.id AND r.mode=? "
            "ORDER BY r.rating DESC,p.created_at ASC,p.id ASC LIMIT ? OFFSET ?",
            (mode, limit + 1, offset)
        ).fetchall()
    has_more = len(rows) > limit
    page = rows[:limit]
    return {
        "mode": mode,
        "entries": [
            {"rank": offset + i + 1, "playerId": row["id"], "username": row["username"],
             "rating": row["rating"], "wins": row["wins"], "losses": row["losses"],
             "pvpPoints": row["pvp_points"], "matchesPlayed": row["matches_played"]}
            for i, row in enumerate(page)
        ],
        "limit": limit,
        "offset": offset,
        "hasMore": has_more,
        "nextOffset": offset + len(page) if has_more else None,
    }



@app.get("/v1/pvp/profile")
def pvp_profile(player_id: Player, mode: str = "3v3"):
    if mode not in {"1v1", "3v3"}:
        raise HTTPException(422, "Modo de perfil no válido.")
    with connect() as db:
        row = db.execute(
            "SELECT p.id,p.username,p.pvp_points,p.created_at,"
            "COALESCE(r.rating,1000) AS rating,COALESCE(r.wins,0) AS wins,"
            "COALESCE(r.losses,0) AS losses,COALESCE(r.matches_played,0) AS matches_played "
            "FROM players p LEFT JOIN player_mode_ratings r ON r.player_id=p.id AND r.mode=? "
            "WHERE p.id=?",
            (mode, player_id),
        ).fetchone()
        if row is None:
            raise HTTPException(404, "Jugador no encontrado.")
        rank = db.execute(
            "SELECT COUNT(*) + 1 AS rank FROM players p "
            "LEFT JOIN player_mode_ratings r ON r.player_id=p.id AND r.mode=? "
            "WHERE COALESCE(r.rating,1000)>? OR "
            "(COALESCE(r.rating,1000)=? AND p.created_at<?) OR "
            "(COALESCE(r.rating,1000)=? AND p.created_at=? AND p.id<?)",
            (mode, row["rating"], row["rating"], row["created_at"],
             row["rating"], row["created_at"], row["id"]),
        ).fetchone()["rank"]
    return {
        "mode": mode, "username": row["username"], "rating": row["rating"],
        "wins": row["wins"], "losses": row["losses"],
        "pvpPoints": row["pvp_points"], "matchesPlayed": row["matches_played"],
        "rank": rank,
    }


@app.get("/v1/pvp/history")
def pvp_history(player_id: Player, limit: int = 20, offset: int = 0, outcome: str = "ALL"):
    if not 1 <= limit <= 50:
        raise HTTPException(422, "limit debe estar entre 1 y 50.")
    if not 0 <= offset <= 100_000:
        raise HTTPException(422, "offset debe estar entre 0 y 100000.")
    if outcome not in {"ALL", "WIN", "LOSS"}:
        raise HTTPException(422, "outcome debe ser ALL, WIN o LOSS.")
    if outcome == "WIN":
        predicate, params = "s.winner_id=?", (player_id,)
    elif outcome == "LOSS":
        predicate, params = "s.loser_id=?", (player_id,)
    else:
        predicate, params = "(s.winner_id=? OR s.loser_id=?)", (player_id, player_id)
    with connect() as db:
        rows = db.execute(
            "SELECT s.match_id,s.winner_id,s.loser_id,s.winner_rating_delta,"
            "s.loser_rating_delta,s.winner_points,s.loser_points,s.settled_at "
            "FROM settlements s WHERE " + predicate +
            " ORDER BY s.settled_at DESC,s.match_id DESC LIMIT ? OFFSET ?",
            (*params, limit + 1, offset)
        ).fetchall()
    has_more = len(rows) > limit
    page = rows[:limit]
    return {
        "matches": [
            {"matchId": row["match_id"], "result": "WIN" if row["winner_id"] == player_id else "LOSS",
             "ratingDelta": row["winner_rating_delta"] if row["winner_id"] == player_id else row["loser_rating_delta"],
             "pvpPoints": row["winner_points"] if row["winner_id"] == player_id else row["loser_points"],
             "settledAt": row["settled_at"]}
            for row in page
        ],
        "limit": limit,
        "offset": offset,
        "outcome": outcome,
        "hasMore": has_more,
        "nextOffset": offset + len(page) if has_more else None,
    }
