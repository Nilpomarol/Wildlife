# Content manager quick guide

Use [`review/wildlife-content-manager.xlsx`](review/wildlife-content-manager.xlsx) to make the
final editorial decisions for the three pilot regions: their catalogues, encounter rarity, 10
Essentials, 5 Icons, XP values and level thresholds.

## Everyday catalogue or XP change

1. Open the workbook and read **Start here**.
2. Edit the green-input sheets:
   - **Catalogue** — add, remove or reorder a regional species; edit encounter rarity,
     seasonality and inclusion provenance. A taxon ID must already exist in `taxa.yaml`.
     The sheet's **Prestige** column is no longer read: the Legendary tier it fed always
     named exactly the region's Icons, so Icon membership now carries that meaning alone.
     A removed species must also be listed in `candidate_exclusions.yaml`.
   - **Checklists** — set exactly 10 `essential` and 5 `icon` rows per region.
   - **XP and levels** — change rewards, enabled events, repeat-observation rewards or level
     thresholds. The pacing rows update as you change values.
3. Save the workbook.
4. Validate it before changing source files (needs `python -m pip install openpyxl` once):

```powershell
python tools/import_content_workbook.py
```

5. If validation is clean, apply it:

```powershell
python tools/import_content_workbook.py --apply
```

Then rebuild. The version number increases by itself:

```powershell
.\catalogue.ps1 build
```

The importer updates the regional catalogue sources, achievements, `progression.yaml` and the
generated Android progression configuration. Review all resulting changes together before
committing.

## Importing rejected reference images

Queue bad photos on the page made by `.\catalogue-review.ps1`, download its file and import it with:

```powershell
.\catalogue.ps1 import-rejections -InputFile "C:\path\to\wildlife-local-data.json"
```

This merges new decisions into `media_rejections.yaml` without duplicating earlier imports. Review
the taxon IDs and source pages, then run the normal catalogue pipeline. Rejected Commons and
iNaturalist sources are removed from existing assignments, excluded from replacement searches and
blocked by publication validation.

## Refreshing species, texts and photos

`.\catalogue.ps1` does it all in one run: candidates and rarity evidence from iNaturalist,
taxonomy, descriptions, conservation status, photos and silhouettes. It is read-only towards
iNaturalist. Details are in [`README.md`](README.md).

## Guardrails

- iNaturalist is the biological source of truth; the workbook controls Wildlife’s collection and
  game projection only.
- The importer refuses unknown taxon IDs, duplicate entries, invalid rarity, incomplete
  checklists and non-increasing level thresholds.
- Add media provenance separately. A strict release needs licence-verified media for all
  achievement taxa. The replacement pipeline additionally requires stable provider identity and
  validated direct thumbnail/detail URLs; a Commons/iNaturalist source page alone is insufficient.
- Expand licensed reference-photo and specific-silhouette coverage whenever practical. Coverage
  is reported, not faked with waivers; the app retains a bundled group silhouette where no more
  specific reusable asset is available.
- XP and completion are always recalculated, so a catalogue change can raise or lower them.
