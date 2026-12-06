import asyncio
import unittest
from copy import deepcopy

from fastapi.testclient import TestClient

from engine.rules_engine import Match, Player, apply_action, new_match
from server.api import create_app


class TestMatchRepository:
    """Test-only adapter; production must use transactional persistent storage."""

    def __init__(self, matches: dict[str, Match]):
        self.matches = matches
        self.lock = asyncio.Lock()

    async def apply_action_atomic(self, match_id, action):
        async with self.lock:
            if match_id not in self.matches:
                raise KeyError(match_id)
            updated, events = apply_action(self.matches[match_id], action)
            self.matches[match_id] = updated
            return deepcopy(updated), events


class MatchApiTests(unittest.TestCase):
    def setUp(self):
        match = new_match(
            Player("p1", hand=[{
                "instance_id": "c1", "card_id": "lunar_guard",
                "type": "creature", "cost": 1, "attack": 2, "health": 3
            }]),
            Player("p2"),
        )
        self.repository = TestMatchRepository({"match-1": match})
        self.tokens = {"token-p1": "p1", "token-p2": "p2"}
        self.client = TestClient(create_app(
            self.repository, lambda token: self.tokens.get(token)
        ))

    def test_health(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["status"], "ok")

    def test_action_uses_authenticated_identity(self):
        response = self.client.post(
            "/matches/match-1/actions",
            headers={"Authorization": "Bearer token-p1"},
            json={
                "action_id": "api-summon-1",
                "type": "play_card",
                "card_instance_id": "c1"
            },
        )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertEqual(body["match"]["players"]["p1"]["board"][0]["instance_id"], "c1")
        self.assertNotIn("hand", body["match"]["players"]["p1"])
        self.assertEqual(body["match"]["players"]["p1"]["hand_count"], 0)

    def test_client_cannot_spoof_actor_id(self):
        response = self.client.post(
            "/matches/match-1/actions",
            headers={"Authorization": "Bearer token-p1"},
            json={
                "action_id": "spoof",
                "type": "end_turn",
                "actor_id": "p2"
            },
        )
        self.assertEqual(response.status_code, 422)

    def test_wrong_player_cannot_act(self):
        response = self.client.post(
            "/matches/match-1/actions",
            headers={"Authorization": "Bearer token-p2"},
            json={"action_id": "wrong-turn", "type": "end_turn"},
        )
        self.assertEqual(response.status_code, 409)

    def test_duplicate_action_is_idempotent(self):
        payload = {
            "action_id": "duplicate-1",
            "type": "play_card",
            "card_instance_id": "c1"
        }
        headers = {"Authorization": "Bearer token-p1"}
        first = self.client.post("/matches/match-1/actions", headers=headers, json=payload)
        second = self.client.post("/matches/match-1/actions", headers=headers, json=payload)
        self.assertEqual(first.status_code, 200)
        self.assertEqual(second.status_code, 200)
        self.assertEqual(
            second.json()["events"][0]["type"],
            "duplicate_action_ignored"
        )
        self.assertEqual(
            len(self.repository.matches["match-1"].players["p1"].board), 1
        )

    def test_unknown_match_is_not_found(self):
        response = self.client.post(
            "/matches/missing/actions",
            headers={"Authorization": "Bearer token-p1"},
            json={"action_id": "missing", "type": "end_turn"},
        )
        self.assertEqual(response.status_code, 404)


if __name__ == "__main__":
    unittest.main()
