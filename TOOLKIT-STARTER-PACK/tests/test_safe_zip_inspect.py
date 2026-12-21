import os
import tempfile
import unittest
import zipfile
from pathlib import Path
from scripts.safe_zip_inspect import inspect_zip, UnsafeArchive

class SafeZipTests(unittest.TestCase):
    def make_zip(self, entries):
        handle, path = tempfile.mkstemp(suffix=".zip")
        os.close(handle)
        with zipfile.ZipFile(path, "w") as z:
            for name, data in entries:
                z.writestr(name, data)
        self.addCleanup(lambda: Path(path).unlink(missing_ok=True))
        return path

    def test_accepts_normal_archive(self):
        result = inspect_zip(self.make_zip([("assets/card.png", b"image"), ("readme.txt", b"ok")]))
        self.assertTrue(result["safe"])
        self.assertEqual(result["files"], 2)

    def test_rejects_parent_traversal(self):
        with self.assertRaises(UnsafeArchive):
            inspect_zip(self.make_zip([("../outside.txt", b"bad")]))

    def test_rejects_absolute_path(self):
        with self.assertRaises(UnsafeArchive):
            inspect_zip(self.make_zip([("/etc/passwd", b"bad")]))

    def test_rejects_duplicate_casefolded_names(self):
        with self.assertRaises(UnsafeArchive):
            inspect_zip(self.make_zip([("A.txt", b"1"), ("a.TXT", b"2")]))

if __name__ == "__main__":
    unittest.main()
