from __future__ import annotations

import tempfile
import unittest
from pathlib import Path
from unittest.mock import Mock
from urllib.parse import parse_qs, urlsplit

from tools.catalogue.io import atomic_json
from tools.catalogue.pipeline import CataloguePipeline
from tools.catalogue.rarity import apply_review, count_observers, observer_limits, suggested_tier


class CatalogueRarityTest(unittest.TestCase):
    def test_counts_people_without_excluding_unannotated_records(self):
        pipeline = Mock()
        pipeline.client.json.return_value = {"total_results": 120}
        self.assertEqual(120, count_observers(pipeline, "6753,7207", "42048"))
        url = pipeline.client.json.call_args.args[2]
        self.assertEqual("/v1/observations/observers", urlsplit(url).path)
        params = parse_qs(urlsplit(url).query)
        self.assertEqual(["22"], params["term_id_or_unknown"])
        self.assertEqual(["25,26"], params["without_term_value_id"])
        self.assertEqual(["false"], params["captive"])
        self.assertNotIn("rank", params)

    def test_scales_the_thresholds_and_keeps_sparse_counts_unknown(self):
        limits = observer_limits(117_833)
        self.assertEqual((1500, 500, 150), limits)
        self.assertEqual(
            ["common", "uncommon", "rare", "very_rare", "unknown"],
            [suggested_tier(count, limits) for count in (1500, 500, 150, 10, 9)],
        )

    def test_only_applies_approved_tiers_and_requires_flagged_decisions(self):
        region = "example"
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            catalogue = root / "catalogues/regions/example/catalogue.yaml"
            atomic_json(catalogue, {"taxa": [
                {"taxon_id": 1, "encounter_rarity": "unknown"},
                {"taxon_id": 2, "encounter_rarity": "common"},
            ]})
            atomic_json(root / "catalogues/review/catalogue_pipeline/example-rarity-evidence.json", {
                "region": region, "retrieved_on": "2026-12-29", "observations": [
                    {"taxon_id": 1, "observers": 50, "suggested_rarity": "rare"},
                    {"taxon_id": 2, "observers": 30, "suggested_rarity": "very_rare"},
                ],
            })
            review = root / "review.csv"
            header = "taxon_id,observers,current,suggested,review_reason,approved,decision_note\n"
            unchanged = "2,30,common,very_rare,,,\n"
            pipeline = Mock()
            pipeline.paths.root = root
            pipeline.paths.review = root / "catalogues/review/catalogue_pipeline"
            pipeline.read = lambda path: CataloguePipeline.read(pipeline, path)
            review.write_text(header + "1,50,unknown,rare,icons,rare,\n" + unchanged, encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "written rarity decision"):
                apply_review(pipeline, region, review)
            review.write_text(
                header + "1,50,unknown,rare,icons,rare,Reviewed checklist evidence\n" + unchanged,
                encoding="utf-8",
            )
            self.assertEqual(1, apply_review(pipeline, region, review))
            self.assertEqual(0, apply_review(pipeline, region, review))
            rows = pipeline.read("catalogues/regions/example/catalogue.yaml")["taxa"]
            self.assertEqual(["rare", "common"], [row["encounter_rarity"] for row in rows])
