# Wildlife Progression Rules — Regional runtime v0.4

**Status:** Implemented for internal development; XP values remain deliberately experimental
**Date:** 21 August 2026
**Authority:** `Wildlife_prd.md` remains authoritative. This file records the current runtime configuration and the decisions that remain editable before release.

**Catalan review copy:** [`progression_rules_ca.md`](progression_rules_ca.md)

**Implementation:** `GeneratedProgressionConfig.kt` holds `progression-0.4-regional-experimental`. It adds regional events without rewriting existing ledger entries. The regional catalogue, rarity and achievement contracts are defined in [`regional_catalogues.md`](regional_catalogues.md).

## 1. How to revise this proposal

All tunable decisions are collected in the tables in Sections 3–6. A reviewer should change the values in those tables and record the decision in Section 10. Narrative sections define safety and data behavior and should change only when the underlying product contract changes.

Rules use stable keys such as `confirmed_observation` and `field_ranger`; UI copy may be translated or renamed freely. XP is recalculated with the current rules.

## 2. Non-negotiable rules

Revised 24 December 2026 for the backend rebuild. `game/Progress.kt` implements these rules for every screen.

- XP, level and regional progress are always recalculated from the user's public iNaturalist observations. Nothing is stored as a separate ledger, so a new phone gives the same result.
- XP and level can go down when an identification is corrected or an observation is deleted.
- All public observations count, including those made before using Wildlife and those not shared through it. No confirmation step is needed.
- Observations that iNaturalist marks captive or cultivated count towards nothing.
- Wildlife remains read-only; no progression mechanic may require an undocumented iNaturalist write path.
- Levels and rewards are cosmetic. They never change observation visibility, scientific status or access to biological information.
- Encounter rarity, regional standing, conservation status, verification and observed state are separate concepts.
- A species counts only for the guide of the region where it was observed. Regions come from the public country, as defined in [`regional_catalogues.md`](regional_catalogues.md).
- Species outside the guides, and observations outside the guide regions, earn the standard XP only.
- A guide entry is matched by exact taxon first and then by species, so subspecies count as their species unless the guide lists the subspecies itself.

Where later sections mention confirmation, ledger events, event keys or a preserved highest level, these rules take precedence.

## 3. XP event configuration

These keys and values are the editable source for the current internal implementation.

| Event key | Trigger | XP | Enabled | Notes |
|---|---|---:|---|---|
| `confirmed_observation` | A matched public observation is explicitly confirmed in Wildlife | 10 | Yes | Matches the current ledger |
| `first_species` | The user's first confirmed species-level collection taxon globally | 100 | Yes | Global. Lowered from 500 so that regional guides matter |
| `research_grade` | A previously known public observation first reaches Research Grade | 50 | Yes | Enabled after durable quality-transition detection and idempotency were implemented in lifecycle schema v5 |
| `regional_discovery` | First confirmed unlock of a taxon in the region containing the observation | 100 | Yes | Keyed by region, frozen catalogue version and taxon |
| `regional_rarity_bonus` | Additive encounter-rarity bonus on the first regional discovery | 0–150 | Yes | Never a multiplier; fixed by the catalogue version at award time |
| `regional_icon_discovery` | First regional discovery of one of the region's five Icons | 1,000 | Yes | Standing reward; independent from encounter rarity |
| `regional_essentials_complete` | Complete the region's 10-species Essentials checklist | 1,500 | Yes | One award per frozen checklist version |
| `regional_icons_complete` | Complete the region's 5-species Icons checklist | 3,000 | Yes | One award per frozen checklist version |
| `identification_given` | A qualifying identification given to another iNaturalist user | 25 | No | v1.2; requires validated source fields, self-exclusion and daily cap |
| `anomaly_confirmed` | A reviewed out-of-range sighting passes the required delay | 250 | No | Requires a versioned range signal; never infer it from Research Grade alone |

### 3.1 Repeat-observation rule

The current app awards `confirmed_observation` once per confirmed public observation. For the placeholder progression release, use the following diminishing-return schedule per species-level collection taxon and ISO week:

| Confirmed observation of the same species in one ISO week | Base observation XP |
|---:|---:|
| 1st | 10 |
| 2nd | 5 |
| 3rd | 5 |
| 4th and later | 0 |

`first_species` and `research_grade` are independent of this repeat schedule. An unidentified or genus-level observation may earn base observation XP, but it earns `first_species` only if a later sync supplies a species-level collection taxon and no corresponding first-species event already exists.

### 3.2 Encounter rarity configuration

Encounter rarity bonuses are enabled for the bundled pilot catalogues. They are additive and apply only when a regional catalogue entry is first unlocked.

| Encounter rarity | First-regional-discovery bonus | Enabled |
|---|---:|---|
| Common | +0 | Yes |
| Uncommon | +25 | Yes |
| Rare | +75 | Yes |
| Very Rare | +150 | Yes |
| Unknown | +0 | Yes |

Raw observation frequency must not be presented as biological rarity. The levels count how many different people report a species in the region and were reviewed by hand; the rule is in `ui_architecture.md`, section 6.7. The catalogue tool never calculates or changes them. A new species is Unknown until someone reviews it. Bonuses are frozen with the catalogue version used by the award.

### 3.3 Regional Icon discovery

Recording one of a region's five Icons carries a bonus of its own, independent of encounter rarity. It allows a species to be both easy to encounter and exceptionally valuable to the collection fantasy. For example, an African elephant may truthfully be presented as **Common · Regional Icon** while a common warthog remains simply **Common**.

This reward was previously a separate `legendary` prestige tier. That tier named exactly the region's five Icons in every pilot catalogue — the checklist importer enforced it — so it was removed and its bonus attached directly to Icon membership. The reward is awarded once per region, catalogue version and taxon. A species may be an Icon in more than one region, but an observation counts only in the region where it was made.

Illustrative first-discovery totals, before Research Grade:

| Example | Base observation | Global first species | Regional discovery | Rarity | Icon | Total |
|---|---:|---:|---:|---:|---:|---:|
| Common ordinary species, first ever sighting | 10 | 100 | 100 | 0 | 0 | 210 |
| Common Regional Icon, first ever sighting | 10 | 100 | 100 | 0 | 1,000 | 1,210 |
| Common Regional Icon already seen in another region | 10 | 0 | 100 | 0 | 1,000 | 1,110 |
| Very Rare ordinary species, first ever sighting | 10 | 100 | 100 | 150 | 0 | 360 |

These values express game significance without falsely labelling an iconic animal as biologically rare. They remain subject to account simulation before closed beta.

## 4. Level configuration

The user's level is the highest threshold less than or equal to total XP.

| Level key | Display name | Lifetime XP threshold | Approximate first-species milestones | Cosmetic reward |
|---|---|---:|---:|---|
| `tourist` | Tourist | 0 | 0 | Default profile title |
| `explorer` | Explorer | 500 | 5 | Selectable “Explorer” title |
| `naturalist` | Naturalist | 2,500 | 23 | Selectable “Naturalist” title |
| `tracker` | Tracker | 10,000 | 91 | Selectable “Tracker” title |
| `field_ranger` | Field Ranger | 30,000 | 273 | Selectable “Field Ranger” title |
| `master_ranger` | Master Ranger | 75,000 | 682 | Selectable “Master Ranger” title |
| `legendary_ranger` | Legendary Ranger | 200,000 | 1,819 | Selectable “Legendary Ranger” title |

The milestone column is explanatory only. Levels are calculated from XP, not species count.

**Three levels in each rank** (owner's decision, 30 December 2026). What this table calls a level is called a rank in the app, and each one is divided into three levels, I, II and III, at equal thirds of the XP up to the next rank, rounded down. Legendary Ranger has only one. The thresholds of the table do not change.

| Rank | I | II | III |
|---|---:|---:|---:|
| Tourist | 0 | 166 | 333 |
| Explorer | 500 | 1,166 | 1,833 |
| Naturalist | 2,500 | 5,000 | 7,500 |
| Tracker | 10,000 | 16,666 | 23,333 |
| Field Ranger | 30,000 | 45,000 | 60,000 |
| Master Ranger | 75,000 | 116,666 | 158,333 |

### 4.1 Progress calculation

For every level except the last, with the thresholds of the levels I, II and III:

```text
progress = (total XP - current threshold) / (next threshold - current threshold)
```

Clamp progress to `0…1`. At the highest level, show the lifetime total without a fabricated next target.

### 4.2 Experimental pacing

Illustrative runtime events, before any later Research Grade reward:

| Scenario | XP awarded | Resulting level from a new account |
|---|---:|---|
| First Common regional species | 210 | Tourist |
| First Very Rare regional species | 360 | Tourist |
| First Common Regional Icon | 1,210 | Explorer |
| Complete Essentials after their final first-regional discovery | +1,500 | Depends on prior discoveries |
| Complete Icons after their final first-regional discovery | +3,000 | Depends on prior discoveries |

These examples no longer predict runtime pacing because regional discoveries, rarity, Icon discovery and versioned checklist completion are active. Before any release, simulate realistic regional field histories and revise thresholds if users progress too slowly or too quickly. Existing ledger events remain unchanged when values or thresholds are revised.

### 4.3 Simulation — 24 December 2026

`calculateProgress` was run on 24 public accounts, mostly active in Spain and nearby. With the
previous values everyone with 300 or more observations was already at the highest level, and new
species gave about 90% of all XP. The table below was made with the rarity levels and amounts of
version 0.3 and has not been repeated with those of 25 December 2026:

| Public observations | Level |
|---:|---|
| 13–21 | Explorer |
| 35–98 | Naturalist |
| 112–231 | Tracker |
| 306–667 | Field Ranger (one Master Ranger) |
| 1,119–1,374 | Master Ranger |
| 1,510 or more | Legendary Ranger |

One observation of each species in a guide, before Research Grade, gives:

| Scenario | XP | Level |
|---|---:|---|
| 10 Common guide species | 2,100 | Explorer |
| 50 Common guide species | 10,500 | Tracker |
| 200 Common guide species | 42,000 | Field Ranger |
| Complete Caribbean (800 taxa) | 216,375 | Legendary Ranger |
| Complete Mediterranean Europe (798 taxa) | 215,230 | Legendary Ranger |
| Complete East Africa (925 taxa) | 229,100 | Legendary Ranger |

## 5. Rewards and unlocks

The runtime grants profile titles only. A user may display any title at or below their current level.

| Reward type | Runtime rule |
|---|---|
| Profile title | Enabled; one title per reached level |
| Themes or colour palettes | Disabled |
| Special catalogue access | Prohibited; biological information is never level-gated |
| XP boosters or multipliers | Prohibited |
| Competitive advantage | Prohibited |
| Physical or monetary reward | Out of scope |

A level can go down, and its title goes with it. No highest level is stored.

## 6. Badge and streak configuration

Generic badges and streaks remain disabled. Regional Essentials and Regional Icons are active core collection achievements and are versioned separately from the generic badge candidates below.

| Candidate key | Proposed requirement | Enabled | Blocking definition |
|---|---|---|---|
| `first_field_note` | 1 confirmed public observation | No | Badge visual and copy review |
| `ten_species` | 10 distinct confirmed species | No | Decide whether historical collection entries count |
| `fifty_species` | 50 distinct confirmed species | No | Decide whether historical collection entries count |
| `research_contributor` | 10 observations reach Research Grade | No | Research Grade transition sync |
| `night_owl` | 5 qualifying nocturnal observations | No | Local solar-time definition; clock time alone is insufficient |
| `biome_master` | 50% of a frozen regional catalogue | No | Frozen catalogue and biome/region denominator |

Badge awards are cosmetic and grant `0 XP` in this proposal. Streaks also grant `0 XP`; their recurrence, grace period and timezone behavior must be reviewed before implementation.

## 7. Event identity and lifecycle

Suggested idempotency keys:

```text
observation:<observation UUID>
first_species:<collection taxon ID>
research_grade:<observation UUID>
regional_discovery:<region key>:<catalogue version>:<collection taxon ID>
regional_rarity:<region key>:<catalogue version>:<collection taxon ID>
regional_icon_discovery:<region key>:<catalogue version>:<collection taxon ID>
regional_essentials:<region key>:<catalogue version>
regional_icons:<region key>:<catalogue version>
identification_given:<identification ID>
anomaly_confirmed:<observation UUID>:<range rules version>
```

`observation:<UUID>` is the existing stored key for the logical `confirmed_observation` event and must remain stable; renaming it would risk duplicate awards on upgrade.

- Relinking the same immutable iNaturalist user ID resumes its existing ledger.
- Linking a different user ID shows that user's independent progression.
- Unlinking hides personal progression but does not silently erase it; explicit local-data deletion is a separate privacy action.
- A taxon swap may change collection placement but does not delete old XP events.
- A rules update recalculates levels from lifetime XP but does not mutate existing event amounts.
- Catalogue updates recalculate visible completion but never revoke historical regional XP or an earned versioned achievement.

## 8. UI contract for the current runtime

The first progression UI may show:

- current level name;
- lifetime XP;
- progress to the next level;
- XP remaining to the next level;
- recent ledger events with plain-language sources;
- selectable earned profile title.

It must not show disabled badges, rarity multipliers, streaks or “coming soon” rewards as if they were earned features. Loading, empty, unlinked and recoverable-error states are required.

Encounter rarity is hidden from every screen since 24 December 2026. The rarity bonus in section 3.2 is active, with the levels and amounts agreed on 25 December 2026. The app says that a species seen by fewer people gives more XP, in Profile and in the celebrations, without naming its level. See `ui_architecture.md`, section 6.7.

## 9. Versioning and revision policy

| Field | Current value |
|---|---|
| Current runtime rules | `progression-0.4-regional-experimental` |
| Planned rules | Freeze a reviewed release version before beta |
| Intended audience | Internal development and pre-beta device testing |
| Threshold stability guarantee | None before closed beta |
| XP ledger rewrite allowed | Never |
| Highest-level preservation | Required once closed beta starts |
| Review deadline | Before progression rules are frozen for closed beta |

Implementation should centralize enabled events, XP values and thresholds in one configuration object covered by unit tests. UI code must consume the resulting projection rather than duplicate numbers or level names.

## 10. Review log

| Date | Rules version | Reviewer | Decision summary |
|---|---|---|---|
| 13 August 2026 | `progression-0.1-placeholder` | Codex proposal | Initial editable placeholder; awaiting product review |
| 21 August 2026 | `progression-0.2-regional` | Product owner direction | Keep Legendary as regional prestige, separate from encounter rarity; add region-bound discovery and checklist rewards without rewriting existing XP |
| 21 August 2026 | `progression-0.2-regional-experimental` | Internal implementation | Enabled regional discovery, rarity, Legendary and checklist rewards with higher internal-test values; values remain adjustable before release |
| 24 December 2026 | `progression-0.3-regional-experimental` | Product owner direction | Recalculate XP from all public observations, let XP and level drop, exclude captive organisms, and use the public country for regions. Lower a new species from 500 to 100 XP and set new level thresholds, based on 24 real accounts |
| 25 December 2026 | `progression-0.4-regional-experimental` | Product owner direction | New rarity levels for every species, based on how many people report it, with half the bonus: 25, 75 and 150. Domestic and extinct animals (21 entries) left the catalogues |
| 23 August 2026 | `progression-0.2-regional-experimental` | Product owner direction | Remove the Legendary prestige tier: it named exactly the region's five Icons, so its 1,000 XP reward moved onto Icon discovery as `regional_icon_discovery`. Existing `regional_legend:` ledger keys are rewritten in place by lifecycle schema v8, so earned XP and its history survive and no species is rewarded twice |
