import asyncio
import unittest

from server.app_factory import build_app


class AppFactoryTests(unittest.TestCase):
    def test_requires_postgresql_database_url(self):
        with self.assertRaises(RuntimeError):
            build_app({
                "DATABASE_URL": "sqlite:///not-for-production.db",
                "HECATE_JWT_SECRET": "x" * 40,
            })

    def test_requires_long_signing_secret(self):
        with self.assertRaises(RuntimeError):
            build_app({
                "DATABASE_URL": "postgresql+asyncpg://user:pass@localhost/db",
                "HECATE_JWT_SECRET": "short",
            })

    def test_builds_api_with_valid_configuration(self):
        app = build_app({
            "DATABASE_URL": "postgresql+asyncpg://user:pass@localhost/db",
            "HECATE_JWT_SECRET": "test-secret-value-longer-than-thirty-two-bytes",
        })
        self.assertEqual(app.title, "HÉCATE CARDS API")
        asyncio.run(app.state.db_engine.dispose())


if __name__ == "__main__":
    unittest.main()
