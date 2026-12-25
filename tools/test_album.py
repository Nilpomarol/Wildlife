from __future__ import annotations

import json
import sqlite3
import unittest
from pathlib import Path

from tools.album import assign_numbers, check_numbers, series_of, validate_series


ROOT = Path(__file__).resolve().parents[1]
SERIES = [
    {"key": "raptors", "group": "birds", "names": {"ca": "A", "en": "A"}, "orders": ["Accipitriformes"]},
    {"key": "gulls", "group": "birds", "names": {"ca": "B", "en": "B"}, "families": ["Laridae"]},
    {"key": "waders", "group": "birds", "names": {"ca": "C", "en": "C"}, "orders": ["Charadriiformes"]},
    {"key": "other", "group": "birds", "names": {"ca": "D", "en": "D"}, "classes": ["Aves"]},
]


def taxon(name: str, order: str, family: str = "") -> dict:
    return {"scientific_name": name, "taxonomy": {"class": "Aves", "order": order, "family": family}}


TAXA = {
    1: taxon("Vanellus vanellus", "Charadriiformes", "Charadriidae"),
    2: taxon("Larus fuscus", "Charadriiformes", "Laridae"),
    3: taxon("Larus audouinii", "Charadriiformes", "Laridae"),
    4: taxon("Milvus milvus", "Accipitriformes", "Accipitridae"),
    5: taxon("Aquila adalberti", "Accipitriformes", "Accipitridae"),
}


class SeriesTest(unittest.TestCase):
    def test_family_goes_before_order_and_order_before_class(self):
        found = [series_of(TAXA[key]["taxonomy"], SERIES) for key in (2, 1, 4)]
        self.assertEqual(["gulls", "waders", "raptors"], found)
        self.assertEqual("other", series_of({"class": "Aves", "order": "Unknown"}, SERIES))
        with self.assertRaisesRegex(ValueError, "no series"):
            series_of({"class": "Insecta"}, SERIES)

    def test_an_order_cannot_belong_to_two_series(self):
        repeated = [*SERIES, {**SERIES[0], "key": "again"}]
        with self.assertRaisesRegex(ValueError, "more than one series"):
            validate_series({"schema_version": 1, "series": repeated})


class AlbumNumberTest(unittest.TestCase):
    def test_first_numbers_follow_series_and_later_species_go_last(self):
        first = assign_numbers({}, [1, 2, 3, 4], TAXA, SERIES, {})
        self.assertEqual({4: 1, 3: 2, 2: 3, 1: 4}, first)
        self.assertEqual({**first, 5: 5}, assign_numbers(first, [1, 2, 3, 4, 5], TAXA, SERIES, {}))

    def test_the_number_of_a_species_that_left_is_not_given_again(self):
        self.assertEqual({4: 1, 1: 2, 5: 3}, assign_numbers({4: 1, 1: 2}, [4, 5], TAXA, SERIES, {}))

    def test_a_renamed_species_keeps_its_number(self):
        self.assertEqual({5: 1, 1: 2}, assign_numbers({4: 1, 1: 2}, [5, 1], TAXA, SERIES, {4: 5}))
        self.check({5: 1, 1: 2}, {5, 1}, published={4: 1, 1: 2}, changes={4: 5})

    def check(self, numbers, catalogue, excluded=(), published=None, changes=None):
        check_numbers("region", numbers, set(catalogue), set(excluded), published or {}, changes or {})

    def test_wrong_numbers_stop_the_build(self):
        self.check({1: 1, 2: 2}, {1}, excluded={2}, published={1: 1, 2: 2})
        cases = {
            "repeated": dict(numbers={1: 1, 2: 1}, catalogue={1, 2}),
            "gap": dict(numbers={1: 1, 2: 3}, catalogue={1, 2}),
            "without an album number": dict(numbers={1: 1}, catalogue={1, 2}),
            "still contains": dict(numbers={1: 1}, catalogue={1}, excluded={1}),
            "left without": dict(numbers={1: 1, 2: 2}, catalogue={1}),
            "changed or were lost": dict(numbers={1: 2, 2: 1}, catalogue={1, 2}, published={1: 1, 2: 2}),
        }
        for message, case in cases.items():
            with self.subTest(message), self.assertRaisesRegex(ValueError, message):
                self.check(**case)
        with self.assertRaisesRegex(ValueError, "changed or were lost"):  # 3 took the number of 2.
            self.check({1: 1, 3: 2}, {1, 3}, excluded={2}, published={1: 1, 2: 2})

    def test_the_app_database_has_the_stored_numbers_and_series(self):
        path = ROOT / "app/src/main/assets/catalogues/catalogue.sqlite"
        with sqlite3.connect(f"{path.as_uri()}?mode=ro&immutable=1", uri=True) as database:
            self.assertEqual(36, database.execute("SELECT COUNT(*) FROM series").fetchone()[0])
            for source in (ROOT / "catalogues/regions").glob("*/album_numbers.yaml"):
                stored = json.loads(source.read_text(encoding="utf-8"))
                published = database.execute(
                    "SELECT taxon_id, album_number FROM regional_taxon WHERE region_key = ?",
                    (stored["region"],),
                ).fetchall()
                self.assertGreater(len(published), 0)
                for taxon_id, number in published:
                    self.assertEqual(stored["numbers"][str(taxon_id)], number)


if __name__ == "__main__":
    unittest.main()
