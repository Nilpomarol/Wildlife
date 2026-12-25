# Catalogue authoring workflow

This directory is the reviewable source of regional content. `.yaml` files that feed the
current generator use JSON syntax, which is valid YAML and intentionally keeps the initial
toolchain dependency-free.

## Source order

1. `country_territory_assignments.yaml` records the owner-approved v1 territory index and every
   Natural Earth source map unit. It is complete as an authoring decision, but point assignment
   still requires the corresponding local, versioned boundary geometry. ISO entries are an index
   for review; map-unit entries preserve islands, dependencies and boundary pieces that lack an
   ISO code.
2. Add globally deduplicated taxon identity to `taxa.yaml`.
3. Add a taxon to a pilot's `regions/<key>/catalogue.yaml`, with encounter rarity and
   inclusion provenance. The levels are agreed by people (`docs/ui_architecture.md`, section 6.7)
   and are never conservation status. No tool calculates them: a new species stays `unknown`, with
   no bonus, until someone reviews it.
4. Curate 10 Essentials and 5 Icons in `achievements.yaml`. Icon membership is the whole of a
   species' standing; there is no separate prestige field to keep in step with it.
5. To take a species out, delete it from its `catalogue.yaml` and list it with a reason in
   `candidate_exclusions.yaml`. The build fails if only one of the two is done.
6. Never edit `regions/<key>/album_numbers.yaml` by hand. The build gives the next free number to a
   new species and keeps the numbers of those that left. `series.yaml` decides the series.
7. Add only licence-verified reusable media to `media_manifest.yaml` with source URL, creator,
   licence code and taxon ID.

> **Alpha transition — 24 August 2026:** content schema v4, the authoring refresh and its release
> validators are in place. All 2,405 taxa carry complete class/order/family/genus ancestry;
> 2,193 have sourced English summaries, 355 have sourced conservation records and 381 have
> byte-validated direct thumbnail/detail photo variants. Every taxon has the compact bundled group
> silhouette fallback; specific and family silhouette roles remain incremental curation. Missing coverage renders as
> unavailable and is not a release blocker. Pilot snapshots must still be frozen before promotion.

## Supported unattended pipeline

The supported catalogue workflow is one command from the repository root:

```powershell
.\catalogue.ps1
```

On macOS/Linux use `sh ./catalogue run`. The launcher uses installed Python when available and falls
back to `uv`, including the pinned authoring dependency. A run is resumable and performs the whole
chain without prompts:

1. fetch and freeze read-only regional iNaturalist species-count evidence;
2. keep the species of every existing catalogue, and select the configured mammal, bird, reptile,
   fish and amphibian targets only for a region that has none;
3. resolve accepted species identity, common name and class/order/family/genus ancestry;
4. keep the agreed encounter rarity of every species, leaving new ones `unknown`;
5. promote sourced Wikipedia summaries and iNaturalist/IUCN conservation fields;
6. search Commons for exact-species landscape photos, rejecting indirect evidence, dead animals
   and specimen terms, then use compatible licensed iNaturalist landscape photos as fallback;
7. independently resolve one species→genus assignment and one family→order assignment for every
   published taxon, retaining both frozen roles when available and the five bundled group
   silhouettes as the guaranteed offline fallback;
8. validate, revise, build and atomically publish SQLite, report and Android assets; and
9. verify that every published byte matches its authored source manifest.

To add a Catalan name, write it in `common_names.ca` of its species in `taxa.yaml` and the page it
comes from in `common_name_sources.ca`; the build fails without the source. A refresh keeps both.
Each build lists the published species that have none in `generated/missing-catalan-names.csv`.

When iNaturalist has no preferred common name, the source deliberately stores none. Runtime queries
fall back to the scientific name; the pipeline never fabricates a vernacular name to satisfy a
schema requirement.

Provider responses, validated image metadata and failures are retained under
`review/catalogue_pipeline`, so an interrupted run continues from its frozen cache. A missing
optional description, image or silhouette becomes an explicit unavailable/fallback result; it
does not invent content. Essential taxonomy or an invalid source still fails loudly. Use
`.\catalogue.ps1 -Refresh` for a deliberate fresh provider snapshot, `-Offline` to reproduce from
frozen evidence, and `-Release` only after the selected regional catalogues have been frozen.

The launcher prints live stage progress, processed/total counters, provider cache/network counts,
elapsed-time heartbeats and a compact completion or safe-interruption message. Detailed failures
remain in `catalogues/review/catalogue_pipeline/last-run.json` instead of flooding the terminal.
Add `--json` when invoking the Python module directly if a machine-readable full result is needed.

Audit silhouette coverage at any time without changing a running pipeline or contacting a provider:

```powershell
.\audit-silhouettes.ps1
```

The audit distinguishes published assignments, complete cached provider no-matches, rejected cached
assets, request failures, resolvable-but-unpublished assets and incomplete/not-yet-attempted cache
evidence. Results are explicitly provisional until the `photos-silhouettes` stage completes.

Generate the local visual catalogue review with:

```powershell
.\catalogue-review.ps1
```

Open `review/catalogue-media-review.html` to filter all published taxa by region, group, photo and
silhouette coverage, inspect media provenance and queue bad reference photos. The page stores queued
decisions only in that browser and downloads an import-compatible JSON file; apply it deliberately
with `catalogue.ps1 import-rejections -InputFile ...`. Regenerate the page after a pipeline refresh
to review the new snapshot.

The import is idempotent and provenance-preserving. The next pipeline run removes any matching
Commons or iNaturalist photo assignment, excludes it from every replacement search for that taxon,
and refuses to publish while a rejected assignment remains.

For a source-only change, `.\catalogue.ps1 build` validates and republishes without network access.
`.\catalogue.ps1 verify` is read-only. Android `preBuild` runs the same freshness gate and refuses
to package stale catalogue assets. Publication identity is incremented automatically only when an
authored input or pipeline policy changes.

To refresh one configured region while still validating and publishing the complete bundled pack,
use its canonical key, for example:

```powershell
.\catalogue.ps1 run -Region mediterranean_europe
```

The check compares contents, not line endings, so it gives the same answer on Windows, macOS and
Linux.

## Owner-managed content workbook

Use `review/wildlife-content-manager.xlsx` as the single editing surface for all three pilot
catalogues, their 10 Essentials and 5 Icons, XP awards and level thresholds. The reference name
columns are deliberately not imported: the taxon ID is the stable identity.

For the everyday steps, see [`CONTENT_MANAGER_GUIDE.md`](CONTENT_MANAGER_GUIDE.md).

You may add, remove or reorder a regional catalogue row, provided its taxon ID already exists in
`taxa.yaml`. List a removed species in `candidate_exclusions.yaml` too, or the build fails. Every pilot always requires exactly 10 Essentials and 5 Icons.

First validate the workbook without changing sources (needs `python -m pip install openpyxl` once):

```powershell
python tools/import_content_workbook.py
```

When validation is clean, apply the change. The importer writes the three regional catalogues,
the achievements source, the versioned `progression.yaml`, and the generated Kotlin progression
configuration as one reviewed change.

```powershell
python tools/import_content_workbook.py --apply
```

Then publish it. The version number increases by itself:

```powershell
.\catalogue.ps1 build
```

The importer never changes global taxon identity or media provenance. Add those separately and
keep the workbook in git with the generated source changes so every content/balance decision is
reviewable.
