import unittest
from release_version import release_version

class VersionTests(unittest.TestCase):
    def test_first_and_next(self):
        self.assertEqual(release_version("0.1.1", 2), ("0.1.1", 2, True))
        self.assertEqual(release_version("0.1.2", 3, {"version": "0.1.1", "version_code": 2}), ("0.1.2", 3, True))

    def test_equal_version_skips_publication(self):
        self.assertEqual(release_version("0.1.1", 2, {"version": "0.1.1", "version_code": 2}), ("0.1.1", 2, False))

    def test_both_parts_must_rise(self):
        previous = {"version": "0.1.9", "version_code": 10}
        for name, code in (("0.1.9", 11), ("0.2.0", 10), ("0.1.8", 11), ("0.2.0", 9)):
            with self.assertRaises(ValueError):
                release_version(name, code, previous)

    def test_malformed(self):
        for version in ("v0.1.1", "01.2.3", "0.1.1\n"):
            with self.assertRaises(ValueError):
                release_version(version, 1)
        with self.assertRaises(ValueError):
            release_version("0.1.1", True)

if __name__ == "__main__":
    unittest.main()
