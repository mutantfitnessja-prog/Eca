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
import random
import sqlite3
import time
import uuid
from pathlib import Path
from typing import Annotated

import jwt
from fastapi import Depends, FastAPI, Header, HTTPException, Response
from pydantic import BaseModel, ConfigDict, Field

DB_PATH = os.getenv("HECATE_PVP_DB", "/tmp/hecate-pvp.sqlite3")
JWT_SECRET = os.getenv("HECATE_PVP_JWT_SECRET", "")
JWT_ISSUER = "hecate-pet-pvp"
TOKEN_TTL_SECONDS = 3600
DISCONNECT_GRACE_SECONDS = 90
USERNAME_RE = re.compile(r"^[A-Za-z0-9_]{3,24}$")
CATALOG_PATH = Path(__file__).with_name("catalog.json")
CATALOG_DATA = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
CREATURES = {item["id"]: item for item in CATALOG_DATA["creatures"]}
CARD_CATALOG_PATH = Path(__file__).with_name("card_catalog.json")
CARD_CATALOG_DATA = json.loads(CARD_CATALOG_PATH.read_text(encoding="utf-8"))
TACTICAL_CARDS = {item["id"]: item for item in CARD_CATALOG_DATA["cards"]}
STARTER_DECKS_PATH = Path(__file__).with_name("starter_decks.json")
STARTER_DECK_DATA = json.loads(STARTER_DECKS_PATH.read_text(encoding="utf-8"))


def connect() -> sqlite3.Connection:
    db = sqlite3.connect(DB_PATH, timeout=10, isolation_level=None)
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
          joined_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS player_teams (
          player_id TEXT PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
          creature_ids_json TEXT NOT NULL,
          updated_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS player_card_decks (
          player_id TEXT PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
          card_ids_json TEXT NOT NULL,
          updated_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS matches (
          id TEXT PRIMARY KEY, player_a TEXT NOT NULL REFERENCES players(id),
          player_b TEXT NOT NULL REFERENCES players(id), state_json TEXT NOT NULL,
          created_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS actions (
          action_id TEXT PRIMARY KEY, match_id TEXT NOT NULL REFERENCES matches(id),
          player_id TEXT NOT NULL REFERENCES players(id), result_json TEXT NOT NULL
        );
        CREATE TABLE IF NOT EXISTS settlements (
          match_id TEXT PRIMARY KEY REFERENCES matches(id),
          winner_id TEXT NOT NULL REFERENCES players(id),
          loser_id TEXT NOT NULL REFERENCES players(id),
          winner_rating_delta INTEGER NOT NULL, loser_rating_delta INTEGER NOT NULL,
          winner_points INTEGER NOT NULL, loser_points INTEGER NOT NULL,
          settled_at INTEGER NOT NULL
        );
        """)
        player_columns = {row["name"] for row in db.execute("PRAGMA table_info(players)")}
        for column, definition in (
            ("wins", "INTEGER NOT NULL DEFAULT 0"),
            ("losses", "INTEGER NOT NULL DEFAULT 0"),
            ("pvp_points", "INTEGER NOT NULL DEFAULT 0"),
            ("matches_played", "INTEGER NOT NULL DEFAULT 0"),
        ):
            if column not in player_columns:
                db.execute(f"ALTER TABLE players ADD COLUMN {column} {definition}")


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
    cardId: str | None = Field(default=None, min_length=1, max_length=32)


class TeamRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    creatureIds: list[str] = Field(min_length=3, max_length=3)


class CardDeckRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    cardIds: list[str] = Field(min_length=0, max_length=20)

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
]
STORE_PRODUCT_IDS = {item["id"] for item in STORE_PRODUCTS}

# Fulfilment is callable only after a payment provider's signature and payment
# status have been verified by a future webhook. It is deliberately not exposed
# as a player-facing endpoint.
STORE_DELIVERIES = {
    "skin-eclipse": ("skin-eclipse", 1),
    "crystal-pack": ("crystal-lunar", 100),
    "emote-moon": ("emote-moon", 1),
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
        {"id": "tactical_three", "title": "Maestro del grimorio", "target": 3, "metric": "card_plays", "coins": 125},
    ],
    "weekly": [
        {"id": "play_five", "title": "Combatiente semanal", "target": 5, "metric": "matches", "coins": 500},
        {"id": "win_three", "title": "Tres victorias", "target": 3, "metric": "wins", "coins": 600},
        {"id": "tactical_fifteen", "title": "Estratega de cartas", "target": 15, "metric": "card_plays", "coins": 450},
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
    elif metric == "card_plays":
        row = db.execute(
            "SELECT COUNT(*) AS amount FROM actions "
            "WHERE player_id=? AND json_extract(result_json,'$.actionType')='CARD_PLAY' "
            "AND json_extract(result_json,'$.acceptedAt')>=? "
            "AND json_extract(result_json,'$.acceptedAt')<?",
            (player_id, start, end),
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
        player = db.execute(
            "SELECT pvp_points FROM players WHERE id=?", (player_id,)
        ).fetchone()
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
    return {"claimed": True, "reward": reward, "pvpPointsGranted": 0}


@app.get("/health")
def health():
    return {"status": "ok", "service": "hecate-pet-pvp", "mode": "early-mvp"}


@app.get("/v1/catalog/creatures")
def get_creature_catalog():
    return {"source": CATALOG_DATA["source"], "count": len(CREATURES), "creatures": CATALOG_DATA["creatures"]}


@app.get("/v1/cards/catalog")
def get_tactical_card_catalog():
    return {
        "source": CARD_CATALOG_DATA["source"],
        "count": len(TACTICAL_CARDS),
        "cards": CARD_CATALOG_DATA["cards"],
        "starterDecks": STARTER_DECK_DATA["decks"],
    }


@app.get("/v1/cards/deck")
def get_player_card_deck(player_id: Player):
    with connect() as db:
        row = db.execute(
            "SELECT card_ids_json,updated_at FROM player_card_decks WHERE player_id=?",
            (player_id,),
        ).fetchone()
    if not row:
        return {"cardIds": [], "updatedAt": None, "saved": False, "isComplete": False}
    card_ids = json.loads(row["card_ids_json"])
    return {
        "cardIds": card_ids, "updatedAt": row["updated_at"], "saved": True,
        "isComplete": len(card_ids) == 20,
    }


@app.put("/v1/cards/deck")
def save_player_card_deck(body: CardDeckRequest, player_id: Player):
    unknown = [card_id for card_id in body.cardIds if card_id not in TACTICAL_CARDS]
    if unknown:
        raise HTTPException(422, "El mazo contiene cartas que no pertenecen al catálogo oficial.")
    counts: dict[str, int] = {}
    for card_id in body.cardIds:
        counts[card_id] = counts.get(card_id, 0) + 1
        card = TACTICAL_CARDS[card_id]
        limit = 1 if card["rarity"] == "LEGENDARY" else 2
        if counts[card_id] > limit:
            raise HTTPException(422, f"La carta {card_id} supera el límite de {limit} copia(s).")
    now = int(time.time())
    with connect() as db:
        db.execute(
            "INSERT INTO player_card_decks(player_id,card_ids_json,updated_at) VALUES(?,?,?) "
            "ON CONFLICT(player_id) DO UPDATE SET card_ids_json=excluded.card_ids_json,updated_at=excluded.updated_at",
            (player_id, json.dumps(body.cardIds), now),
        )
    return {"cardIds": body.cardIds, "updatedAt": now, "saved": True, "isComplete": len(body.cardIds) == 20}


@app.put("/v1/pvp/team")
def set_player_team(body: TeamRequest, player_id: Player):
    if len(set(body.creatureIds)) != 3:
        raise HTTPException(422, "El equipo necesita tres criaturas diferentes.")
    unknown = [creature_id for creature_id in body.creatureIds if creature_id not in CREATURES]
    if unknown:
        raise HTTPException(422, "El equipo contiene criaturas que no pertenecen al catálogo oficial.")
    with connect() as db:
        queued = db.execute("SELECT 1 FROM queue WHERE player_id=?", (player_id,)).fetchone()
        if queued:
            raise HTTPException(409, "Cancela la cola antes de cambiar tu equipo.")
        active = db.execute(
            "SELECT state_json FROM matches WHERE (player_a=? OR player_b=?)",
            (player_id, player_id),
        ).fetchall()
        if any(json.loads(row["state_json"])["status"] == "ACTIVE" for row in active):
            raise HTTPException(409, "No puedes cambiar el equipo durante una partida.")
        db.execute(
            "INSERT INTO player_teams(player_id,creature_ids_json,updated_at) VALUES(?,?,?) "
            "ON CONFLICT(player_id) DO UPDATE SET creature_ids_json=excluded.creature_ids_json,updated_at=excluded.updated_at",
            (player_id, json.dumps(body.creatureIds), int(time.time())),
        )
    return {"playerId": player_id, "creatureIds": body.creatureIds}


@app.post("/v1/auth/register", status_code=201)
def register(body: Credentials):
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    salt = secrets.token_bytes(16)
    player_id = str(uuid.uuid4())
    try:
        with connect() as db:
            db.execute("INSERT INTO players(id,username,password_salt,password_hash,created_at) VALUES(?,?,?,?,?)",
                       (player_id, body.username, salt, password_digest(body.password, salt), int(time.time())))
    except sqlite3.IntegrityError:
        raise HTTPException(409, "Nombre de jugador no disponible.")
    return {"playerId": player_id, "username": body.username}


@app.post("/v1/auth/login")
def login(body: Credentials):
    if len(JWT_SECRET) < 32:
        raise HTTPException(503, "Autenticación no configurada.")
    with connect() as db:
        row = db.execute("SELECT id,password_salt,password_hash FROM players WHERE username=? COLLATE NOCASE",
                         (body.username,)).fetchone()
    # Always run scrypt, even for an unknown username, to reduce account-enumeration timing leaks.
    dummy_salt = b"hecate-pvp-dummy!"
    candidate = password_digest(body.password, row["password_salt"] if row else dummy_salt)
    expected = row["password_hash"] if row else bytes(32)
    if not row or not hmac.compare_digest(candidate, expected):
        raise HTTPException(401, "Credenciales incorrectas.")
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
    winner = db.execute("SELECT rating FROM players WHERE id=?", (winner_id,)).fetchone()
    loser = db.execute("SELECT rating FROM players WHERE id=?", (loser_id,)).fetchone()
    if not winner or not loser:
        raise HTTPException(500, "Participante inexistente al liquidar la partida.")
    expected_winner = 1.0 / (1.0 + 10 ** ((loser["rating"] - winner["rating"]) / 400.0))
    winner_delta = max(1, round(32 * (1.0 - expected_winner)))
    loser_delta = -winner_delta
    winner_points, loser_points = 25, 5
    db.execute(
        "UPDATE players SET rating=rating+?,wins=wins+1,pvp_points=pvp_points+?,matches_played=matches_played+1 WHERE id=?",
        (winner_delta, winner_points, winner_id),
    )
    db.execute(
        "UPDATE players SET rating=MAX(0,rating+?),losses=losses+1,pvp_points=pvp_points+?,matches_played=matches_played+1 WHERE id=?",
        (loser_delta, loser_points, loser_id),
    )
    settled_at = int(time.time())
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


def snapshot(match_id: str, state: dict, viewer_id: str | None = None) -> dict:
    public = json.loads(json.dumps(state))
    own_hand = []
    own_energy = 0
    for team in public.get("teams", []):
        if viewer_id and team.get("playerId") == viewer_id:
            own_hand = team.pop("hand", [])
            own_energy = team.get("energy", 0)
        else:
            team.pop("hand", None)
        team.pop("drawPile", None)
        team.pop("discardPile", None)
    if viewer_id:
        public["myHand"] = own_hand
        public["myEnergy"] = own_energy
    return {"matchId": match_id, **public}


def draw_cards(team: dict, amount: int) -> int:
    drawn = 0
    for _ in range(max(0, min(amount, 5))):
        if not team.get("drawPile") and team.get("discardPile"):
            team["drawPile"] = team["discardPile"]
            team["discardPile"] = []
            random.shuffle(team["drawPile"])
        if not team.get("drawPile"):
            break
        team.setdefault("hand", []).append(team["drawPile"].pop())
        drawn += 1
    return drawn


@app.post("/v1/pvp/queue")
def join_queue(player_id: Player):
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        active = db.execute("SELECT id FROM matches WHERE (player_a=? OR player_b=?)",
                            (player_id, player_id)).fetchall()
        for row in active:
            state = json.loads(db.execute("SELECT state_json FROM matches WHERE id=?", (row["id"],)).fetchone()[0])
            if state["status"] == "ACTIVE":
                db.rollback()
                raise HTTPException(409, "Ya tienes una partida activa.")
        own_team = db.execute("SELECT creature_ids_json FROM player_teams WHERE player_id=?", (player_id,)).fetchone()
        if not own_team:
            db.rollback()
            raise HTTPException(409, "Configura primero tu equipo PvP de tres criaturas.")
        existing = db.execute("SELECT player_id FROM queue WHERE player_id=?", (player_id,)).fetchone()
        if existing:
            db.rollback()
            return {"ticketId": player_id, "status": "QUEUED"}
        opponent = db.execute("SELECT player_id FROM queue WHERE player_id<>? ORDER BY joined_at,player_id LIMIT 1",
                              (player_id,)).fetchone()
        if not opponent:
            db.execute("INSERT INTO queue(player_id,joined_at) VALUES(?,?)", (player_id, int(time.time())))
            db.commit()
            return {"ticketId": player_id, "status": "QUEUED"}
        other = opponent["player_id"]
        opponent_team = db.execute("SELECT creature_ids_json FROM player_teams WHERE player_id=?", (other,)).fetchone()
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

        fighters_a = build_fighters(opponent_team["creature_ids_json"])
        fighters_b = build_fighters(own_team["creature_ids_json"])

        def build_card_state(account_id: str):
            saved = db.execute("SELECT card_ids_json FROM player_card_decks WHERE player_id=?", (account_id,)).fetchone()
            saved_ids = json.loads(saved["card_ids_json"]) if saved else []
            deck_ids = saved_ids if len(saved_ids) == 20 else list(STARTER_DECK_DATA["decks"]["agresion"])
            random.shuffle(deck_ids)
            card_team = {"drawPile": deck_ids, "discardPile": [], "hand": [], "energy": 3, "maxEnergy": 6}
            draw_cards(card_team, 5)
            return card_team

        cards_a = build_card_state(other)
        cards_b = build_card_state(player_id)
        created_at = int(time.time())
        state = {"revision": 0, "status": "ACTIVE", "turnPlayerId": other,
                 "presence": {other: created_at, player_id: created_at},
                 "disconnectGraceSeconds": DISCONNECT_GRACE_SECONDS,
                 "teams": [{"playerId": other, "fighters": fighters_a, "activeIndex": 0, "guard": False, **cards_a},
                           {"playerId": player_id, "fighters": fighters_b, "activeIndex": 0, "guard": False, **cards_b}]}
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
            return state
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
            # Presence refresh is transport metadata, not a game-state mutation.
            # Keep the combat revision stable so heartbeat cannot invalidate a
            # player's action while the two clients are polling the same turn.
            presence[player_id] = now
            state["presence"] = presence
        db.execute("UPDATE matches SET state_json=? WHERE id=?", (json.dumps(state), match_id))
        db.commit()
    return state


@app.post("/v1/pvp/matches/{match_id}/heartbeat")
def match_heartbeat(match_id: str, player_id: Player):
    state = update_presence(match_id, player_id)
    return {"status": state["status"], "revision": state["revision"],
            "opponentDisconnected": state.get("finishReason") == "OPPONENT_DISCONNECTED",
            "match": snapshot(match_id, state, player_id)}


@app.post("/v1/pvp/matches/{match_id}/reconnect")
def reconnect_match(match_id: str, player_id: Player):
    state = update_presence(match_id, player_id)
    return {"reconnected": state["status"] == "ACTIVE", "status": state["status"], "match": snapshot(match_id, state, player_id)}


@app.get("/v1/pvp/matches/{match_id}")
def get_match(match_id: str, player_id: Player):
    with connect() as db:
        row = get_authorized_match(db, match_id, player_id)
        return snapshot(match_id, json.loads(row["state_json"]), player_id)


@app.post("/v1/pvp/matches/{match_id}/actions")
def submit_action(match_id: str, body: ActionRequest, player_id: Player):
    try:
        uuid.UUID(body.actionId)
    except ValueError:
        raise HTTPException(422, "actionId debe ser UUID.")
    if body.type not in {"BASIC_ATTACK", "ELEMENTAL_SKILL", "GUARD", "SWITCH", "SURRENDER", "CARD_PLAY"}:
        raise HTTPException(422, "Acción no reconocida.")
    if body.type != "SWITCH" and body.switchTo is not None:
        raise HTTPException(422, "switchTo solo se admite al cambiar de criatura.")
    if body.type not in {"BASIC_ATTACK", "CARD_PLAY"} and body.targetSlot is not None:
        raise HTTPException(422, "targetSlot solo se admite al atacar o jugar una carta.")
    if body.type == "CARD_PLAY" and not body.cardId:
        raise HTTPException(422, "Indica cardId para jugar una carta.")
    if body.type != "CARD_PLAY" and body.cardId is not None:
        raise HTTPException(422, "cardId solo se admite al jugar una carta.")
    with connect() as db:
        db.execute("BEGIN IMMEDIATE")
        previous = db.execute(
            "SELECT result_json,player_id,match_id FROM actions WHERE action_id=?",
            (body.actionId,),
        ).fetchone()
        if previous:
            if previous["player_id"] != player_id or previous["match_id"] != match_id:
                db.rollback()
                raise HTTPException(409, "actionId ya utilizado.")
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
        if body.type == "CARD_PLAY":
            card = TACTICAL_CARDS.get(body.cardId)
            if card is None:
                db.rollback()
                raise HTTPException(422, "Carta no incluida en el catálogo oficial.")
            if body.cardId not in own.get("hand", []):
                db.rollback()
                raise HTTPException(409, "Esa carta no está en tu mano.")
            if int(card["cost"]) > int(own.get("energy", 0)):
                db.rollback()
                raise HTTPException(409, "No tienes energía suficiente.")
            own_index = own.get("activeIndex", 0)
            enemy_index = enemy.get("activeIndex", 0)
            ally, rival = own["fighters"][own_index], enemy["fighters"][enemy_index]
            if ally["hp"] <= 0 or rival["hp"] <= 0:
                db.rollback()
                raise HTTPException(409, "No hay objetivo activo válido.")
            if card["enemy"] and body.targetSlot is not None and body.targetSlot != enemy_index:
                db.rollback()
                raise HTTPException(422, "Solo puedes seleccionar al rival activo.")
            if not card["enemy"] and body.targetSlot is not None:
                db.rollback()
                raise HTTPException(422, "Esta carta no admite objetivo rival.")
            own["energy"] -= int(card["cost"])
            own["hand"].remove(body.cardId)
            own.setdefault("discardPile", []).append(body.cardId)
            effect, value = card["effect"], int(card["value"])
            applied = 0
            if effect == "DAMAGE":
                applied = max(0, value - int(rival.get("guard", 0)))
                rival["hp"] = max(0, rival["hp"] - applied)
                rival["guard"] = max(0, int(rival.get("guard", 0)) - value)
            elif effect == "SHIELD":
                applied = value
                ally["guard"] = int(ally.get("guard", 0)) + value
            elif effect == "HEAL":
                applied = min(value, ally["maxHp"] - ally["hp"])
                ally["hp"] += applied
            elif effect == "POISON":
                rival["poison"] = max(int(rival.get("poison", 0)), value)
                rival["poisonTurns"] = 2
                applied = value
            elif effect == "DRAW":
                applied = draw_cards(own, value)
            elif effect == "ENERGY":
                applied = min(value, int(own.get("maxEnergy", 6)) - int(own.get("energy", 0)))
                own["energy"] += applied
            state["lastCard"] = {"playerId": player_id, "cardId": body.cardId, "name": card["name"], "effect": effect, "value": applied}
        elif body.type in {"BASIC_ATTACK", "ELEMENTAL_SKILL"}:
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
                for fighter in own["fighters"]:
                    if fighter.get("poisonTurns", 0) > 0 and fighter["hp"] > 0:
                        fighter["hp"] = max(0, fighter["hp"] - int(fighter.get("poison", 0)))
                        fighter["poisonTurns"] -= 1
                        if fighter["poisonTurns"] == 0:
                            fighter["poison"] = 0
                if all(f["hp"] == 0 for f in own["fighters"]):
                    state["status"] = "FINISHED"
                    state["winnerPlayerId"] = enemy["playerId"]
                    state["turnPlayerId"] = None
                else:
                    state["turnPlayerId"] = enemy["playerId"]
                    enemy["energy"] = min(int(enemy.get("maxEnergy", 6)), int(enemy.get("energy", 0)) + 1)
                    draw_cards(enemy, 1)
        state["revision"] += 1
        result = {"actionId": body.actionId, "accepted": True, "revision": state["revision"],
                  "actionType": body.type, "cardId": body.cardId, "acceptedAt": int(time.time()),
                  "state": snapshot(match_id, state, player_id), "replayed": False}
        settlement = settle_match(db, match_id, state)
        if settlement:
            result["settlement"] = settlement
        db.execute("UPDATE matches SET state_json=? WHERE id=?", (json.dumps(state), match_id))
        db.execute("INSERT INTO actions(action_id,match_id,player_id,result_json) VALUES(?,?,?,?)",
                   (body.actionId, match_id, player_id, json.dumps(result)))
        db.commit()
    return result


@app.get("/v1/pvp/leaderboard")
def leaderboard(limit: int = 50):
    if not 1 <= limit <= 100:
        raise HTTPException(422, "limit debe estar entre 1 y 100.")
    with connect() as db:
        rows = db.execute(
            "SELECT id,username,rating,wins,losses,pvp_points,matches_played FROM players "
            "ORDER BY rating DESC,created_at ASC LIMIT ?", (limit,)
        ).fetchall()
    return {"entries": [
        {"rank": i + 1, "playerId": row["id"], "username": row["username"],
         "rating": row["rating"], "wins": row["wins"], "losses": row["losses"],
         "pvpPoints": row["pvp_points"], "matchesPlayed": row["matches_played"]}
        for i, row in enumerate(rows)
    ]}



@app.get("/v1/pvp/profile")
def pvp_profile(player_id: Player):
    with connect() as db:
        row = db.execute(
            "SELECT username,rating,wins,losses,pvp_points,matches_played FROM players WHERE id=?",
            (player_id,),
        ).fetchone()
    return {
        "username": row["username"], "rating": row["rating"],
        "wins": row["wins"], "losses": row["losses"],
        "pvpPoints": row["pvp_points"], "matchesPlayed": row["matches_played"],
    }


@app.get("/v1/pvp/history")
def pvp_history(player_id: Player, limit: int = 20):
    if not 1 <= limit <= 50:
        raise HTTPException(422, "limit debe estar entre 1 y 50.")
    with connect() as db:
        rows = db.execute(
            "SELECT s.match_id,s.winner_id,s.loser_id,s.winner_rating_delta,"
            "s.loser_rating_delta,s.winner_points,s.loser_points,s.settled_at "
            "FROM settlements s WHERE s.winner_id=? OR s.loser_id=? "
            "ORDER BY s.settled_at DESC LIMIT ?", (player_id, player_id, limit)
        ).fetchall()
    return {"matches": [
        {"matchId": row["match_id"], "result": "WIN" if row["winner_id"] == player_id else "LOSS",
         "ratingDelta": row["winner_rating_delta"] if row["winner_id"] == player_id else row["loser_rating_delta"],
         "pvpPoints": row["winner_points"] if row["winner_id"] == player_id else row["loser_points"],
         "settledAt": row["settled_at"]}
        for row in rows
    ]}
