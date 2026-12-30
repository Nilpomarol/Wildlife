"""Freeze iNaturalist observer counts for regional encounter-rarity review."""

from __future__ import annotations

import csv
import hashlib
import io
import json
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from urllib.parse import urlencode

from .io import atomic_json
from .pipeline import CataloguePipeline, utc_now
from tools.content_refresh import atomic_write


OBSERVERS_API = "https://api.inaturalist.org/v1/observations/observers"
TIERS = ("common", "uncommon", "rare", "very_rare", "unknown")
MINIMUM_OBSERVERS = 10


def observer_total(response: dict) -> dict:
    count = response.get("total_results")
    if type(count) is not int or count < 0:
        raise ValueError("iNaturalist did not return a valid observer count")
    return {"total_results": count}


def count_observers(pipeline: CataloguePipeline, place_ids: str, taxon_ids: str) -> int:
    # The taxon filter includes descendants. Asking for one result gives us the
    # aggregate total without collecting any observer identities.
    query = urlencode({
        "place_id": place_ids, "taxon_id": taxon_ids, "verifiable": "true",
        "captive": "false", "term_id_or_unknown": 22, "without_term_value_id": "25,26", "per_page": 1,
    })
    key = hashlib.sha256(query.encode()).hexdigest()[:20]
    return pipeline.client.json("inaturalist-rarity-observers", key, f"{OBSERVERS_API}?{query}", observer_total)[
        "total_results"
    ]


def observer_limits(regional_observers: int) -> tuple[int, int, int]:
    # Scale the agreed Mediterranean thresholds by the size of the regional observer pool.
    return tuple(
        max(MINIMUM_OBSERVERS + 1, (regional_observers * threshold + 58_916) // 117_833)
        for threshold in (1500, 500, 150)
    )


def suggested_tier(observers: int, limits: tuple[int, int, int]) -> str:
    if observers < MINIMUM_OBSERVERS:
        return "unknown"
    for limit, tier in zip(limits, TIERS):
        if observers >= limit:
            return tier
    return "very_rare"


def collect(pipeline: CataloguePipeline, region: str) -> dict:
    places = pipeline.read("catalogues/candidate_sources.yaml")["regions"][region]["places"]
    place_ids = ",".join(str(item["id"]) for item in places)
    catalogue = pipeline.read(f"catalogues/regions/{region}/catalogue.yaml")
    taxon_ids = {row["taxon_id"] for row in catalogue["taxa"]}
    aliases = pipeline.read("app/src/main/assets/catalogues/inaturalist-ids.json")["renamed_taxa"]
    retired = {row["previous_taxon_id"] for row in pipeline.read("catalogues/taxon_changes.yaml")["changes"]}
    query_ids = {taxon_id: {taxon_id} for taxon_id in taxon_ids}
    for alias, guide_id in aliases.items():
        if guide_id in query_ids and int(alias) not in retired:
            query_ids[guide_id].add(int(alias))
    regional_observers = count_observers(pipeline, place_ids, "1")
    if not regional_observers:
        raise ValueError(f"No regional observers were returned for {region}")
    limits = observer_limits(regional_observers)
    print(f"{region}: {regional_observers:,} regional observers; thresholds {limits}", flush=True)

    def evidence(taxon_id: int) -> dict:
        queried = sorted(query_ids[taxon_id])
        count = count_observers(pipeline, place_ids, ",".join(map(str, queried)))
        return {
            "taxon_id": taxon_id, "queried_taxon_ids": queried,
            "observers": count, "suggested_rarity": suggested_tier(count, limits),
        }

    rows = []
    with ThreadPoolExecutor(max_workers=4) as executor:
        for row in executor.map(evidence, sorted(taxon_ids)):
            rows.append(row)
            if len(rows) % 50 == 0:
                print(f"Counted observers for {len(rows)} of {len(taxon_ids)} species", flush=True)
    return {
        "schema_version": 1, "region": region, "places": places,
        "retrieved_on": utc_now()[1], "regional_observers": regional_observers,
        "thresholds": dict(zip(TIERS[:3], limits)),
        "observations": rows,
    }


def write_review(pipeline: CataloguePipeline, region: str, evidence: dict) -> Path:
    catalogue = pipeline.read(f"catalogues/regions/{region}/catalogue.yaml")
    catalogue_rows = {row["taxon_id"]: row for row in catalogue["taxa"]}
    taxa = {row["taxon_id"]: row for row in pipeline.read("catalogues/taxa.yaml")["taxa"]}
    achievements = next(
        row for row in pipeline.read("catalogues/achievements.yaml")["achievements"] if row["region"] == region
    )
    standing = {taxon_id: name for name in ("essentials", "icons") for taxon_id in achievements[name]}
    limits = evidence["thresholds"].values()
    destination = pipeline.paths.review / f"{region}-rarity-review.csv"
    saved_decisions = {}
    if destination.exists():
        with destination.open(encoding="utf-8-sig", newline="") as previous:
            saved_decisions = {int(row["taxon_id"]): row for row in csv.DictReader(previous)}
    output = io.StringIO(newline="")
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow((
        "taxon_id", "name", "scientific_name", "observers", "current", "suggested",
        "review_reason", "approved", "decision_note",
    ))
    for row in evidence["observations"]:
        taxon_id = row["taxon_id"]
        if taxon_id not in catalogue_rows:
            continue
        taxon = taxa[taxon_id]
        reasons = []
        if taxon_id in standing:
            reasons.append(standing[taxon_id])
        if any(abs(row["observers"] - limit) * 10 <= limit for limit in limits):
            reasons.append("near threshold")
        if row["observers"] < MINIMUM_OBSERVERS:
            reasons.append("insufficient evidence")
        reason = "; ".join(reasons)
        saved = saved_decisions.get(taxon_id, {})
        same_evidence = (
            saved.get("observers") == str(row["observers"])
            and saved.get("suggested") == row["suggested_rarity"]
            and saved.get("review_reason") == reason
        )
        writer.writerow((
            taxon_id, taxon.get("common_names", {}).get("en", ""), taxon["scientific_name"],
            row["observers"], catalogue_rows[taxon_id]["encounter_rarity"],
            row["suggested_rarity"], reason,
            saved.get("approved", "") if same_evidence else "",
            saved.get("decision_note", "") if same_evidence else "",
        ))
    atomic_write(destination, output.getvalue().encode("utf-8"))
    return destination


def apply_review(pipeline: CataloguePipeline, region: str, review: Path) -> int:
    source = f"catalogues/regions/{region}/catalogue.yaml"
    catalogue = pipeline.read(source)
    evidence_path = pipeline.paths.review / f"{region}-rarity-evidence.json"
    evidence = json.loads(evidence_path.read_text(encoding="utf-8"))
    if evidence["region"] != region:
        raise ValueError(f"{evidence_path} is not evidence for {region}")
    frozen = {row["taxon_id"]: row for row in evidence["observations"]}
    with review.open(encoding="utf-8-sig", newline="") as input_file:
        rows = list(csv.DictReader(input_file))
    decisions = {int(row["taxon_id"]): row for row in rows}
    if len(decisions) != len(rows) or decisions.keys() != {row["taxon_id"] for row in catalogue["taxa"]}:
        raise ValueError("The review must list exactly the current catalogue species, each once")
    updated = 0
    for entry in catalogue["taxa"]:
        taxon_id = entry["taxon_id"]
        row, observed = decisions[taxon_id], frozen[taxon_id]
        approved = row["approved"].strip()
        if int(row["observers"]) != observed["observers"] or row["suggested"] != observed["suggested_rarity"]:
            raise ValueError(f"Taxon {taxon_id} has stale rarity evidence")
        if not approved:
            continue
        if approved not in TIERS or (approved != "unknown" and observed["observers"] < MINIMUM_OBSERVERS):
            raise ValueError(f"Taxon {taxon_id} has an invalid approved tier")
        if (row["review_reason"] or approved != row["suggested"]) and not row["decision_note"].strip():
            raise ValueError(f"Taxon {taxon_id} needs a written rarity decision")
        current = entry["encounter_rarity"]
        if current not in {row["current"], approved}:
            raise ValueError(f"Taxon {taxon_id} rarity changed since this review")
        if current != approved:
            entry["encounter_rarity"] = approved
            updated += 1
    if updated:
        catalogue["rarity_model_version"] = f"observer-counts-reviewed-{evidence['retrieved_on']}"
        atomic_json(pipeline.paths.root / source, catalogue)
    return updated


def generate_review(pipeline: CataloguePipeline, region: str) -> dict:
    evidence = collect(pipeline, region)
    path = pipeline.paths.review / f"{region}-rarity-evidence.json"
    atomic_json(path, evidence)
    review = write_review(pipeline, region, evidence)
    return {"evidence": str(path), "review": str(review)}
