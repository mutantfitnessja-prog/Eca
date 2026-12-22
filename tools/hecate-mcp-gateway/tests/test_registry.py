import json
import pathlib
import unittest

from policy import public_project, safe_project_key

ROOT = pathlib.Path(__file__).resolve().parents[1]


class RegistryTests(unittest.TestCase):
    def test_registry_is_valid_json(self):
        registry = json.loads((ROOT / "project_registry.json").read_text(encoding="utf-8"))
        self.assertIsInstance(registry, dict)
        self.assertGreaterEqual(len(registry), 1)

    def test_every_registry_entry_is_safe_and_allowlisted(self):
        registry = json.loads((ROOT / "project_registry.json").read_text(encoding="utf-8"))
        for key, record in registry.items():
            with self.subTest(project=key):
                self.assertTrue(safe_project_key(key))
                output = public_project(key, record)
                self.assertLessEqual(set(output), {"key", "name", "category", "public_url", "status_label"})
                self.assertNotIn("wallet", json.dumps(output).lower())
                self.assertNotIn("secret", json.dumps(output).lower())

    def test_no_project_record_contains_credentials_or_financial_fields(self):
        registry = json.loads((ROOT / "project_registry.json").read_text(encoding="utf-8"))
        forbidden = {"password", "token", "secret", "api_key", "wallet_balance", "ledger", "stripe"}
        for key, record in registry.items():
            with self.subTest(project=key):
                self.assertTrue(forbidden.isdisjoint({str(k).lower() for k in record}))


if __name__ == "__main__":
    unittest.main()
