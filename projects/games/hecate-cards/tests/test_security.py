import unittest

from server.security import SecurityService


class SecurityServiceTests(unittest.TestCase):
    def setUp(self):
        self.security = SecurityService(
            "test-signing-secret-that-is-long-enough-123456",
            access_ttl_seconds=900,
        )

    def test_password_hash_verifies_without_storing_plaintext(self):
        password = "Luna-Obsidiana-2026!"
        digest = self.security.hash_password(password)
        self.assertNotEqual(digest, password)
        self.assertTrue(self.security.verify_password(password, digest))
        self.assertFalse(self.security.verify_password("wrong-password", digest))

    def test_password_policy_rejects_short_values(self):
        with self.assertRaises(ValueError):
            self.security.hash_password("short")

    def test_access_token_round_trip(self):
        token = self.security.issue_access_token("player-123")
        self.assertEqual(self.security.verify_access_token(token), "player-123")

    def test_invalid_access_token_is_rejected(self):
        self.assertIsNone(self.security.verify_access_token("not-a-token"))

    def test_refresh_token_is_hashed_and_verified(self):
        refresh = self.security.issue_refresh_token()
        self.assertNotEqual(refresh.raw_token, refresh.token_hash)
        self.assertTrue(self.security.verify_refresh_token(
            refresh.raw_token, refresh.token_hash
        ))
        self.assertFalse(self.security.verify_refresh_token(
            "different-token", refresh.token_hash
        ))

    def test_signing_secret_must_be_long_enough(self):
        with self.assertRaises(ValueError):
            SecurityService("too-short")


if __name__ == "__main__":
    unittest.main()
