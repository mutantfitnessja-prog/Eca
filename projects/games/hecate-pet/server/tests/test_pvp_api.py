import time
import uuid
from concurrent.futures import ThreadPoolExecutor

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
    headers = {"Authorization": "Bearer " + token.json()["accessToken"]}
    team = client.put(
        "/v1/pvp/team",
        headers=headers,
        json={"creatureIds": ["umbra-wolf", "moon-raven", "ash-kitten"]},
    )
    assert team.status_code == 200
    return headers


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
    headers = a if first == state["teams"][0]["playerId"] else b
    other_headers = b if headers is a else a
    # The non-active player cannot submit a move.
    rejected = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "BASIC_ATTACK", "targetSlot": 0},
        headers=other_headers,
    )
    assert rejected.status_code == 409
    action = {"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "BASIC_ATTACK", "targetSlot": 0}
    accepted = client.post(f"/v1/pvp/matches/{match_id}/actions", json=action, headers=headers)
    assert accepted.status_code == 200
    assert accepted.json()["revision"] == 1
    replay = client.post(f"/v1/pvp/matches/{match_id}/actions", json=action, headers=headers)
    assert replay.status_code == 200 and replay.json()["replayed"] is True


def test_1v1_queue_matches_single_creature_teams_and_records_mode(client):
    a = account(client, "solo_player_a")
    b = account(client, "solo_player_b")
    for headers, creature in ((a, "umbra-wolf"), (b, "moon-raven")):
        response = client.put(
            "/v1/pvp/team?mode=1v1", headers=headers, json={"creatureIds": [creature]}
        )
        assert response.status_code == 200
    assert client.post("/v1/pvp/queue?mode=1v1", headers=a).json()["status"] == "QUEUED"
    matched = client.post("/v1/pvp/queue?mode=1v1", headers=b)
    assert matched.status_code == 200
    state = client.get(f"/v1/pvp/matches/{matched.json()['matchId']}", headers=a).json()
    assert state["mode"] == "1v1"
    assert all(len(team["fighters"]) == 1 for team in state["teams"])


def test_1v1_match_uses_existing_server_turn_and_settlement_rules(client):
    a = account(client, "solo_rules_a")
    b = account(client, "solo_rules_b")
    for headers, creature in ((a, "umbra-wolf"), (b, "moon-raven")):
        assert client.put(
            "/v1/pvp/team?mode=1v1", headers=headers, json={"creatureIds": [creature]}
        ).status_code == 200
    client.post("/v1/pvp/queue?mode=1v1", headers=a)
    match_id = client.post("/v1/pvp/queue?mode=1v1", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    current = a if state["turnPlayerId"] == client.get("/v1/auth/me", headers=a).json()["playerId"] else b
    surrendered = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=current,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert surrendered.status_code == 200
    assert surrendered.json()["state"]["status"] == "FINISHED"
    assert surrendered.json()["settlement"]["winnerPoints"] == 25


def test_1v1_and_3v3_keep_independent_elo_and_leaderboards(client):
    a = account(client, "elo_mode_player_a")
    b = account(client, "elo_mode_player_b")
    player_a = client.get("/v1/auth/me", headers=a).json()["playerId"]

    # Finish a 1v1 duel and verify only the 1v1 rating pool changes.
    for headers, creature in ((a, "umbra-wolf"), (b, "moon-raven")):
        assert client.put("/v1/pvp/team?mode=1v1", headers=headers, json={"creatureIds": [creature]}).status_code == 200
    client.post("/v1/pvp/queue?mode=1v1", headers=a)
    match_id = client.post("/v1/pvp/queue?mode=1v1", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    current = a if state["turnPlayerId"] == player_a else b
    result = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=current,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert result.status_code == 200
    one_v_one_rating = client.get("/v1/pvp/profile?mode=1v1", headers=a).json()["rating"]
    three_v_three_rating = client.get("/v1/pvp/profile?mode=3v3", headers=a).json()["rating"]
    assert one_v_one_rating != 1000
    assert three_v_three_rating == 1000

    # A separate 3v3 result must not overwrite the 1v1 ladder.
    for headers in (a, b):
        assert client.put(
            "/v1/pvp/team", headers=headers,
            json={"creatureIds": ["umbra-wolf", "moon-raven", "ash-kitten"]},
        ).status_code == 200
    client.post("/v1/pvp/queue?mode=3v3", headers=a)
    match_id = client.post("/v1/pvp/queue?mode=3v3", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    current = a if state["turnPlayerId"] == player_a else b
    result = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=current,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert result.status_code == 200
    assert client.get("/v1/pvp/profile?mode=1v1", headers=a).json()["rating"] == one_v_one_rating
    assert client.get("/v1/pvp/profile?mode=3v3", headers=a).json()["rating"] != 1000
    assert client.get("/v1/pvp/leaderboard?mode=1v1", headers=a).json()["mode"] == "1v1"
    assert client.get("/v1/pvp/leaderboard?mode=3v3", headers=a).json()["mode"] == "3v3"


def test_1v1_and_3v3_queues_never_cross_match(client):
    solo = account(client, "mode_solo_player")
    trio = account(client, "mode_trio_player")
    assert client.put(
        "/v1/pvp/team?mode=1v1", headers=solo, json={"creatureIds": ["umbra-wolf"]}
    ).status_code == 200
    assert client.post("/v1/pvp/queue?mode=1v1", headers=solo).json()["status"] == "QUEUED"
    assert client.post("/v1/pvp/queue?mode=3v3", headers=trio).json()["status"] == "QUEUED"
    with main.connect() as db:
        modes = {row["mode"] for row in db.execute("SELECT mode FROM queue")}
    assert modes == {"1v1", "3v3"}


def test_matchmaking_prefers_closest_rating_in_same_mode(client):
    oldest = account(client, "elo_far_waiting")
    closest = account(client, "elo_close_waiting")
    seeker = account(client, "elo_seeking_player")
    team = ["umbra-wolf", "moon-raven", "ash-kitten"]
    for headers in (oldest, closest, seeker):
        assert client.put("/v1/pvp/team", headers=headers, json={"creatureIds": team}).status_code == 200
    ids = {
        "oldest": client.get("/v1/auth/me", headers=oldest).json()["playerId"],
        "closest": client.get("/v1/auth/me", headers=closest).json()["playerId"],
        "seeker": client.get("/v1/auth/me", headers=seeker).json()["playerId"],
    }
    with main.connect() as db:
        now = int(time.time())
        db.execute(
            "UPDATE player_mode_ratings SET rating=1700 WHERE player_id=? AND mode='3v3'",
            (ids["oldest"],),
        )
        db.execute(
            "UPDATE player_mode_ratings SET rating=1100 WHERE player_id=? AND mode='3v3'",
            (ids["closest"],),
        )
        db.execute(
            "INSERT INTO queue(player_id,joined_at,mode) VALUES(?,?,?)",
            (ids["oldest"], now, "3v3"),
        )
        db.execute(
            "INSERT INTO queue(player_id,joined_at,mode) VALUES(?,?,?)",
            (ids["closest"], now + 1, "3v3"),
        )
    result = client.post("/v1/pvp/queue?mode=3v3", headers=seeker)
    assert result.status_code == 200
    assert result.json()["status"] == "MATCHED"
    state = client.get(
        f"/v1/pvp/matches/{result.json()['matchId']}", headers=seeker
    ).json()
    assert ids["closest"] in [side["playerId"] for side in state["teams"]]
    assert ids["oldest"] not in [side["playerId"] for side in state["teams"]]


def test_queue_rejects_unknown_mode(client):
    headers = account(client, "mode_invalid_player")
    response = client.post("/v1/pvp/queue?mode=2v2", headers=headers)
    assert response.status_code == 422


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



def test_readiness_reports_database_and_auth_configuration(client):
    response = client.get("/health/ready")
    assert response.status_code == 200
    assert response.json() == {
        "status": "ready",
        "database": "ok",
        "authentication": "configured",
    }


def test_readiness_fails_when_authentication_secret_is_missing(client, monkeypatch):
    monkeypatch.setattr(main, "JWT_SECRET", "short-secret")
    response = client.get("/health/ready")
    assert response.status_code == 503
    assert response.json()["detail"] == "Autenticación no configurada."



def test_stale_revision_and_invalid_target_are_rejected(client):
    a = account(client, "player_zeta")
    b = account(client, "player_eta")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    first = a if state["turnPlayerId"] == state["teams"][0]["playerId"] else b
    invalid = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=first,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "BASIC_ATTACK", "targetSlot": 3},
    )
    assert invalid.status_code == 422
    accepted = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=first,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "GUARD"},
    )
    assert accepted.status_code == 200
    stale = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=first,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "GUARD"},
    )
    assert stale.status_code == 409


def test_login_unknown_user_and_wrong_password_share_error(client):
    unknown = client.post("/v1/auth/login", json={"username": "not_registered", "password": "secure-pass-123"})
    account(client, "player_theta")
    wrong = client.post("/v1/auth/login", json={"username": "player_theta", "password": "wrong-pass-123"})
    assert unknown.status_code == wrong.status_code == 401
    assert unknown.json()["detail"] == wrong.json()["detail"]



def test_action_id_cannot_be_reused_by_another_player_or_match(client):
    a = account(client, "player_iota")
    b = account(client, "player_kappa")
    c_headers = account(client, "player_lambda")
    d_headers = account(client, "player_mu")
    client.post("/v1/pvp/queue", headers=a)
    match_one = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    client.post("/v1/pvp/queue", headers=c_headers)
    match_two = client.post("/v1/pvp/queue", headers=d_headers).json()["matchId"]
    first_state = client.get(f"/v1/pvp/matches/{match_one}", headers=a).json()
    first_headers = a if first_state["turnPlayerId"] == first_state["teams"][0]["playerId"] else b
    action_id = str(uuid.uuid4())
    payload = {"actionId": action_id, "expectedRevision": 0, "type": "GUARD"}
    assert client.post(f"/v1/pvp/matches/{match_one}/actions", headers=first_headers, json=payload).status_code == 200
    second_state = client.get(f"/v1/pvp/matches/{match_two}", headers=c_headers).json()
    second_headers = c_headers if second_state["turnPlayerId"] == second_state["teams"][0]["playerId"] else d_headers
    collision = client.post(f"/v1/pvp/matches/{match_two}/actions", headers=second_headers, json=payload)
    assert collision.status_code == 409



def test_server_catalog_matches_one_hundred_fifty_official_creatures(client):
    response = client.get("/v1/catalog/creatures")
    assert response.status_code == 200
    assert response.json()["count"] == 150
    ids = [creature["id"] for creature in response.json()["creatures"]]
    assert len(ids) == len(set(ids))
    assert "umbra-wolf" in ids and "solar-oracle-moth" in ids


def test_team_rejects_duplicate_or_unknown_creatures(client):
    headers = account(client, "player_nu")
    duplicate = client.put(
        "/v1/pvp/team",
        headers=headers,
        json={"creatureIds": ["umbra-wolf", "umbra-wolf", "ash-kitten"]},
    )
    unknown = client.put(
        "/v1/pvp/team",
        headers=headers,
        json={"creatureIds": ["umbra-wolf", "not-a-creature", "ash-kitten"]},
    )
    assert duplicate.status_code == 422
    assert unknown.status_code == 422


def test_queue_requires_a_validated_player_team(client):
    headers = account(client, "player_xi")
    with main.connect() as db:
        player_id = main.jwt.decode(headers["Authorization"][7:], main.JWT_SECRET, algorithms=["HS256"], issuer=main.JWT_ISSUER)["sub"]
        db.execute("DELETE FROM player_mode_teams WHERE player_id=? AND mode=?", (player_id, "3v3"))
    response = client.post("/v1/pvp/queue", headers=headers)
    assert response.status_code == 409



def test_team_cannot_change_while_waiting_in_queue(client):
    headers = account(client, "player_omicron")
    assert client.post("/v1/pvp/queue", headers=headers).json()["status"] == "QUEUED"
    response = client.put(
        "/v1/pvp/team",
        headers=headers,
        json={"creatureIds": ["veil-fox", "star-jellyfish", "ember-gecko"]},
    )
    assert response.status_code == 409



def _active_player(client, a, b, match_id):
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    active_id = state["turnPlayerId"]
    return (a if active_id == state["teams"][0]["playerId"] else b), (
        b if active_id == state["teams"][0]["playerId"] else a
    ), state


def test_elemental_skill_is_server_calculated_and_limited_once_per_creature(client):
    a = account(client, "player_skill_a")
    b = account(client, "player_skill_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active, other, state = _active_player(client, a, b, match_id)
    active_team = next(team for team in state["teams"] if team["playerId"] == state["turnPlayerId"])
    fighter = active_team["fighters"][active_team["activeIndex"]]
    assert fighter["element"] == "SHADOW"
    result = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "ELEMENTAL_SKILL"},
    )
    assert result.status_code == 200
    updated = result.json()["state"]
    used = next(team for team in updated["teams"] if team["playerId"] == active_team["playerId"])
    assert used["fighters"][used["activeIndex"]]["skillUsed"] is True
    assert updated["revision"] == 1
    assert client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=other,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 1, "type": "GUARD"},
    ).status_code == 200
    repeated = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 2, "type": "ELEMENTAL_SKILL"},
    )
    assert repeated.status_code == 409


def test_switch_consumes_turn_and_rejects_knocked_out_or_same_slot(client):
    a = account(client, "player_switch_a")
    b = account(client, "player_switch_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active, _, state = _active_player(client, a, b, match_id)
    same = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=active,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SWITCH", "switchTo": 0},
    )
    assert same.status_code == 422
    changed = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=active,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SWITCH", "switchTo": 1},
    )
    assert changed.status_code == 200
    own = next(team for team in changed.json()["state"]["teams"] if team["playerId"] == state["turnPlayerId"])
    assert own["activeIndex"] == 1
    assert changed.json()["state"]["turnPlayerId"] != state["turnPlayerId"]


def test_guard_reduces_next_hit_on_active_creature(client):
    a = account(client, "player_guard_a")
    b = account(client, "player_guard_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    first, second, state = _active_player(client, a, b, match_id)
    guard = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=first,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "GUARD"},
    )
    assert guard.status_code == 200
    guarded_state = guard.json()["state"]
    guarded_team = next(team for team in guarded_state["teams"] if team["playerId"] == state["turnPlayerId"])
    guarded_hp = guarded_team["fighters"][guarded_team["activeIndex"]]["hp"]
    attacking_team = next(team for team in state["teams"] if team["playerId"] == state["turnPlayerId"])
    attacker_power = attacking_team["fighters"][attacking_team["activeIndex"]]["power"]
    hit = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=second,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 1, "type": "BASIC_ATTACK"},
    )
    assert hit.status_code == 200
    after = hit.json()["state"]
    after_team = next(team for team in after["teams"] if team["playerId"] == state["turnPlayerId"])
    after_hp = after_team["fighters"][after_team["activeIndex"]]["hp"]
    assert guarded_hp - after_hp == max(1, attacker_power - 30)



def test_match_settlement_applies_elo_rewards_and_player_stats_once(client):
    a = account(client, "player_elo_a")
    b = account(client, "player_elo_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    loser = a if state["turnPlayerId"] == state["teams"][0]["playerId"] else b
    winner = b if loser is a else a
    action_id = str(uuid.uuid4())
    surrender = {
        "actionId": action_id, "expectedRevision": 0, "type": "SURRENDER"
    }
    finished = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=loser, json=surrender
    )
    assert finished.status_code == 200
    settlement = finished.json()["settlement"]
    assert settlement["winnerPoints"] == 25
    assert settlement["loserPoints"] == 5
    assert settlement["winnerRatingDelta"] == 16
    assert settlement["loserRatingDelta"] == -16

    winner_profile = client.get("/v1/pvp/profile", headers=winner).json()
    loser_profile = client.get("/v1/pvp/profile", headers=loser).json()
    assert (winner_profile["wins"], winner_profile["losses"]) == (1, 0)
    assert (loser_profile["wins"], loser_profile["losses"]) == (0, 1)
    assert winner_profile["pvpPoints"] == 25
    assert loser_profile["pvpPoints"] == 5
    assert winner_profile["rating"] == 1016
    assert loser_profile["rating"] == 984
    assert winner_profile["matchesPlayed"] == loser_profile["matchesPlayed"] == 1

    replay = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=loser, json=surrender
    )
    assert replay.status_code == 200 and replay.json()["replayed"] is True
    assert client.get("/v1/pvp/profile", headers=winner).json()["wins"] == 1
    assert client.get("/v1/pvp/profile", headers=loser).json()["losses"] == 1
    assert len(client.get("/v1/pvp/history", headers=winner).json()["matches"]) == 1


def test_leaderboard_exposes_competitive_stats_and_history_limit(client):
    a = account(client, "player_rank_a")
    response = client.get("/v1/pvp/leaderboard?limit=1")
    assert response.status_code == 200
    entry = response.json()["entries"][0]
    assert {"username", "rating", "wins", "losses", "pvpPoints", "matchesPlayed"} <= set(entry)
    assert client.get("/v1/pvp/history?limit=0", headers=a).status_code == 422



def test_active_player_wins_after_opponent_exceeds_disconnect_grace(client, monkeypatch):
    a = account(client, "player_drop_a")
    b = account(client, "player_drop_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    clock[0] += 60
    first_ping = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=b)
    assert first_ping.status_code == 200
    assert first_ping.json()["status"] == "ACTIVE"

    clock[0] += 60
    second_ping = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=b)
    assert second_ping.status_code == 200
    assert second_ping.json()["status"] == "FINISHED"
    assert second_ping.json()["opponentDisconnected"] is True
    assert second_ping.json()["match"]["winnerPlayerId"] == main.jwt.decode(
        b["Authorization"][7:], main.JWT_SECRET, algorithms=["HS256"], issuer=main.JWT_ISSUER
    )["sub"]
    assert client.get("/v1/pvp/profile", headers=b).json()["wins"] == 1
    assert client.get("/v1/pvp/profile", headers=a).json()["losses"] == 1


def test_reconnect_restores_active_match_when_both_players_were_offline(client, monkeypatch):
    a = account(client, "player_reconnect_a")
    b = account(client, "player_reconnect_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    clock[0] += main.DISCONNECT_GRACE_SECONDS + 30
    restored = client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=a)
    assert restored.status_code == 200
    assert restored.json()["reconnected"] is True
    assert restored.json()["status"] == "ACTIVE"
    assert restored.json()["match"]["presence"][
        main.jwt.decode(a["Authorization"][7:], main.JWT_SECRET, algorithms=["HS256"], issuer=main.JWT_ISSUER)["sub"]
    ] == clock[0]

    # Reconnecting a second time is safe and does not create a result.
    again = client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=b)
    assert again.status_code == 200
    assert again.json()["status"] == "ACTIVE"
    assert client.get("/v1/pvp/profile", headers=a).json()["matchesPlayed"] == 0


def test_concurrent_disconnect_heartbeats_settle_match_exactly_once(client, monkeypatch):
    a = account(client, "disconnect_race_a")
    b = account(client, "disconnect_race_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    # Keep B online while A exceeds the grace period, then race two B heartbeats.
    clock[0] += 60
    assert client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=b).json()["status"] == "ACTIVE"
    clock[0] += 60
    with ThreadPoolExecutor(max_workers=2) as pool:
        futures = [
            pool.submit(client.post, f"/v1/pvp/matches/{match_id}/heartbeat", headers=b)
            for _ in range(2)
        ]
        responses = [future.result() for future in futures]

    assert [response.status_code for response in responses] == [200, 200]
    assert all(response.json()["status"] == "FINISHED" for response in responses)
    winner_id = client.get("/v1/auth/me", headers=b).json()["playerId"]
    loser_id = client.get("/v1/auth/me", headers=a).json()["playerId"]
    with main.connect() as db:
        settlements = db.execute(
            "SELECT COUNT(*) AS n FROM settlements WHERE match_id=?", (match_id,)
        ).fetchone()["n"]
        winner_stats = db.execute(
            "SELECT wins,matches_played FROM players WHERE id=?", (winner_id,)
        ).fetchone()
        loser_stats = db.execute(
            "SELECT losses,matches_played FROM players WHERE id=?", (loser_id,)
        ).fetchone()
    assert settlements == 1
    assert tuple(winner_stats) == (1, 1)
    assert tuple(loser_stats) == (1, 1)


def test_first_returning_player_cannot_claim_win_during_mutual_reconnect_grace(client, monkeypatch):
    a = account(client, "mutual_reconnect_a")
    b = account(client, "mutual_reconnect_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    clock[0] += main.DISCONNECT_GRACE_SECONDS + 30
    first_return = client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=a)
    assert first_return.status_code == 200
    assert first_return.json()["status"] == "ACTIVE"

    # Repeated heartbeats from the first returner cannot shorten the rival's
    # newly granted recovery window.
    clock[0] += main.DISCONNECT_GRACE_SECONDS - 1
    repeated = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=a)
    assert repeated.status_code == 200
    assert repeated.json()["status"] == "ACTIVE"
    assert client.get("/v1/pvp/profile", headers=a).json()["matchesPlayed"] == 0


def test_second_player_can_reconnect_inside_mutual_reconnect_grace(client, monkeypatch):
    a = account(client, "reconn_second_a")
    b = account(client, "reconn_second_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    clock[0] += main.DISCONNECT_GRACE_SECONDS + 30
    assert client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=a).json()["status"] == "ACTIVE"
    clock[0] += 20
    second_return = client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=b)
    assert second_return.status_code == 200
    assert second_return.json()["status"] == "ACTIVE"
    assert client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()["status"] == "ACTIVE"
    assert client.get("/v1/pvp/profile", headers=a).json()["matchesPlayed"] == 0
    assert client.get("/v1/pvp/profile", headers=b).json()["matchesPlayed"] == 0


def test_nonparticipant_cannot_heartbeat_or_reconnect(client):
    a = account(client, "player_ping_a")
    b = account(client, "player_ping_b")
    stranger = account(client, "player_ping_c")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    assert client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=stranger).status_code == 403
    assert client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=stranger).status_code == 403


def test_authenticated_identity_returns_only_current_player_id_and_username(client):
    headers = account(client, "identity_player")
    identity = client.get("/v1/auth/me", headers=headers)
    assert identity.status_code == 200
    assert identity.json()["username"] == "identity_player"
    assert identity.json()["playerId"]
    assert set(identity.json()) == {"playerId", "username"}
    assert client.get("/v1/auth/me").status_code == 401


def test_heartbeat_refresh_does_not_change_combat_revision(client):
    a = account(client, "revision_ping_a")
    b = account(client, "revision_ping_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    before = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    ping = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=a)
    after = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()

    assert ping.status_code == 200
    assert after["revision"] == before["revision"]
    assert ping.json()["revision"] == before["revision"]

def test_store_catalog_is_server_owned_and_has_no_pay_to_win_items(client):
    response = client.get("/v1/store/catalog")
    assert response.status_code == 200
    payload = response.json()
    assert payload["paymentsEnabled"] is False
    assert {item["id"] for item in payload["products"]} == {
        "pass-premium", "skin-eclipse", "crystal-pack", "emote-moon",
        "banner-lunar-wolf", "frame-obsidian", "trail-moonlight", "emote-guardian"
    }
    assert all(item["priceCents"] > 0 for item in payload["products"])
    assert all(item["competitiveImpact"] == "none" for item in payload["products"])


def test_store_inventory_is_authenticated_and_player_scoped(client):
    owner = account(client, "inventory_owner")
    other = account(client, "inventory_other")
    assert client.get("/v1/store/inventory").status_code == 401

    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]
    with main.connect() as db:
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?)",
            (owner_id, "crystal-lunar", 25, 123456),
        )
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?)",
            (owner_id, "skin-eclipse", 1, 123457),
        )
        db.execute(
            "INSERT INTO player_inventory(player_id,item_id,quantity,updated_at) VALUES(?,?,?,?)",
            (owner_id, "empty-item", 0, 123458),
        )

    owner_items = client.get("/v1/store/inventory", headers=owner).json()["items"]
    other_items = client.get("/v1/store/inventory", headers=other).json()["items"]
    assert owner_items == [
        {"itemId": "crystal-lunar", "quantity": 25, "updatedAt": 123456},
        {"itemId": "skin-eclipse", "quantity": 1, "updatedAt": 123457},
    ]
    assert other_items == []


def test_store_entitlements_require_authentication_and_are_player_scoped(client):
    owner = account(client, "store_owner")
    other = account(client, "store_other")
    assert client.get("/v1/store/entitlements").status_code == 401

    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]
    with main.connect() as db:
        db.execute(
            "INSERT INTO store_entitlements(id,player_id,product_id,provider,"
            "provider_transaction_id,status,granted_at) VALUES(?,?,?,?,?,?,?)",
            ("entitlement-1", owner_id, "skin-eclipse", "test-provider",
             "txn-store-owner-1", "ACTIVE", 123456),
        )

    owner_items = client.get("/v1/store/entitlements", headers=owner).json()["entitlements"]
    other_items = client.get("/v1/store/entitlements", headers=other).json()["entitlements"]
    assert owner_items == [{
        "productId": "skin-eclipse", "provider": "test-provider",
        "transactionId": "txn-store-owner-1", "grantedAt": 123456,
    }]
    assert other_items == []




def test_battle_pass_claim_is_server_owned_idempotent_and_non_competitive(client):
    headers = account(client, "pass_claim_player")
    player_id = main.jwt.decode(
        headers["Authorization"][7:], main.JWT_SECRET,
        algorithms=["HS256"], issuer=main.JWT_ISSUER
    )["sub"]
    assert client.get("/v1/battle-pass/eclipse-1").status_code == 401
    status = client.get("/v1/battle-pass/eclipse-1", headers=headers)
    assert status.status_code == 200
    assert status.json()["seasonXp"] == 0
    assert status.json()["premiumOwned"] is False

    too_early = client.post(
        "/v1/battle-pass/claim", headers=headers,
        json={"seasonId": "eclipse-1", "tier": 1, "track": "FREE"},
    )
    assert too_early.status_code == 409

    with main.connect() as db:
        db.execute(
            "INSERT INTO battle_pass_progress(player_id,season_id,season_xp,updated_at) VALUES(?,?,?,?)",
            (player_id, "eclipse-1", main.battle_pass_required_xp(1), int(main.time.time())),
        )
        before = db.execute("SELECT pvp_points FROM players WHERE id=?", (player_id,)).fetchone()["pvp_points"]

    claimed = client.post(
        "/v1/battle-pass/claim", headers=headers,
        json={"seasonId": "eclipse-1", "tier": 1, "track": "FREE"},
    )
    assert claimed.status_code == 200
    assert claimed.json()["claimed"] is True
    assert claimed.json()["reward"]["pvpPoints"] == 0
    assert claimed.json()["pvpPointsGranted"] == 0
    replay = client.post(
        "/v1/battle-pass/claim", headers=headers,
        json={"seasonId": "eclipse-1", "tier": 1, "track": "FREE"},
    )
    assert replay.status_code == 409

    with main.connect() as db:
        after = db.execute("SELECT pvp_points FROM players WHERE id=?", (player_id,)).fetchone()["pvp_points"]
        coins = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id='coins'",
            (player_id,),
        ).fetchone()["quantity"]
    assert after == before
    assert coins == 37


def test_battle_pass_only_accepts_free_track_until_premium_is_configured(client):
    headers = account(client, "pass_premium_disabled")
    response = client.post(
        "/v1/battle-pass/claim", headers=headers,
        json={"seasonId": "eclipse-1", "tier": 1, "track": "PREMIUM"},
    )
    assert response.status_code == 422

def test_battle_pass_reward_table_is_free_non_competitive_and_bounded():
    for tier in range(1, 101):
        reward = main.battle_pass_reward(tier)
        assert reward["tier"] == tier
        assert reward["track"] == "FREE"
        assert reward["requiredXp"] == main.battle_pass_required_xp(tier)
        assert reward["coins"] == 35 + tier * 2
        assert reward["pvpPoints"] == 0
        if tier % 10 == 0:
            assert reward["itemId"] == "polvo-lunar"
            assert reward["itemQuantity"] == 5
        else:
            assert reward["itemId"] is None
            assert reward["itemQuantity"] == 0


def test_battle_pass_xp_thresholds_increase_monotonically():
    thresholds = [main.battle_pass_required_xp(tier) for tier in range(1, 101)]
    assert thresholds[0] == 1000
    assert thresholds[-1] == 347500
    assert thresholds == sorted(set(thresholds))

def test_verified_store_fulfilment_is_idempotent_and_player_scoped(client):
    owner = account(client, "fulfil_owner")
    other = account(client, "fulfil_other")
    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]
    other_id = client.get("/v1/auth/me", headers=other).json()["playerId"]

    first = main.fulfill_verified_store_purchase(
        owner_id, "crystal-pack", "stripe", "txn-fulfil-001"
    )
    assert first == {
        "fulfilled": True, "duplicate": False, "productId": "crystal-pack",
        "itemId": "crystal-lunar", "quantityGranted": 100,
    }
    replay = main.fulfill_verified_store_purchase(
        owner_id, "crystal-pack", "stripe", "txn-fulfil-001"
    )
    assert replay["duplicate"] is True

    with main.connect() as db:
        owner_balance = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id='crystal-lunar'",
            (owner_id,),
        ).fetchone()["quantity"]
        other_balance = db.execute(
            "SELECT quantity FROM player_inventory WHERE player_id=? AND item_id='crystal-lunar'",
            (other_id,),
        ).fetchone()
        entitlement_count = db.execute(
            "SELECT COUNT(*) AS n FROM store_entitlements WHERE provider_transaction_id='txn-fulfil-001'"
        ).fetchone()["n"]
    assert owner_balance == 100
    assert other_balance is None
    assert entitlement_count == 1


def test_store_fulfilment_rejects_reused_transaction_and_unavailable_premium(client):
    owner = account(client, "fulfil_conflict_owner")
    other = account(client, "fulfil_conflict_other")
    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]
    other_id = client.get("/v1/auth/me", headers=other).json()["playerId"]

    main.fulfill_verified_store_purchase(
        owner_id, "skin-eclipse", "stripe", "txn-conflict-001"
    )
    with pytest.raises(main.HTTPException) as reused:
        main.fulfill_verified_store_purchase(
            other_id, "skin-eclipse", "stripe", "txn-conflict-001"
        )
    assert reused.value.status_code == 409

    with pytest.raises(main.HTTPException) as premium:
        main.fulfill_verified_store_purchase(
            owner_id, "pass-premium", "stripe", "txn-premium-001"
        )
    assert premium.value.status_code == 409

    with pytest.raises(main.HTTPException) as unknown:
        main.fulfill_verified_store_purchase(
            owner_id, "unknown-product", "stripe", "txn-unknown-001"
        )
    assert unknown.value.status_code == 404

def test_store_purchase_history_is_authenticated_and_player_scoped(client):
    owner = account(client, "history_owner")
    other = account(client, "history_other")
    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]

    main.fulfill_verified_store_purchase(
        owner_id, "emote-moon", "stripe", "txn-history-owner-01"
    )

    assert client.get("/v1/store/history").status_code == 401
    own_history = client.get("/v1/store/history", headers=owner)
    other_history = client.get("/v1/store/history", headers=other)
    assert own_history.status_code == 200
    assert len(own_history.json()["transactions"]) == 1
    entry = own_history.json()["transactions"][0]
    assert entry["productId"] == "emote-moon"
    assert entry["amountCents"] == 249
    assert entry["status"] == "ACTIVE"
    assert entry["transactionId"] == "txn-history-owner-01"
    assert other_history.status_code == 200
    assert other_history.json()["transactions"] == []

def test_daily_and_weekly_missions_are_server_owned_scoped_and_idempotent(client, monkeypatch):
    owner = account(client, "mission_owner")
    rival = account(client, "mission_rival")
    stranger = account(client, "mission_stranger")
    owner_id = client.get("/v1/auth/me", headers=owner).json()["playerId"]
    rival_id = client.get("/v1/auth/me", headers=rival).json()["playerId"]
    now = int(main.time.time())

    initial = client.get("/v1/missions", headers=owner)
    assert initial.status_code == 200
    assert initial.json()["daily"]["missions"][0]["progress"] == 0
    assert client.get("/v1/missions").status_code == 401
    assert client.post("/v1/missions/claim", headers=owner,
                       json={"period": "daily", "missionId": "play_one"}).status_code == 409

    # Seed five distinct, already-settled human matches in the current UTC period.
    with main.connect() as db:
        for index in range(5):
            match_id = str(uuid.uuid4())
            db.execute(
                "INSERT INTO matches(id,player_a,player_b,state_json,created_at) VALUES(?,?,?,?,?)",
                (match_id, owner_id, rival_id, "{}", now),
            )
            winner_id = owner_id if index < 3 else rival_id
            loser_id = rival_id if index < 3 else owner_id
            db.execute(
                "INSERT INTO settlements(match_id,winner_id,loser_id,winner_rating_delta,loser_rating_delta,winner_points,loser_points,settled_at) "
                "VALUES(?,?,?,?,?,?,?,?)",
                (match_id, winner_id, loser_id, 10, -10, 25, 5, now),
            )

    status = client.get("/v1/missions", headers=owner).json()
    daily = {item["id"]: item for item in status["daily"]["missions"]}
    weekly = {item["id"]: item for item in status["weekly"]["missions"]}
    assert daily["play_one"]["completed"] is True
    assert daily["win_one"]["completed"] is True
    assert weekly["play_five"]["progress"] == 5
    assert weekly["win_three"]["progress"] == 3

    claim = client.post("/v1/missions/claim", headers=owner,
                        json={"period": "daily", "missionId": "play_one"})
    assert claim.status_code == 200 and claim.json()["coinsGranted"] == 100
    assert client.post("/v1/missions/claim", headers=owner,
                       json={"period": "daily", "missionId": "play_one"}).status_code == 409
    assert client.get("/v1/missions", headers=stranger).json()["daily"]["missions"][0]["progress"] == 0
    coins = client.get("/v1/store/inventory", headers=owner).json()["items"]
    assert next(item["quantity"] for item in coins if item["itemId"] == "coins") == 100


def test_mission_period_keys_use_utc_day_and_iso_week():
    # 2026-12-07 00:00:00 UTC is the start of ISO week 2026-W50.
    timestamp = 1796601600
    daily_key, daily_start, daily_end = main.mission_period("daily", timestamp)
    weekly_key, weekly_start, weekly_end = main.mission_period("weekly", timestamp)
    assert daily_key == "2026-12-07"
    assert daily_start == timestamp and daily_end == timestamp + 86400
    assert weekly_key == "2026-W50"
    assert weekly_start == timestamp and weekly_end == timestamp + 7 * 86400



def test_elo_settlement_never_reports_rating_loss_below_zero(client):
    a = account(client, "player_elo_low")
    b = account(client, "player_elo_high")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    active_id = state["turnPlayerId"]
    active_headers = a if active_id == state["teams"][0]["playerId"] else b
    loser_id = active_id
    with main.connect() as db:
        db.execute(
            "UPDATE player_mode_ratings SET rating=0 WHERE player_id=? AND mode='3v3'",
            (loser_id,),
        )
    result = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active_headers,
        json={
            "actionId": str(uuid.uuid4()),
            "expectedRevision": 0,
            "type": "SURRENDER",
        },
    )
    assert result.status_code == 200
    settlement = result.json()["settlement"]
    assert settlement["loserRatingDelta"] == 0
    assert settlement["winnerRatingDelta"] == 0
    with main.connect() as db:
        rating = db.execute("SELECT rating FROM player_mode_ratings WHERE player_id=? AND mode='3v3'", (loser_id,)).fetchone()["rating"]
    assert rating == 0


def test_database_initializes_indexes_for_matchmaking_and_history(client):
    with main.connect() as db:
        indexes = {
            row["name"] for row in db.execute(
                "SELECT name FROM sqlite_master WHERE type='index'"
            ).fetchall()
        }
    assert {
        "idx_queue_joined_at_player",
        "idx_matches_player_a_created",
        "idx_matches_player_b_created",
        "idx_actions_match_id",
        "idx_settlements_winner_time",
        "idx_settlements_loser_time",
    }.issubset(indexes)


def test_idempotency_key_rejects_replay_with_different_action_payload(client):
    a = account(client, "player_idempotency_a")
    b = account(client, "player_idempotency_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active, _, _ = _active_player(client, a, b, match_id)
    action_id = str(uuid.uuid4())
    first = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active,
        json={"actionId": action_id, "expectedRevision": 0, "type": "GUARD"},
    )
    assert first.status_code == 200
    altered_replay = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active,
        json={"actionId": action_id, "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert altered_replay.status_code == 409


def test_existing_actions_table_gets_idempotency_payload_migration(tmp_path, monkeypatch):
    import sqlite3

    database = tmp_path / "legacy.sqlite3"
    monkeypatch.setattr(main, "DB_PATH", str(database))
    with sqlite3.connect(database) as db:
        db.execute(
            "CREATE TABLE actions ("
            "action_id TEXT PRIMARY KEY, match_id TEXT NOT NULL, "
            "player_id TEXT NOT NULL, result_json TEXT NOT NULL)"
        )
    main.init_db()
    with main.connect() as db:
        columns = {row["name"] for row in db.execute("PRAGMA table_info(actions)")}
    assert "request_json" in columns


def test_jwt_rejects_expired_wrong_issuer_and_invalid_signature(client):
    headers = account(client, "jwt_security_player")
    valid_token = headers["Authorization"][7:]
    claims = main.jwt.decode(
        valid_token, main.JWT_SECRET,
        algorithms=["HS256"], issuer=main.JWT_ISSUER
    )
    player_id = claims["sub"]

    expired = main.jwt.encode(
        {"sub": player_id, "iss": main.JWT_ISSUER,
         "iat": int(main.time.time()) - 7200, "exp": int(main.time.time()) - 3600},
        main.JWT_SECRET, algorithm="HS256",
    )
    wrong_issuer = main.jwt.encode(
        {"sub": player_id, "iss": "another-service",
         "iat": int(main.time.time()), "exp": int(main.time.time()) + 3600},
        main.JWT_SECRET, algorithm="HS256",
    )
    invalid_signature = main.jwt.encode(
        {"sub": player_id, "iss": main.JWT_ISSUER,
         "iat": int(main.time.time()), "exp": int(main.time.time()) + 3600},
        "a-different-secret-that-is-also-long-enough-for-hs256",
        algorithm="HS256",
    )

    for token in (expired, wrong_issuer, invalid_signature):
        response = client.get(
            "/v1/auth/me", headers={"Authorization": f"Bearer {token}"}
        )
        assert response.status_code == 401


def test_jwt_rejects_malformed_bearer_header(client):
    account(client, "jwt_header_player")
    for value in ("", "Basic abc", "Bearer", "Bearer not-a-jwt"):
        response = client.get(
            "/v1/auth/me", headers={"Authorization": value}
        )
        assert response.status_code == 401


def test_registration_rejects_case_insensitive_duplicate_username(client):
    first = client.post(
        "/v1/auth/register",
        json={"username": "HecateRider", "password": "secure-pass-123"},
    )
    duplicate = client.post(
        "/v1/auth/register",
        json={"username": "hecaterider", "password": "another-pass-456"},
    )
    assert first.status_code == 201
    assert duplicate.status_code == 409


def test_repeated_matchmaking_join_keeps_one_ticket_and_one_queue_entry(client):
    headers = account(client, "queue_repeat_player")
    first = client.post("/v1/pvp/queue", headers=headers)
    second = client.post("/v1/pvp/queue", headers=headers)
    status = client.get("/v1/pvp/queue/status", headers=headers)

    assert first.status_code == 200
    assert second.status_code == 200
    assert first.json() == second.json()
    assert first.json()["status"] == "QUEUED"
    assert status.status_code == 200
    assert status.json()["status"] == "QUEUED"
    with main.connect() as db:
        count = db.execute(
            "SELECT COUNT(*) AS n FROM queue WHERE player_id=?",
            (client.get("/v1/auth/me", headers=headers).json()["playerId"],),
        ).fetchone()["n"]
    assert count == 1



def test_concurrent_same_turn_actions_accept_exactly_one_revision(client):
    a = account(client, "concurrent_turn_a")
    b = account(client, "concurrent_turn_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active, _, state = _active_player(client, a, b, match_id)
    assert state["revision"] == 0

    payloads = [
        {"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "GUARD"},
        {"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    ]
    with ThreadPoolExecutor(max_workers=2) as pool:
        futures = [
            pool.submit(client.post, f"/v1/pvp/matches/{match_id}/actions",
                        headers=active, json=payload)
            for payload in payloads
        ]
        responses = [future.result() for future in futures]

    assert sorted(response.status_code for response in responses) == [200, 409]
    final_state = client.get(f"/v1/pvp/matches/{match_id}", headers=active).json()
    assert final_state["revision"] == 1
    with main.connect() as db:
        count = db.execute(
            "SELECT COUNT(*) AS n FROM actions WHERE match_id=?", (match_id,)
        ).fetchone()["n"]
    assert count == 1


def test_concurrent_matchmaking_retries_create_one_queue_ticket(client):
    headers = account(client, "concurrent_queue_player")
    with ThreadPoolExecutor(max_workers=2) as pool:
        futures = [
            pool.submit(client.post, "/v1/pvp/queue", headers=headers)
            for _ in range(2)
        ]
        responses = [future.result() for future in futures]

    assert [response.status_code for response in responses] == [200, 200]
    assert responses[0].json() == responses[1].json()
    assert responses[0].json()["status"] == "QUEUED"
    with main.connect() as db:
        count = db.execute(
            "SELECT COUNT(*) AS n FROM queue WHERE player_id=?",
            (client.get("/v1/auth/me", headers=headers).json()["playerId"],),
        ).fetchone()["n"]
    assert count == 1



def test_active_match_and_action_recover_after_database_reinitialization(client):
    a = account(client, "restart_recovery_a")
    b = account(client, "restart_recovery_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active, _, state = _active_player(client, a, b, match_id)
    action = {
        "actionId": str(uuid.uuid4()),
        "expectedRevision": state["revision"],
        "type": "GUARD",
    }
    accepted = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=active, json=action
    )
    assert accepted.status_code == 200
    assert accepted.json()["revision"] == 1

    # Reopening the same persistent database models a backend process restart.
    main.init_db()

    restored = client.post(
        f"/v1/pvp/matches/{match_id}/reconnect", headers=active
    )
    assert restored.status_code == 200
    assert restored.json()["status"] == "ACTIVE"
    assert restored.json()["match"]["revision"] == 1

    replay = client.post(
        f"/v1/pvp/matches/{match_id}/actions", headers=active, json=action
    )
    assert replay.status_code == 200
    assert replay.json()["replayed"] is True
    assert replay.json()["revision"] == 1


def test_queued_ticket_survives_database_reinitialization(client):
    player = account(client, "restart_queue_player")
    queued = client.post("/v1/pvp/queue", headers=player)
    assert queued.status_code == 200
    assert queued.json()["status"] == "QUEUED"

    main.init_db()

    status = client.get("/v1/pvp/queue/status", headers=player)
    assert status.status_code == 200
    assert status.json()["status"] == "QUEUED"
    assert status.json()["ticketId"] == queued.json()["ticketId"]


def test_defeating_all_three_enemy_fighters_finishes_and_settles_match(client):
    a = account(client, "team_ko_player_a")
    b = account(client, "team_ko_player_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    initial = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    attacker_id = initial["turnPlayerId"]
    attacker_headers = a if attacker_id == initial["teams"][0]["playerId"] else b
    defender_headers = b if attacker_headers is a else a
    defender_id = next(team["playerId"] for team in initial["teams"] if team["playerId"] != attacker_id)

    state = initial
    for _ in range(100):
        if state["status"] == "FINISHED":
            break
        actor_id = state["turnPlayerId"]
        actor_headers = attacker_headers if actor_id == attacker_id else defender_headers
        action_type = "BASIC_ATTACK" if actor_id == attacker_id else "GUARD"
        response = client.post(
            f"/v1/pvp/matches/{match_id}/actions",
            headers=actor_headers,
            json={
                "actionId": str(uuid.uuid4()),
                "expectedRevision": state["revision"],
                "type": action_type,
            },
        )
        assert response.status_code == 200
        state = response.json()["state"]

    assert state["status"] == "FINISHED"
    assert state["winnerPlayerId"] == attacker_id
    defeated_team = next(team for team in state["teams"] if team["playerId"] == defender_id)
    assert all(fighter["hp"] == 0 for fighter in defeated_team["fighters"])
    assert state["turnPlayerId"] is None
    assert client.get("/v1/pvp/profile", headers=attacker_headers).json()["wins"] == 1
    assert client.get("/v1/pvp/profile", headers=defender_headers).json()["losses"] == 1



def test_leaderboard_pagination_preserves_global_ranks_and_metadata(client):
    players = [account(client, f"rank_page_{index}") for index in range(3)]
    first = client.get("/v1/pvp/leaderboard?limit=2&offset=0")
    second = client.get("/v1/pvp/leaderboard?limit=2&offset=2")
    assert first.status_code == second.status_code == 200
    assert [entry["rank"] for entry in first.json()["entries"]] == [1, 2]
    assert [entry["rank"] for entry in second.json()["entries"]] == [3]
    assert first.json()["hasMore"] is True
    assert first.json()["nextOffset"] == 2
    assert second.json()["hasMore"] is False
    assert second.json()["nextOffset"] is None


def test_leaderboard_rejects_out_of_range_offset(client):
    response = client.get("/v1/pvp/leaderboard?offset=100001")
    assert response.status_code == 422


def test_pvp_history_filters_wins_and_losses_without_leaking_other_players(client):
    winner = account(client, "history_filter_winner")
    loser = account(client, "history_filter_loser")
    stranger = account(client, "history_filter_stranger")
    client.post("/v1/pvp/queue", headers=winner)
    match_id = client.post("/v1/pvp/queue", headers=loser).json()["matchId"]
    state = client.get(f"/v1/pvp/matches/{match_id}", headers=winner).json()
    active_id = state["turnPlayerId"]
    active_headers = winner if active_id == state["teams"][0]["playerId"] else loser
    surrender = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=active_headers,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert surrender.status_code == 200

    loser_headers = active_headers
    winner_headers = loser if active_headers is winner else winner
    winner_id = client.get("/v1/auth/me", headers=winner_headers).json()["playerId"]
    loser_id = client.get("/v1/auth/me", headers=loser_headers).json()["playerId"]
    winner_result = client.get("/v1/pvp/history?outcome=WIN", headers=winner_headers)
    loser_result = client.get("/v1/pvp/history?outcome=LOSS", headers=loser_headers)
    stranger_result = client.get("/v1/pvp/history", headers=stranger)
    assert winner_result.status_code == loser_result.status_code == 200
    assert winner_result.json()["matches"][0]["result"] == "WIN"
    assert loser_result.json()["matches"][0]["result"] == "LOSS"
    assert stranger_result.json()["matches"] == []
    assert winner_result.json()["outcome"] == "WIN"
    assert loser_result.json()["outcome"] == "LOSS"
    assert winner_id != loser_id


def test_pvp_history_rejects_unknown_outcome_filter(client):
    player = account(client, "history_invalid_filter")
    response = client.get("/v1/pvp/history?outcome=DRAW", headers=player)
    assert response.status_code == 422


def test_pvp_history_pagination_keeps_result_filter_and_next_offset(client):
    player = account(client, "history_paging_player")
    response = client.get("/v1/pvp/history?limit=1&offset=0&outcome=WIN", headers=player)
    assert response.status_code == 200
    assert response.json()["outcome"] == "WIN"
    assert response.json()["limit"] == 1
    assert response.json()["offset"] == 0
    assert response.json()["hasMore"] is False
    assert response.json()["nextOffset"] is None



def test_profile_rank_matches_global_leaderboard_order(client):
    first = account(client, "profile_rank_first")
    second = account(client, "profile_rank_second")
    first_id = client.get("/v1/auth/me", headers=first).json()["playerId"]
    second_id = client.get("/v1/auth/me", headers=second).json()["playerId"]
    with main.connect() as db:
        db.execute(
            "UPDATE player_mode_ratings SET rating=1500 WHERE player_id IN (?,?) AND mode='3v3'",
            (first_id, second_id),
        )
        db.execute("UPDATE players SET created_at=100 WHERE id=?", (first_id,))
        db.execute("UPDATE players SET created_at=200 WHERE id=?", (second_id,))
    first_profile = client.get("/v1/pvp/profile", headers=first).json()
    second_profile = client.get("/v1/pvp/profile", headers=second).json()
    leaderboard = client.get("/v1/pvp/leaderboard?limit=100").json()["entries"]
    first_entry = next(item for item in leaderboard if item["playerId"] == first_id)
    second_entry = next(item for item in leaderboard if item["playerId"] == second_id)
    assert first_profile["rank"] == first_entry["rank"]
    assert second_profile["rank"] == second_entry["rank"]
    assert first_profile["rank"] < second_profile["rank"]


def test_third_account_cannot_read_or_submit_actions_to_match(client):
    a = account(client, "match_private_a")
    b = account(client, "match_private_b")
    stranger = account(client, "match_private_stranger")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    assert client.get(f"/v1/pvp/matches/{match_id}", headers=stranger).status_code == 403
    response = client.post(
        f"/v1/pvp/matches/{match_id}/actions",
        headers=stranger,
        json={"actionId": str(uuid.uuid4()), "expectedRevision": 0, "type": "SURRENDER"},
    )
    assert response.status_code == 403



def test_queue_cancellation_is_authenticated_and_idempotent(client):
    player = account(client, "queue_cancel_player")
    assert client.delete("/v1/pvp/queue").status_code == 401
    joined = client.post("/v1/pvp/queue", headers=player)
    assert joined.status_code == 200
    cancelled = client.delete("/v1/pvp/queue", headers=player)
    assert cancelled.status_code == 204
    repeated = client.delete("/v1/pvp/queue", headers=player)
    assert repeated.status_code == 204
    status = client.get("/v1/pvp/queue/status", headers=player)
    assert status.status_code == 200
    assert status.json()["status"] == "CANCELLED"
    with main.connect() as db:
        remaining = db.execute(
            "SELECT COUNT(*) AS n FROM queue WHERE player_id=?",
            (client.get("/v1/auth/me", headers=player).json()["playerId"],),
        ).fetchone()["n"]
    assert remaining == 0


def test_cancelling_queue_does_not_cancel_an_already_matched_game(client):
    a = account(client, "queue_cancel_match_a")
    b = account(client, "queue_cancel_match_b")
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    assert client.delete("/v1/pvp/queue", headers=a).status_code == 204
    match = client.get(f"/v1/pvp/matches/{match_id}", headers=a)
    assert match.status_code == 200
    assert match.json()["status"] == "ACTIVE"



def test_team_cannot_change_while_queued_or_in_an_active_match(client):
    a = account(client, "team_lock_player_a")
    b = account(client, "team_lock_player_b")
    replacement = {"creatureIds": ["ash-kitten", "moon-raven", "umbra-wolf"]}
    client.post("/v1/pvp/queue", headers=a)
    queued_change = client.put("/v1/pvp/team", headers=a, json=replacement)
    assert queued_change.status_code == 409
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]
    active_change = client.put("/v1/pvp/team", headers=a, json=replacement)
    assert active_change.status_code == 409
    snapshot = client.get(f"/v1/pvp/matches/{match_id}", headers=a).json()
    player_id = client.get("/v1/auth/me", headers=a).json()["playerId"]
    own = next(team for team in snapshot["teams"] if team["playerId"] == player_id)
    assert [fighter["creatureId"] for fighter in own["fighters"]] == [
        "umbra-wolf", "moon-raven", "ash-kitten"
    ]



def test_abandoned_queue_ticket_expires_and_status_reports_cancelled(client, monkeypatch):
    player = account(client, "queue_expiry_player")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    queued = client.post("/v1/pvp/queue", headers=player)
    assert queued.status_code == 200
    clock[0] += main.QUEUE_TICKET_TTL_SECONDS + 1
    status = client.get("/v1/pvp/queue/status", headers=player)
    assert status.status_code == 200
    assert status.json()["status"] == "CANCELLED"
    with main.connect() as db:
        count = db.execute("SELECT COUNT(*) AS n FROM queue").fetchone()["n"]
    assert count == 0


def test_new_matchmaking_join_cleans_expired_opponent_tickets(client, monkeypatch):
    abandoned = account(client, "queue_expiry_old")
    newcomer = account(client, "queue_expiry_new")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    assert client.post("/v1/pvp/queue", headers=abandoned).json()["status"] == "QUEUED"
    clock[0] += main.QUEUE_TICKET_TTL_SECONDS + 1
    joined = client.post("/v1/pvp/queue", headers=newcomer)
    assert joined.status_code == 200
    assert joined.json()["status"] == "QUEUED"
    with main.connect() as db:
        queued_ids = [row["player_id"] for row in db.execute("SELECT player_id FROM queue")]
    assert queued_ids == [client.get("/v1/auth/me", headers=newcomer).json()["playerId"]]



def test_authenticated_team_read_returns_saved_team_and_unconfigured_state(client):
    assert client.get("/v1/pvp/team").status_code == 401
    response = client.post(
        "/v1/auth/register",
        json={"username": "team_read_empty", "password": "secure-pass-123"},
    )
    assert response.status_code == 201
    token = client.post(
        "/v1/auth/login",
        json={"username": "team_read_empty", "password": "secure-pass-123"},
    )
    headers = {"Authorization": "Bearer " + token.json()["accessToken"]}
    empty = client.get("/v1/pvp/team", headers=headers)
    assert empty.status_code == 200
    assert empty.json()["configured"] is False
    assert empty.json()["creatureIds"] == []
    configured = client.put(
        "/v1/pvp/team",
        headers=headers,
        json={"creatureIds": ["umbra-wolf", "moon-raven", "ash-kitten"]},
    )
    assert configured.status_code == 200
    saved = client.get("/v1/pvp/team", headers=headers)
    assert saved.status_code == 200
    assert saved.json()["configured"] is True
    assert saved.json()["creatureIds"] == ["umbra-wolf", "moon-raven", "ash-kitten"]



def test_store_catalog_keeps_card_payments_disabled_and_prices_in_eur_cents(client):
    catalog = client.get("/v1/store/catalog")
    assert catalog.status_code == 200
    payload = catalog.json()
    assert payload["currency"] == "EUR"
    assert payload["paymentsEnabled"] is False
    assert payload["products"]
    assert all(
        isinstance(product["priceCents"], int)
        and product["priceCents"] > 0
        and product["currency"] == "EUR"
        and product["competitiveImpact"] == "none"
        for product in payload["products"]
    )
    assert client.post("/v1/store/checkout").status_code == 404


def test_login_is_rate_limited_after_five_failed_attempts_per_account_and_ip(client):
    created = client.post(
        "/v1/auth/register",
        json={"username": "login_limited", "password": "secure-pass-123"},
    )
    assert created.status_code == 201
    for _ in range(5):
        response = client.post(
            "/v1/auth/login",
            json={"username": "login_limited", "password": "wrong-pass-123"},
        )
        assert response.status_code == 401
    blocked = client.post(
        "/v1/auth/login",
        json={"username": "login_limited", "password": "secure-pass-123"},
    )
    assert blocked.status_code == 429
    assert int(blocked.headers["retry-after"]) > 0


def test_successful_login_clears_failed_attempt_counter(client):
    created = client.post(
        "/v1/auth/register",
        json={"username": "login_reset", "password": "secure-pass-123"},
    )
    assert created.status_code == 201
    failed = client.post(
        "/v1/auth/login",
        json={"username": "login_reset", "password": "wrong-pass-123"},
    )
    assert failed.status_code == 401
    success = client.post(
        "/v1/auth/login",
        json={"username": "login_reset", "password": "secure-pass-123"},
    )
    assert success.status_code == 200
    assert success.json()["accessToken"]

def test_database_parent_is_created_and_file_survives_reconnect(tmp_path, monkeypatch):
    database = tmp_path / "persistent" / "hecate-pet" / "pvp.sqlite3"
    monkeypatch.setattr(main, "DB_PATH", str(database))

    main.init_db()
    assert database.is_file()

    with main.connect() as db:
        db.execute(
            "INSERT INTO players (id, username, password_salt, password_hash, created_at) "
            "VALUES (?, ?, ?, ?, ?)",
            ("persistent-player", "persistent_user", b"salt", b"hash", int(main.time.time())),
        )

    # A fresh connection must see the same saved player, not a transient DB.
    with main.connect() as db:
        saved = db.execute(
            "SELECT username FROM players WHERE id=?",
            ("persistent-player",),
        ).fetchone()
    assert saved is not None
    assert saved["username"] == "persistent_user"

 
def test_registration_is_rate_limited_per_client_ip(client):
    responses = [
        client.post(
            "/v1/auth/register",
            json={"username": f"new_player_{index}", "password": "secure-pass-123"},
        )
        for index in range(6)
    ]
    assert [response.status_code for response in responses] == [201, 201, 201, 201, 201, 429]
    assert responses[-1].headers["retry-after"]

def test_mutual_reconnect_grace_expiry_settles_once_for_returned_player(client, monkeypatch):
    a = account(client, "mutual_expiry_a")
    b = account(client, "mutual_expiry_b")
    clock = [int(main.time.time())]
    monkeypatch.setattr(main.time, "time", lambda: clock[0])
    client.post("/v1/pvp/queue", headers=a)
    match_id = client.post("/v1/pvp/queue", headers=b).json()["matchId"]

    # Both disappear. A returns first, which grants B a full recovery window.
    clock[0] += main.DISCONNECT_GRACE_SECONDS + 30
    restored = client.post(f"/v1/pvp/matches/{match_id}/reconnect", headers=a)
    assert restored.status_code == 200
    assert restored.json()["status"] == "ACTIVE"
    assert client.get("/v1/pvp/profile", headers=a).json()["matchesPlayed"] == 0

    # A keeps sending heartbeats while B remains absent. Once B's renewed
    # grace period expires, A is still recent enough to claim the disconnect win.
    clock[0] += main.DISCONNECT_GRACE_SECONDS - 30
    keepalive = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=a)
    assert keepalive.status_code == 200
    assert keepalive.json()["status"] == "ACTIVE"
    clock[0] += 31
    settled = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=a)
    assert settled.status_code == 200
    assert settled.json()["status"] == "FINISHED"
    assert settled.json()["opponentDisconnected"] is True
    assert settled.json()["match"]["winnerPlayerId"] == client.get(
        "/v1/auth/me", headers=a
    ).json()["playerId"]

    # Further heartbeat requests cannot settle the same match twice.
    again = client.post(f"/v1/pvp/matches/{match_id}/heartbeat", headers=a)
    assert again.status_code == 200
    assert again.json()["status"] == "FINISHED"
    assert client.get("/v1/pvp/profile", headers=a).json()["matchesPlayed"] == 1
    assert client.get("/v1/pvp/profile", headers=b).json()["matchesPlayed"] == 1
    with main.connect() as db:
        count = db.execute(
            "SELECT COUNT(*) AS n FROM settlements WHERE match_id=?", (match_id,)
        ).fetchone()["n"]
    assert count == 1


def test_1v1_and_3v3_teams_are_saved_independently(client):
    headers = account(client, "mode_independent_team")
    solo = ["umbra-wolf"]
    trio = ["moon-raven", "ash-kitten", "frost-stag"]

    assert client.put(
        "/v1/pvp/team?mode=1v1", headers=headers,
        json={"creatureIds": solo},
    ).status_code == 200
    assert client.put(
        "/v1/pvp/team?mode=3v3", headers=headers,
        json={"creatureIds": trio},
    ).status_code == 200

    solo_saved = client.get("/v1/pvp/team?mode=1v1", headers=headers)
    trio_saved = client.get("/v1/pvp/team?mode=3v3", headers=headers)
    assert solo_saved.status_code == trio_saved.status_code == 200
    assert solo_saved.json()["creatureIds"] == solo
    assert trio_saved.json()["creatureIds"] == trio

