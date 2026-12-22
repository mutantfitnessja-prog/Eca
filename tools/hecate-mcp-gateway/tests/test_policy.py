import unittest
from policy import public_project, safe_project_key


class PolicyTests(unittest.TestCase):
    def test_valid_project_key(self):
        self.assertTrue(safe_project_key("hecate-cards"))

    def test_rejects_unknown_key_shapes(self):
        for value in ("../secrets", "HÉCATE", "", "a" * 100, None):
            self.assertFalse(safe_project_key(value))

    def test_allowlists_only_public_fields(self):
        record = {
            "name": "HÉCATE CARDS",
            "category": "game",
            "public_url": "https://example.invalid",
            "status_label": "separate",
            "database_password": "must-not-leak",
            "wallet_balance": "999999",
        }
        result = public_project("cards", record)
        self.assertEqual(set(result), {"key", "name", "category", "public_url", "status_label"})
        self.assertNotIn("database_password", result)
        self.assertNotIn("wallet_balance", result)

    def test_rejects_invalid_record(self):
        with self.assertRaises(ValueError):
            public_project("../bad", {})


if __name__ == "__main__":
    unittest.main()
