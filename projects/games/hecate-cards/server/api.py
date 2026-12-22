"""Authenticated FastAPI boundary for server-authoritative match actions.

A production repository adapter must implement apply_action_atomic with a
database transaction and row-level locking. No in-memory production fallback
is provided by design.
"""
from __future__ import annotations

from typing import Any, Callable, Protocol

from fastapi import Depends, FastAPI, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, model_validator

from engine.rules_engine import Match, RuleViolation, apply_action


class MatchRepository(Protocol):
    async def apply_action_atomic(
        self, match_id: str, action: dict[str, Any]
    ) -> tuple[Match, list[dict[str, Any]]]:
        """Lock match, load state, apply action, persist state and action ID atomically."""
        ...


class ActionPayload(BaseModel):
    model_config = ConfigDict(extra="forbid")

    action_id: str
    type: str
    card_instance_id: str | None = None
    attacker_instance_id: str | None = None
    target: dict[str, Any] | None = None

    @model_validator(mode="after")
    def validate_action_shape(self) -> "ActionPayload":
        if not self.action_id.strip():
            raise ValueError("action_id cannot be empty")
        if self.type not in {"play_card", "attack", "end_turn", "concede"}:
            raise ValueError("unsupported action type")
        if self.type == "play_card" and not self.card_instance_id:
            raise ValueError("card_instance_id is required")
        if self.type == "attack":
            if not self.attacker_instance_id or self.target is None:
                raise ValueError("attack requires attacker_instance_id and target")
        return self


def public_match_view(match: Match) -> dict[str, Any]:
    """Return public match state without exposing either player's hand or deck."""
    return {
        "active_player_id": match.active_player_id,
        "turn_number": match.turn_number,
        "phase": match.phase,
        "winner_id": match.winner_id,
        "is_draw": match.is_draw,
        "players": {
            player_id: {
                "hero_health": player.hero_health,
                "hero_shield": player.hero_shield,
                "energy": player.energy,
                "max_energy": player.max_energy,
                "hand_count": len(player.hand),
                "deck_count": len(player.deck),
                "board": [
                    {
                        "instance_id": creature.instance_id,
                        "card_id": creature.card_id,
                        "attack": creature.attack,
                        "health": creature.health,
                        "max_health": creature.max_health,
                        "shield": creature.shield,
                        "bleed": creature.bleed,
                        "silenced": creature.silenced,
                    }
                    for creature in player.board
                ],
            }
            for player_id, player in match.players.items()
        },
    }


def create_app(
    repository: MatchRepository,
    authenticate_token: Callable[[str], str | None],
) -> FastAPI:
    app = FastAPI(title="HÉCATE CARDS API", version="0.1.0")
    bearer = HTTPBearer(auto_error=False)

    async def current_player(
        credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
    ) -> str:
        if credentials is None or credentials.scheme.lower() != "bearer":
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Bearer token required",
            )
        player_id = authenticate_token(credentials.credentials)
        if not player_id:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid or expired token",
            )
        return player_id

    @app.get("/health")
    async def health() -> dict[str, str]:
        return {"service": "hecate-cards-api", "status": "ok"}

    @app.post("/matches/{match_id}/actions")
    async def submit_action(
        match_id: str,
        payload: ActionPayload,
        player_id: str = Depends(current_player),
    ) -> dict[str, Any]:
        action = payload.model_dump(exclude_none=True)
        # Actor identity is derived from the verified token, never from request JSON.
        action["actor_id"] = player_id
        try:
            match, events = await repository.apply_action_atomic(match_id, action)
        except KeyError:
            raise HTTPException(status_code=404, detail="Match not found")
        except RuleViolation as exc:
            raise HTTPException(status_code=409, detail=str(exc))
        return {"events": events, "match": public_match_view(match)}

    return app
