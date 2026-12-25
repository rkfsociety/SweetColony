import unittest
from release_version import next_version

class VersionTests(unittest.TestCase):
    def test_first_and_next(self):
        self.assertEqual(next_version("0.1.0", 1), ("0.1.1", 2))
        self.assertEqual(next_version("0.1.0", 1, {"version": "0.1.1", "version_code": 2}), ("0.1.2", 3))

    def test_source_and_manual_version(self):
        self.assertEqual(next_version("0.2.0", 1, {"version": "0.1.9", "version_code": 10}), ("0.2.1", 11))
        self.assertEqual(next_version("0.1.0", 1, {"version": "0.1.9", "version_code": 10}, "0.2.0"), ("0.2.0", 11))
        with self.assertRaises(ValueError):
            next_version("0.1.0", 1, {"version": "0.1.9", "version_code": 10}, "0.1.8")

    def test_malformed_and_rollback(self):
        for version in ("v0.1.1", "01.2.3", "0.1.1\n", "0.1.0"):
            with self.assertRaises(ValueError):
                next_version("0.1.0", 1, requested=version)
        with self.assertRaises(ValueError):
            next_version("0.1.0", 1, {"version": "0.1.1", "version_code": True})

if __name__ == "__main__":
    unittest.main()
