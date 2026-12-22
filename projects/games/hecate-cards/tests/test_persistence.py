import unittest

from sqlalchemy import select
from sqlalchemy.ext.asyncio import async_sessionmaker, create_async_engine

from engine.rules_engine import Player, new_match
from server.persistence import (
    Base, MatchRecord, PlayerRecord, SqlAlchemyMatchRepository,
    match_from_document, match_to_document,
)


class PersistenceTests(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.engine = create_async_engine("sqlite+aiosqlite:///:memory:")
        async with self.engine.begin() as connection:
            await connection.run_sync(Base.metadata.create_all)
        self.sessions = async_sessionmaker(self.engine, expire_on_commit=False)
        async with self.sessions() as session:
            async with session.begin():
                session.add_all([
                    PlayerRecord(
                        id="00000000-0000-4000-8000-000000000001",
                        username="player_one",
                    ),
                    PlayerRecord(
                        id="00000000-0000-4000-8000-000000000002",
                        username="player_two",
                    ),
                ])
        self.repository = SqlAlchemyMatchRepository(self.sessions)
        self.match = new_match(
            Player("00000000-0000-4000-8000-000000000001"),
            Player("00000000-0000-4000-8000-000000000002"),
        )
        self.match_id = "00000000-0000-4000-8000-000000000010"
        await self.repository.create_match(self.match_id, self.match)

    async def asyncTearDown(self):
        await self.engine.dispose()

    async def test_match_state_round_trips_through_document(self):
        document = match_to_document(self.match)
        restored = match_from_document(document)
        self.assertEqual(restored.active_player_id, self.match.active_player_id)
        self.assertEqual(restored.players["00000000-0000-4000-8000-000000000001"].energy, 1)

    async def test_action_is_persisted_with_version_increment(self):
        player_id = "00000000-0000-4000-8000-000000000001"
        updated, events = await self.repository.apply_action_atomic(
            self.match_id,
            {"action_id": "end-1", "actor_id": player_id, "type": "end_turn"},
        )
        self.assertEqual(updated.active_player_id,
                         "00000000-0000-4000-8000-000000000002")
        async with self.sessions() as session:
            record = (await session.execute(
                select(MatchRecord).where(MatchRecord.id == self.match_id)
            )).scalar_one()
            self.assertEqual(record.version, 1)
            self.assertIn("end-1", record.state["processed_action_ids"])

    async def test_duplicate_action_does_not_increment_version(self):
        player_id = "00000000-0000-4000-8000-000000000001"
        action = {"action_id": "same-1", "actor_id": player_id, "type": "end_turn"}
        await self.repository.apply_action_atomic(self.match_id, action)
        _, events = await self.repository.apply_action_atomic(self.match_id, action)
        self.assertEqual(events[0]["type"], "duplicate_action_ignored")
        async with self.sessions() as session:
            record = (await session.execute(
                select(MatchRecord).where(MatchRecord.id == self.match_id)
            )).scalar_one()
            self.assertEqual(record.version, 1)


if __name__ == "__main__":
    unittest.main()
