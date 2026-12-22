"""SQLAlchemy persistence adapter for authoritative match transitions."""
from __future__ import annotations

from copy import deepcopy
from typing import Any

from sqlalchemy import DateTime, ForeignKey, Integer, JSON, String, Uuid, func, select
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.ext.asyncio import AsyncSession, async_sessionmaker
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column

from engine.rules_engine import Creature, Match, Player, RuleViolation, apply_action


class Base(DeclarativeBase):
    pass


JSON_DOCUMENT = JSON().with_variant(JSONB(), "postgresql")


class PlayerRecord(Base):
    __tablename__ = "players"

    id: Mapped[str] = mapped_column(Uuid(as_uuid=False), primary_key=True)
    username: Mapped[str] = mapped_column(String(32), nullable=False, unique=True)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="active")
    created_at: Mapped[Any] = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )


class MatchRecord(Base):
    __tablename__ = "matches"

    id: Mapped[str] = mapped_column(Uuid(as_uuid=False), primary_key=True)
    state: Mapped[dict[str, Any]] = mapped_column(JSON_DOCUMENT, nullable=False)
    version: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="active")
    created_at: Mapped[Any] = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )
    updated_at: Mapped[Any] = mapped_column(
        DateTime(timezone=True), server_default=func.now(),
        onupdate=func.now(), nullable=False
    )


class MatchActionRecord(Base):
    __tablename__ = "match_actions"

    match_id: Mapped[str] = mapped_column(
        Uuid(as_uuid=False), ForeignKey("matches.id", ondelete="CASCADE"),
        primary_key=True
    )
    action_id: Mapped[str] = mapped_column(String(128), primary_key=True)
    actor_id: Mapped[str] = mapped_column(
        Uuid(as_uuid=False), ForeignKey("players.id"), nullable=False
    )
    payload: Mapped[dict[str, Any]] = mapped_column(JSON_DOCUMENT, nullable=False)
    events: Mapped[list[dict[str, Any]]] = mapped_column(JSON_DOCUMENT, nullable=False)
    resulting_version: Mapped[int] = mapped_column(Integer, nullable=False)
    created_at: Mapped[Any] = mapped_column(
        DateTime(timezone=True), server_default=func.now(), nullable=False
    )


def match_to_document(match: Match) -> dict[str, Any]:
    return {
        "players": {
            player_id: {
                "player_id": player.player_id,
                "hero_health": player.hero_health,
                "hero_shield": player.hero_shield,
                "energy": player.energy,
                "max_energy": player.max_energy,
                "hand": deepcopy(player.hand),
                "deck": deepcopy(player.deck),
                "board": [vars(creature).copy() for creature in player.board],
                "graveyard": deepcopy(player.graveyard),
                "fatigue": player.fatigue,
            }
            for player_id, player in match.players.items()
        },
        "active_player_id": match.active_player_id,
        "turn_number": match.turn_number,
        "phase": match.phase,
        "winner_id": match.winner_id,
        "is_draw": match.is_draw,
        "processed_action_ids": sorted(match.processed_action_ids),
    }


def match_from_document(document: dict[str, Any]) -> Match:
    players: dict[str, Player] = {}
    for player_id, data in document["players"].items():
        board = [Creature(**creature) for creature in data.get("board", [])]
        players[player_id] = Player(
            player_id=data.get("player_id", player_id),
            hero_health=data.get("hero_health", 40),
            hero_shield=data.get("hero_shield", 0),
            energy=data.get("energy", 0),
            max_energy=data.get("max_energy", 0),
            hand=deepcopy(data.get("hand", [])),
            deck=deepcopy(data.get("deck", [])),
            board=board,
            graveyard=deepcopy(data.get("graveyard", [])),
            fatigue=data.get("fatigue", 0),
        )
    return Match(
        players=players,
        active_player_id=document["active_player_id"],
        turn_number=document.get("turn_number", 1),
        phase=document.get("phase", "main"),
        winner_id=document.get("winner_id"),
        is_draw=document.get("is_draw", False),
        processed_action_ids=set(document.get("processed_action_ids", [])),
    )


class SqlAlchemyMatchRepository:
    """Persistent repository; PostgreSQL row locks serialize same-match actions.

    For SQLite unit tests, FOR UPDATE is not available; production deployment
    must use PostgreSQL and the supplied SQL migration.
    """

    def __init__(self, sessions: async_sessionmaker[AsyncSession]):
        self.sessions = sessions

    async def create_match(self, match_id: str, match: Match) -> None:
        async with self.sessions() as session:
            async with session.begin():
                session.add(MatchRecord(
                    id=match_id,
                    state=match_to_document(match),
                    version=0,
                    status=match.phase,
                ))

    async def apply_action_atomic(
        self, match_id: str, action: dict[str, Any]
    ) -> tuple[Match, list[dict[str, Any]]]:
        async with self.sessions() as session:
            async with session.begin():
                statement = (
                    select(MatchRecord)
                    .where(MatchRecord.id == match_id)
                    .with_for_update()
                )
                record = (await session.execute(statement)).scalar_one_or_none()
                if record is None:
                    raise KeyError(match_id)

                current = match_from_document(record.state)
                action_id = action["action_id"]
                if action_id in current.processed_action_ids:
                    return deepcopy(current), [{
                        "type": "duplicate_action_ignored",
                        "action_id": action_id,
                    }]

                updated, events = apply_action(current, action)
                next_version = record.version + 1
                record.state = match_to_document(updated)
                record.version = next_version
                record.status = updated.phase
                session.add(MatchActionRecord(
                    match_id=match_id,
                    action_id=action_id,
                    actor_id=action["actor_id"],
                    payload=deepcopy(action),
                    events=deepcopy(events),
                    resulting_version=next_version,
                ))
                return deepcopy(updated), events
