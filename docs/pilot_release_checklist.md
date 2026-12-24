# Pilot release checklist

**Pipeline gate added:** 24 August 2026

This is the operational gate for Mediterranean Europe, East Africa and the Caribbean. It does not
approve biological or balance decisions automatically; it makes their outstanding evidence visible.

## Before a pilot pack is frozen

1. Run `.\catalogue.ps1` and review the proposed changes.
2. Confirm the catalogue, encounter rarity, 10 Essentials and 5 Icons for the
   target regional version.
3. Review description/conservation candidates where useful. Missing sourced values are reported and render as unavailable; do not create placeholder waivers merely for completeness.
4. Confirm each Essential/Icon has licence-compatible media provenance plus validated direct thumbnail/detail variants; a source-page URL alone is insufficient.
5. Change the approved catalogue status to `frozen` and preserve its versioned review evidence.
6. Validate and apply the workbook, then publish strictly. This needs at least one frozen region,
   complete checklists and media for every Essential and Icon:

```powershell
python tools/import_content_workbook.py --apply
.\catalogue.ps1 build -Release
```

## Gate 2 operational checks

Run these with the frozen pilot packs on target devices:

- Deleting the app and linking again must give the same XP, level and collection.
- A sync interrupted by lost coverage or a restart must continue without missing observations.
- An app update must keep the account, observations and hidden map points.
- Species Detail must work offline for text and silhouettes, for species inside and outside the guides.
- Images already seen should appear offline; an image that cannot load must fall back and offer a retry.
- Full local-data deletion must be checked on-device.
- Review beta metrics against the Gate 2 targets in the roadmap before broadening distribution.

Passing these checks does not replace owner approval or device testing.
