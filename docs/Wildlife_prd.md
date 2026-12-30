# Wildlife — Product Requirements Document v5 (Permanent read-only, regional expansion)

**Status:** Adopted direction for design and development
**Date:** 21 August 2026
**Content-pipeline amendment:** 24 August 2026
**Platform:** Native Android (Kotlin + Jetpack Compose)
**Backend:** Not required for core features; optional later for social features
**API posture:** **Permanently read-only. No OAuth dependency and no writes to iNaturalist.**

> Wildlife must remain useful if OAuth access is never granted. All observation creation happens in the official iNaturalist app via Android handoff; Wildlife reads public records and owns only the companion game experience.

---

## 0. Scope decisions

| Decision | Choice |
|---|---|
| API access | **Unauthenticated read only.** OAuth is not part of the product plan |
| Capture | **Handoff only** — photo taken with the phone's own camera, chosen in Wildlife, submitted through the official iNaturalist app |
| Account linking | **Username only.** No password, no OAuth, no verification code |
| Geographic scope | 24 owner-defined world regions with staged catalogue rollout; architecture must support later additions/splits |
| Initial catalogue rollout | Three contrasting pilot regions, beginning with Mediterranean Europe as the migration path from Catalonia |
| Taxonomic scope | Photographable mammals, birds, reptiles, amphibians, conspicuous fish and a restrained selection of distinctive invertebrates |
| Regional game layer | Frozen catalogue completion, 10 Regional Essentials and 5 Regional Icons |

---

## 1. Product vision

Turn nature observation into a collection game, using iNaturalist as the biological backbone.

**Priorities, in order:** see the animals the user has found, in any region; see what they have and lack in each region; find wildlife nearby. Outings and trips are a record, not the centre. They decide the navigation, the opening screen and what leads each page.

**Audience for now:** the owner and some friends, on Android phones. Keep infrastructure small.

**Positioning:** Wildlife is a *recruitment funnel for iNaturalist*. It adds progression, regional completion, rarity and a visual collection — the things iNaturalist deliberately does not do — while sending every actual observation into iNaturalist itself, where real identifiers verify it and it contributes to real biodiversity science.

**What Wildlife never builds:** taxonomy, identification, community verification, or the observation record. In this version, not even the write path.

---

## 2. Architecture principles

1. **iNaturalist is the source of truth.** Wildlife's database holds only the game layer plus a read cache keyed by `inat_uuid`.
2. **Read-only API posture.** Every endpoint used is public and unauthenticated. No iNaturalist tokens are stored. Wildlife still processes personal data and must provide normal privacy, retention and deletion controls.
3. **Core traffic is direct from the device.** The on-device adapter uses a custom User-Agent, conservative request pacing and durable caches. It never writes to iNaturalist.
4. **Regional data is built and versioned before release.** Catalogue membership, boundaries, rarity, achievement definitions, names, sourced summaries, conservation snapshots and media manifests are local and refreshed only through explicit versioned content updates. Direct thumbnail/detail URLs and provenance are resolved during content authoring; ordinary browsing never performs media discovery.
5. **Everything is recomputed.** Collection state, percentages, XP and level are recalculated from the user's public iNaturalist observations. XP and level can go down when iNaturalist data is corrected.
6. **Offline browsing, online sync.** Capture no longer needs offline support — the iNaturalist app owns that — but the catalogue and collection must be fully browsable without coverage.
7. **Global taxa, regional membership.** Taxon identity/media are deduplicated globally; catalogue membership, encounter rarity, standing and completion are regional.

---

## 3. Account linking

No password is ever requested, and no OAuth screen is shown.

1. The user enters their iNaturalist username.
2. Wildlife finds that public account, shows its photo, name and number of observations, and asks whether it is theirs. Then it stores its permanent user ID. The username is display text and may change.
3. The first sync downloads every public observation. All of them count.

Anyone can enter any username, because Wildlife only shows what is already public and keeps the result on the phone. Leaderboards would need a proof of identity first; that belongs to a later social feature.

Unlinking deletes the account and its observations from the phone. A new phone reaches the same result by linking again.

**Onboarding for users without an iNaturalist account:** the regional catalogue and "what can I see here" are browsable immediately, unlinked. Signing up happens on iNaturalist's own site, then linking as above. Present this as a two-minute step, not a barrier.

---

## 4. Capture — sharing a sighting

Wildlife does not take, keep or upload photos. It connects the phone's gallery to iNaturalist, and celebrates the result.

**Flow:**
1. The user photographs with the phone's own camera, then taps + in Wildlife and chooses photos of one sighting. The system file picker is used because Android's newer photo picker removes the location from photos.
2. Wildlife shows the date and the place the photos carry, and says so when both or either must be added in iNaturalist. It never invents or repairs them. It keeps the place on the phone, for the case where iNaturalist hides it or moves it to protect the animal.
3. The original files go to the official iNaturalist app (`org.inaturalist.android`, or iNaturalist Next) through Android's share intent, with temporary read permission. iNaturalist reads the date and location itself and gives **its AI suggestion**, which Wildlife cannot offer.
4. When the user returns, Wildlife checks for the new public observation, then every 20 seconds for up to 10 minutes while the app is open. Home explains what is being waited for and offers to reopen iNaturalist.
5. The observation counts and is celebrated once it is public. Nothing has to be confirmed or matched in Wildlife.

**Celebrations:**
- Two moments: *your observation is now public* and *the community confirmed it* (Research Grade).
- They apply to every new public observation, however it was created.
- What was observed before linking is one summary, never a series of celebrations.
- A finished list of Essentials or Icons, one award that is new, complete or of a region, and a new rank have their own page after it. Any other award and the goal are shown on the page or sheet that was already going to appear.
- News found by a background sync waits until the app is next opened. Several pieces of news share one page or one sheet, except each new Icon or Essential, which has a page of its own before them.

**Fallbacks:** without the iNaturalist app, offer the Play Store or the website, where photos must be chosen again.

**Constraints to design around:**
- iNaturalist returns no result, so Wildlife cannot know whether the form was submitted and never claims that it was.
- Wildlife cannot make iNaturalist upload in the background.
- One handoff represents one sighting. Photos of different sightings are for the user to separate.

**What this version gains:** iNaturalist's computer vision identification, which is unavailable to third parties through the API. The v2 in-app path had no AI at all. This is a genuine product improvement, not only a compliance workaround.

### 4.1 Observation management

Capture only shares photos. The user's public observations are organised in three concepts:

- **Outing:** everything found in one visit to a place, or on consecutive days away.
- **Sighting:** one observation, with its photos, date, place and the note written on iNaturalist.
- **Species:** the animal, its information and all the user's sightings of it.

An outing contains sightings, and each sighting leads to its species.

- Animals shows the species, the sightings and the map, grouped by year or outing, filtered by animal group and searched by name, and every sighting has its own page with a link to the public iNaturalist record.
- One place shows when the data was last updated and allows a retry.
- Wildlife never edits or deletes an iNaturalist observation.

---

## 5. Sync engine

No webhooks. Poll-based and unauthenticated through an Android data-layer adapter, keeping API parsing outside Activities and composables.

```
GET observations for immutable user ID, filtered by updated time
GET public user profile for linking and display metadata
GET public identification activity, only if the validated API contract supports the required fields
```

| Trigger | Action |
|---|---|
| App opened | Immediate sync for the linked user |
| Background (future WorkManager slice) | Refresh only observations whose individual check time is due, for recently active users |
| Returning from sharing photos | Immediate sync, then every 20 seconds for up to 10 minutes while the app is open |

**Incremental cursor.** Sync a fixed update-time window, paginate it idempotently, retain an overlap window for concurrent edits and advance the watermark only after every page succeeds. Observation ID is a pagination key, not the update watermark.

**Per-observation refresh priority.** Wildlife stores a local `next_check_at` and refresh priority for each observation. New, pending and Needs ID observations are checked most often; observations with recent community activity are checked less often. After Wildlife observes Research Grade and completes one confirmation pass, that observation leaves routine refreshes. It remains eligible for a manual refresh and a rare full reconciliation because public quality and taxonomy can still change. Due observations should be batched into as few upstream requests as the validated API permits; this policy must not become one request per observation. Failures use increasing retry delays and never cause continuous polling.

**Deletion handling.** Authenticated deletion feeds are unavailable. Run periodic full reconciliation and mark missing records as unavailable only after repeated confirmation, since deletion, privacy changes and temporary API failures can look similar.

**Pagination:** `id_above`, never `page` — the offset path caps at 10,000 results.

**Identification drift.** A species identified today may be reclassified later, or demoted to genus. iNaturalist also performs periodic taxon splits and swaps.
- Key observations on `inat_uuid`. Also store the current taxon ID and taxon-change mappings; an observation UUID and a taxon ID represent different entities.
- Recalculate the collection, XP and level on every sync. All of them may go down.
- Never present a changed identification as a penalty.

**Known read-only limitations:**
| Limitation | Impact | Handling |
|---|---|---|
| Obscured coordinates for threatened species | Heatmap slightly imprecise | Use a coarse grid, not exact pins |
| Private/hidden observations invisible | Some records never appear | Explain once during onboarding |
| No access to user's own true coordinates | Same as above | Accepted |

---

## 6. Collection and regions

- **Collection is one album per region.** It shows the species the user has found and those still to find, and replaces both the earlier personal Collection and Explore's species guide. The user's history across all regions lives in Animals: species, sightings and map.
- **Every public observation identified to species counts, whether or not the species belongs to a regional guide.** A species outside the guides enters Collection normally, uses the user's photograph when available and earns the standard XP. It is labelled an **Extra discovery** when its region has a guide. Captive or cultivated sightings stay out of Collection and earn nothing; Observations lists them with the reason.
- A found species shows the user's own photo. A missing one shows a silhouette. The collection can be narrowed by animal group and by found or to find, searched by name, ordered, and shown in three columns or two. A search from the regions page says which regions have a species in their catalogue.
- **A region has its own identity:** a page colour, an illustrated landscape that fills in at 1, 10, 25, 50, 100 and 250 species, and its Essentials and Icons. All of it is on one page per region, with the other regions always at the top. Progress is shown in counts, never as a percentage of the catalogue.
- **Extra discoveries** are shown in their group, marked as outside the catalogue. They never increase its total, the Essentials or the Icons. **Invertebrates** have their own series, which say that they are not part of the catalogue, and each species found counts for the landscape of the region.
- The current region comes only from a one-shot device location assigned through the bundled boundaries. It is not manually editable. After every fresh launch Collection opens on that region. The user may open another region for the rest of the session, but that never changes Nearby or regional progress. The current region also gives its colours to the pages that are about no region; without a location, the region of the latest sighting does. Without a usable fix, show unavailable/last-known state rather than silently choosing a region.
- A species observed in another region remains in the user's history but does not fill its place in this region's album. Region assignment is persisted against the observation UUID and boundary version.
- **Taxon-counting rule:** collection entries are keyed by the species-level ancestor taxon ID, not the observation's lowest exact taxon ID. Subspecies and varieties unlock and appear under their parent species; their exact identification remains visible in species detail. Genus-only or higher identifications remain as separate "awaiting species identification" entries. Show the overall number as **collection entries**, with identified-species and awaiting-identification subtotals, because iNaturalist's `species_counts` result can include coarser taxa.
- Cache the observation's exact taxon ID and rank plus its collection taxon ID and rank. Recompute this projection whenever iNaturalist changes an identification so Wildlife follows the semantics of iNaturalist's `species_counts` endpoint.
- **Verification state is part of the Collection UI:** an entry enters as *unverified* and becomes *confirmed* when iNaturalist reaches research grade. Half of all iNat observations are identified within two days, average around 18 days — a naturally paced delayed reward.
- Species detail: scientific data, conservation status, Wikipedia summary, a map of where it is commonly seen in the region versus the user's own points. Every species-level observation can open a detail page even when its taxon belongs to no installed catalogue; the basic page shows the user's own observations at once, and adds the family, description, conservation status and licensed photo from iNaturalist when they can be downloaded.

### 6.1 Catalogue asset curation (hidden work — plan for it)

Names and taxonomy come from a versioned iNaturalist export. Photo reuse is decided by explicit licence metadata, not by hosting domain. Store author, source URL, licence code and required attribution for every reference image.

**Regional source contract:** [`regional_catalogues.md`](regional_catalogues.md) defines the 24 owner-supplied regions, boundary-completion requirements, catalogue schema, content policy, achievement lists and authoring validation. The attached source workbook's animal proposals are not approved content and are ignored.

The existing Catalonia `place_id=12997` / 580-entry snapshot remains a provisional development input while Mediterranean Europe becomes the first pilot catalogue. Raw regional occurrence pools are never launch denominators. Each release catalogue is curated, frozen and bundled from deterministic source manifests. “Frozen” means an immutable versioned release snapshot, not permanently locked authoring data: Essentials, Icons and membership stay easy to edit, and approved changes publish as a new catalogue version without revoking earned history. Ordinary startup/browsing never regenerates or silently replaces a catalogue from live API frequency.

Build the reference image set from licences compatible with the intended distribution and business model. The networked content-authoring refresh resolves the preferred Wikimedia Commons or iNaturalist asset once, records the stable provider identity, direct thumbnail/detail URLs, source page, creator, licence, dimensions and selection evidence, and freezes those inputs for the offline deterministic Android content build. This manifest is the primary source. When a guide species has no photo or description, opening its page asks iNaturalist for them. The answer is stored for 30 days and never changes what the guide says.

Species pages read identity, summary, conservation and media selection locally. What is missing is left out or shown as unavailable. A species the user has found leads with their own photo; a missing one leads with its silhouette, and the licensed reference photo is shown when asked for. Silhouettes that only show a relative or a typical animal of the group are drawn differently from exact ones, and the species page explains it. Nearby shows licensed reference photos, because its purpose is to recognise the animal, with author and licence visible and a silhouette when no reusable photo exists. Incompatible provider photos remain blocked.

Global taxon/media records are deduplicated across regions. Bundle compact broad-group silhouettes, curate the most specific reusable silhouettes and reference photos available, and report coverage without inventing assets. Images are downloaded only when they appear on screen and kept in one 1 GB image cache, so text always works offline and images already seen usually do. No region is downloaded in advance.

Bird songs require **Xeno-canto** (open API, CC-licensed). Birds only.

---

## 7. Gamification

### 7.1 XP

| Event | XP |
|---|---|
| Confirmed observation repeats in one ISO week | 10, 5, 5, then 0 |
| First species globally, including an Extra discovery | +100 |
| First valid unlock in the containing regional catalogue | +100 |
| Regional encounter rarity on first unlock | Common +0; Uncommon +25; Rare +75; Very Rare +150; not known +0 |
| Regional Icon on first regional unlock | +1,000 |
| Complete 10 Regional Essentials | +1,500 |
| Complete 5 Regional Icons | +3,000 |
| Reaching research grade | +50 |
| Identification given to another user on iNaturalist | +25 |
| **Out-of-range sighting confirmed after review delay** | **+250, "Anomaly" badge** |

**Encounter rarity** is regional and versioned: Common, Uncommon, Rare and Very Rare. It estimates encounter/photograph difficulty from reviewed evidence; raw observation count, conservation status and verification are not rarity.

**Rarity is shown in two ways (27 December 2026),** now that its levels are reviewed: by its name on the large card of the home, of the species page and of its celebration, and as one to three leaves on the card of a found species that is uncommon, rare or very rare (30 December 2026). The species of a region and of Animals can be filtered by it. No screen orders by it. Its XP bonus stays active, with the levels and lower amounts agreed on 25 December 2026. The app explains the bonus, and only the bonus: a species that fewer people see gives more XP. It says so in Profile and when it celebrates such a species, without the name of a level (26 December 2026).

**Regional standing** is orthogonal to rarity. A region's fixed five-species Icons list is the highest standing a species can hold, and it carries game value independently of how hard the animal is to find. A species may be `Common · Regional Icon`: an elephant can be locally attainable but still carry more game value than a common warthog because it defines the regional collection fantasy. Standing is not a claim that the species is scarce or threatened.

A separate `Legendary` prestige tier was specified alongside this and shipped in the pilot catalogues. In practice it named exactly the five Icons of each region and nothing else, so it was removed on 23 August 2026; its +1,000 reward moved onto Icon discovery.


**Out-of-range rewards.** Define the signal explicitly using validated public API fields or a versioned range dataset. Research Grade alone is not fraud-proof. Award only after a delay, exclude the bonus from competitive ranking until confirmed, and flag ambiguous cases for review.

### 7.2 Progression

- Ranks: Tourist → Legendary Ranger, with three levels in each one but the last. Unlocks strictly cosmetic.
- Streaks: consecutive days and consecutive weekends with at least one observation.
- Awards: badges with three stars, which give no XP. Fourteen count species by kind of animal, one for each region counts 25 species, its Essentials and its Icons, nine are about how and when one goes out, and four about what is hard to get. The finished lists give their own XP.
- One goal at a time, chosen by the user, with no deadline and no XP. Nearby shows its species first. Until the user chooses, it is the Essentials page of the region of the latest sighting.
- Earlier ideas, not planned: *Biome Master* (50% of a region), seasonal badges.

The editable internal placeholder for level thresholds, event eligibility, cosmetic rewards, disabled mechanics and migration behavior is maintained in [`progression_rules.md`](progression_rules.md). It is not a final product decision and must be reviewed before closed beta.

**Denominator stability.** Regional species lists grow over time, which would silently erode users' completion percentages. Freeze every regional catalogue/checklist version and announce replacements as new content. Completion, XP and achievements are recalculated against the installed catalogue version, so a changed checklist can change them.

### 7.3 Anti-spam

Read-only status reduces but does not remove this obligation — Wildlife still influences what its users post through the official app.

- XP weighted toward **quality**: research grade, useful identifications and responsible photo licensing.
- Diminishing returns on repeated observations of the same species within a week.
- Identification XP applies only to qualifying activity after joining Wildlife, excludes self-identifications, has daily caps and is awarded idempotently.
- Leaderboards rank **Wildlife users only**, never the global iNaturalist community.

---

## 8. Regional discovery

The strongest fit with the API, and entirely unauthenticated.

| Feature | Source |
|---|---|
| 24-region definitions and active catalogue | Bundled country-to-region list and regional catalogue |
| Hierarchy below a region | `/v1/places/nearby` where useful, resolved and cached conservatively |
| "What can I see here?" | `species_counts?lat=&lng=&radius=&month=` |
| "What am I missing?" | `species_counts?unobserved_by_user_id=&lat=&lng=` — works with a public user ID, no auth needed |
| Completion and achievements per region | Frozen catalogue/checklists vs. observations assigned to that region |
| Map | MapLibre with the app's own style over OpenStreetMap data from OpenFreeMap and open relief from Amazon. The whole world is in the app, and the user's places are saved by themselves, so it works offline. Coarse observation overlays remain on device. No iNaturalist tiles are used |

Resolve required iNaturalist place IDs during catalogue authoring and store them. At runtime the region is that of the country iNaturalist publishes for the observation, which remains available when exact coordinates are obscured. Observations without a public country do not earn regional progress.

---

## 9. Home, map and statistics

- **Home:** a landing page about the animals: one of them on top, the total with the latest species, the regions, how far the goal is and a few species to find nearby. It is not a chronological feed. It must be worth opening even when nothing new was added.
- **Regions map** — the regions of the world, coloured by how many species have been found there, with a mark when all the Icons or all the Essentials are found.
- **Personal map** — the user's photos on a map of the world with towns, parks and relief, grouped, and placed at coarse cells calculated on the device.
- **Outings** — one way to group the animals, each with its own page.
- **Statistics** — species found over time, animal groups by month, species seen most, and where XP comes from.

---

## 10. Social

| Feature | Implementation |
|---|---|
| Community verification | **Not built.** Surface iNaturalist's verification state and identification thread |
| Collaborator points | XP for identifications given *on iNaturalist*, read from `/v1/identifications?user_id=` |
| Weekly leaderboards | Global (Wildlife users) and friends. Requires a proof of identity that does not exist yet |
| Collaborative raids | Read-only variant: define a challenge by filter (taxon + place + date range) and track aggregate progress by querying `species_counts` / observation counts. **Note:** the v2 design used iNaturalist projects, which requires writes. Not available here |

---

## 11. Non-functional

- **Offline browsing** — catalogue, collection and species pages fully available without coverage. Photo capture works offline; handoff waits for the user to reopen.
- **Battery** — GPS sampled at capture and at "what can I see here" only, never continuously.
- **Visual system** — product screens follow **Àlbum**, defined in `style.md` and `ui_architecture.md`: a premium naturalist's collection album with a page colour and illustrated landscape per region, a cream frame for each species that has been found and a dashed space for each one that has not.
- **Themes** — light, dark and follow system, both designed fully. Outdoor reading in light mode matters. Switching at sunset and sunrise may come later.
- **Precomputed local content** — region definitions, boundaries, catalogue membership, names, taxonomy, rarity, achievements, attribution and thumbnails are generated before release and available locally. Taxon/media records shared across regions are deduplicated. Images need a connection the first time they are seen.
- **Localisation** — Catalan first; Spanish and English at launch. Interface language and species names are separate: a species without a Catalan name shows its English name, then its scientific name.
- **Custom User-Agent** on every direct upstream request, identifying the app.
- **Privacy controls** — clear consent and disclosure, data minimisation, retention limits, export, unlink and deletion.
- **Testing diagnostics** — Settings shows the room that images take and can copy a privacy-safe operational report with aggregate counts, without identity, coordinates, species labels, URLs or local paths. Confirmed local deletion removes all Wildlife-owned durable data and cache, except the chosen theme and language, while leaving iNaturalist untouched. A structured user-data export remains distinct from this test report.
- **Map privacy** — observation overlays remain on device and use coarse cells. The map services receive only the area being shown or saved, never an account, an observation or the position of the phone. An observation that the user excluded from the map before 28 December 2026 can be restored; no page offers to exclude more. That local preference survives observation-cache refresh and never changes iNaturalist. Obscured, unavailable and user-hidden locations are represented separately. The bundled Field Atlas makes no external tile request; the accurate assignment geometry and simplified display geometry are separate local assets.
- **Accessibility** — scalable text, screen-reader labels, sufficient contrast and non-colour status indicators.
- **Image integrity** — AI concept imagery is never shipped. Every catalogue/reference photo requires source, creator, licence code and attribution; otherwise the UI uses an accessible species silhouette.
- **Diagnostics** — local request pacing, stale-data age, sync failures and handoff ambiguity are measurable during beta without collecting them remotely by default.

---

## 12. Explicitly out of scope

| Excluded | Reason |
|---|---|
| Writing observations to iNaturalist | Requires OAuth and is not part of the product plan |
| In-app AI identification | No third-party access to iNaturalist's model. Handoff provides it instead |
| Own verification queue | Already exists at iNaturalist with thousands of real experts |
| iNaturalist projects for raids | Write operation |
| Full invertebrate coverage | Thousands of species; curation infeasible for v1 |
| Weather at time of sighting | Defer to a later version (Open-Meteo has free historical data) |
| Non-bird audio | No source with adequate coverage |
| Exhaustive global biodiversity catalogue | Conflicts with the photographable, curated 24-region product and cannot be maintained responsibly |

---

## 13. Risks

| Risk | Severity | Mitigation |
|---|---|---|
| **Handoff friction kills the core loop** | **Critical** | The main risk of this version. Keep each handoff to one observation, make the return to Wildlife rewarding and measure completion in beta |
| Public API limits or policy changes | High | Pace requests per device, cache catalogue/taxon data for long periods, avoid background polling until measured, and keep the adapter replaceable |
| Photos were shared but no observation appears | Medium | Home explains what is awaited and links to iNaturalist; Wildlife never claims a submission |
| Username claiming / leaderboard gaming | Medium | Progress is private to the phone. Add a proof of identity before any leaderboard |
| Community backlash over gamification | Medium | Quality-weighted XP; collaborator rewards |
| Identification drift confusing users | Medium | Recalculate everything from the current identifications; frame changes as information |
| Catalogue image licensing or curation underestimated | High | Explicit licence metadata, attribution manifest, representative sample and scheduled owner |
| Public data treated as non-personal | High | Privacy design, retention/deletion controls and location minimisation before beta |

---

## 14. Phasing

**Gate 1 — passed 21 August 2026.** After one week of owner field testing, the product owner accepted the handoff, EXIF/one-and-multiple-photo flow, delayed/offline recovery, matching behavior, public read contract, catalogue/media viability, discovery quality and request posture as sufficient to proceed. This is a product go decision, not a statistical reliability guarantee; closed beta still measures completion, ambiguity, false matches and request cost.

**Implementation note — amended 24 August 2026:** the scalable species content/media cutover and current-region/browsed-region correction are implemented. Broad UI redesign may resume. Draft catalogue curation, media coverage and the representative-device matrix remain pilot-release work, not UI-resume blockers. Current implementation and remaining release work are tracked in `Wildlife_roadmap.md`.

**Regional foundation** — Observation management, multi-photo clarity, catalogue generator, local boundaries, global taxon/regional membership model and three pilot catalogues.

**Expanded MVP** — On-device linking/sync, handoff capture, region-bound collection, encounter rarity, Regional Essentials/Icons, near-me discovery and regional/personal map layers.

**Closed beta** — Three pilot regions, progression simulation, localisation/accessibility, structured export and Gate 2 metrics.

**Content scale-up** — Curate and package the remaining regions after the three-pilot generator, assignment and migration checks pass.

**Later** — Generic badges/streaks, leaderboards, collaborator points, filter-based raids, bird audio, weather capture and iOS via Compose Multiplatform.

---

## 15. Permanent read-only boundary

The product and data model must not depend on future OAuth approval. Wildlife will not create, edit or delete iNaturalist observations, access private coordinates, consume authenticated deletion feeds or create iNaturalist projects.

If sharing through iNaturalist proves too cumbersome, reposition Wildlife as a discovery and collection companion. Do not create an unofficial write path or weaken privacy controls to preserve the capture claim.

---

## 16. Current action item

The data layer is rebuilt and a release build works. The visual direction was agreed on 24 December 2026. The remaining screens and states were drawn and agreed on 25 December 2026. Every decision in `ui_architecture.md` section 6 is closed. Next: build it step by step, following section 11 of that document.
