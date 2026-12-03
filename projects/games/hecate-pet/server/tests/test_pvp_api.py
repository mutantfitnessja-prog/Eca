import uuid

import pytest
from fastapi.testclient import TestClient

from app import main


@pytest.fixture()
def client(tmp_path, monkeypatch):
    monkeypatch.setattr(main, "DB_PATH", str(tmp_path / "test.sqlite3"))
    monkeypatch.setattr(main, "JWT_SECRET", "test-secret-that-is-at-least-thirty-two-characters")
    main.init_db()
    return TestClient(main.app)


def account(client, username):
    response = client.post("/v1/auth/register", json={"username": username, "password": "secure-pass-123"})
    assert response.status_code == 201
    token = client.post("/v1/auth/login", json={"username": username, "password": "secure-pass-123"})
    assert token.status_code == 200
    return {"Authorization": "Bearer " + token.json()["accessToken"]}


def test_two_human_players_match_and_take_server_validated_turns(client):
    a = account(client, "player_one")
    b = account(client, "player_two")
    assert client.post("/v1/pvp/queue", headers=a).json()["status"] == "QUEUED"
    matched = client.post("/v1/pvp/queue", headers=b).json()
    assert matched["status"] == "MATCHED"
    match_id = matched["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    assert len(state["teams"]) == 2
    assert all(len(team["fighters"]) == 3 for team in state["teams"])
    # The first queued player owns the first turn.
    first = state["turnPlayerId"]
    headers = a if first == client.get("/v1/pvp/matches/{match_id}", headers=a).json()["teams"][0]["playerId"] else b
    action = {"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "BASIC_ATTACK", "targetSlot": 0}
    accepted = client.post(f"/v1/pvp/matches/{match_id}/actions", json=action, headers=headers)
    assert accepted.status_code == 200
    assert accepted.json()["revision"] == 1
    replay = client.post(f"/v1/pvp/matches/{match_id}/actions", json=action, headers=headers)
    assert replay.status_code == 200 and replay.json()["replayed"] is True


def test_nonparticipant_cannot_read_match(client):
    a = account(client, "player_alpha")
    b = account(client, "player_beta")
    stranger = account(client, "player_gamma")
    client.post("/v1/pvp/queue", headers=a)
    match = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    assert client.get(f"/v1/pvp/matches/{match}", headers=stranger).status_code == 403


def test_unsupported_card_action_is_rejected_not_simulated(client):
    a = account(client, "player_delta")
    b = account(client, "player_epsilon")
    client.post("/v1/pvp/queue", headers=a)
    match = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match}", headers=a).json()
    first_id = state["turnPlayerId"]
    first = a if first_id == state["teams"][0]["playerId"] else b
    response = client.post(f"/v1/pvp/matches/{match}/actions",
                           headers=first,
                           json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "PLAY_CARD"})
    assert response.status_code == 422


def test_missing_auth_is_rejected(client):
    assert client.post("/v1/pvp/queue").status_code == 401
