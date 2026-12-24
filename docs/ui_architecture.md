# Wildlife UI Architecture

**Status:** Design agreed on 24 December 2026; not built yet
**Visual system:** Àlbum
**Platform:** Android phones, Kotlin, Jetpack Compose, Material 3
**Source of visual truth:** [`style.md`](style.md)

## 1. Decision

The app moves from the current look, called Ranger's Journal in the code, to **Àlbum**.

- New and converted screens use Àlbum. Nothing new is built in the old look.
- Screens are converted one at a time and each step leaves a working app. The data layer rebuilt in December 2026 stays.
- A screen uses one look only. When its replacement works, the old one is deleted.
- Because the navigation changes too, the new look stays on its own branch until Records, Collection, Species and Nearby are ready. Users never get half of each.

## 2. Authority and references

Use this order when something is unclear:

1. Product behaviour and data truth in `Wildlife_prd.md`.
2. Look and interaction in `style.md`.
3. Components, data and order of work in this document.
4. The prototype, [`design-exploration/wildlife-album-matur.html`](design-exploration/wildlife-album-matur.html). Its readable source is in [`design-exploration/source/`](design-exploration/source/).

The prototype uses other people's openly licensed photos, loaded from the internet, and invented sightings. None of that content goes into the app. `wildlife-directions.html` and `wildlife-album.html` are earlier rounds, kept for the record; the second was rejected.

The images in `docs/assets/` and `docs/reference/` show the previous look.

## 3. Architecture boundary

UI state flows in one direction:

```text
Bundled species guides      Public iNaturalist observations
          ↓                              ↓
      Catalogue                 WildlifeRepository (Room)
          └──────────── Snapshot ────────┘
                           ↓
              Screen state (pure functions)
                           ↓
          Compose screen + reusable components
```

`WildlifeRepository.snapshot` is the single source for every screen: account, observations, guides and progress together. It emits again after each change, so no screen refreshes by hand and no two screens can disagree. Coil loads every image through the one `ImageLoader` in `WildlifeApplication`.

Composables do not make network requests, query SQLite directly or derive taxonomy rules. Activities do not own collection logic. Existing repositories and projection objects remain reusable while Activities are replaced.

### Target package structure

```text
com.wildlife.feasibility
├── data          iNaturalist, Room, guides, repository
├── game          regions, XP and levels; no Android code
├── ui
│   ├── theme
│   │   ├── Color.kt
│   │   ├── Type.kt
│   │   ├── Shape.kt
│   │   ├── Spacing.kt
│   │   └── WildlifeTheme.kt
│   ├── components
│   ├── navigation
│   └── screens
│       ├── records        home, outings, sightings, places, photos
│       ├── collection     species by region, regions
│       ├── species
│       ├── nearby
│       ├── capture
│       └── profile        statistics, awards, goal, settings
└── MainActivity.kt
```

This is a migration target, not permission for an unrelated repository-wide move. Move code when its slice is converted.

## 4. Theme contract

`WildlifeTheme` owns every visual value. Raw colours, fonts, corners and spacing appear only in `ui/theme`.

- **Mode:** light, dark or follow system, saved on the device. Follow system is the default.
- **`WildlifeColors`** holds the roles in `style.md` §3, with one instance per theme and region. `RegionTheme(regionKey)` provides the region's page and poster colours to everything inside it. A component asks for `page` or `number`; it never checks which region or theme it is in.
- **Material `ColorScheme`** is filled from the same roles, so standard dialogs, forms and menus match.
- **Type, shapes, spacing, elevation and motion** follow `style.md` §5, §6 and §11.
- `AlwaysDark` wraps the sighting page and `CelebrationColors` the celebration.

Replace the current tokens; do not add a second set next to them. Region accents, level accents, rarity colours and axis colours from the old look go away with the last screen that uses them.

## 5. Components

Look in `ui/components` before creating anything. A pattern used on two screens is one component with parameters.

| Component | Contract |
|---|---|
| `SpeciesCard` | One component for found, Icon and missing, in the three, two and five-column sizes. Takes a ready model: photo or silhouette, number, name, optional line. No repository, rule or rarity inside |
| `SpeciesSilhouette` | Draws an exact shape solid and any other pale with an outline. Falls back to the animal group. Never empty |
| `SpeciesGrid` | Three or two columns, fewer with large text. Lazy, with stable keys |
| `SeriesSection` | Heading, progress and grid for one series, with the "+N to find" tile |
| `ProgressDots` | 2 to 12 steps; above that, the count alone |
| `RegionPoster` | `regionKey` and layers reached, 0 to 6. Drawn once per size and theme and cached |
| `RankEmblem` | Rank and optional progress ring |
| `AwardBadge` | Award and progress |
| `CoverCard` | Photo, title and date for a trip, outing or place, in two sizes |
| `MemoryPager` | The home memories. The user swipes; it never advances by itself |
| `PhotoRows` | Rows of equal height that respect each photo's shape |
| `PhotoMap` | The local map with photo groups; also the small map on other pages |
| `MonthStrip` | Twelve small bars, with a text equivalent |
| `FlipCard` | Species card with two sides; the back is also readable without turning it |
| `GoalCard` | The current goal and three missing species |
| `WildlifeButton`, `SegmentedTabs`, `FilterRow`, `IconCircle`, `SectionHeader`, `WildlifeSheet` | Controls in `style.md` §9 |
| `WildlifeBottomBar` | Three tabs and the camera. The camera opens an Activity, so it is announced as a button, not a tab |
| `WildlifeMessage` | One treatment for empty, offline and error states, with an optional action |

These existing pieces lose their purpose and are deleted with the last screen that uses them: `JournalChapterRail`, `RangerHeader`, `RecordHead`, `SpecimenPlate`, `SlipStack`, `FieldStamp`, `RecordLine`, `JournalButton`, `RegionalGuideHeader`, the encounter-rarity and regional standing marks, everything in `NearbyCarousel.kt`, and the painted background.

### Lessons from the current code that still apply

- Any endless animation keeps the Compose test clock busy and hangs screenshot tests. Components take the progress as a parameter, and screenshot hosts use `StillTheme`.
- Bundled marks are drawn from their SVG path, not through an image loader, so they work offline and in screenshots. Use `TaxonSilhouette` for group drawings.
- A menu's `Popup` needs its own `Box` with its control, or it opens at the edge of the row. Keep it mounted until its exit animation ends.
- Use `BasicTextField` for the search field. Material's field keeps spacing that no theme setting removes.
- Balance icons with different proportions in one shared place, not at each use.

## 6. Data the design needs

The screens read `WildlifeRepository.snapshot`. These are new pure functions over it, tested without Compose, next to `calculateProgress`.

### 6.1 Outings

An outing is everything the user recorded in one visit to a place, or on consecutive days away from home. It is calculated, never stored as truth, so corrected observations are always reflected.

Its title comes from its place names, and its dates and counts from its sightings. Titles such as "Kenya and Tanzania" are possible; invented names are not. **Open:** the distance and gap in days that separate two outings, and how "home" is found. Test the rule on several real accounts before building the screen.

The app has no place name from iNaturalist. `PlaceLabeler` asks the phone for one, may get nothing, and forgets the answers when the app closes. Outings and places need names that are stored and a readable fallback.

### 6.2 Series and album numbers

The catalogue has order and family, but no series. The 36 series, their Catalan and English names and the order or family that belongs to each are in [`design-exploration/source/series.py`](design-exploration/source/series.py). Move them into the catalogue pipeline as reviewed content; do not copy them into a screen.

The album number is the position in the region's catalogue, in series order. **Open:** a new catalogue version would shift the numbers. The simple solution is to store a number per species and give new species the next free one.

### 6.3 Extra fields from iNaturalist

| Field | For | Today |
|---|---|---|
| Observation text (`description`) | The user's note on a sighting | Not downloaded |
| All photos | Several photos per sighting | Downloaded |
| Time and place | Sighting page, outings | Time and public coordinates downloaded; no place name |

Reading one more public field keeps the app read-only. The user's text is shown as it is and never translated or summarised.

### 6.4 Species names

Catalan species names are needed for a Catalan-first app and the catalogue has almost none: 15 of 3,639 species. In the prototype, iNaturalist supplied names for 592 of the 800 Mediterranean species, but only 185 of 931 in East Africa and 159 of 813 in the Caribbean. Add names by language in the catalogue pipeline, with their source, and use the order Catalan, English, scientific.

### 6.5 Silhouettes

Each species keeps the relationship its silhouette has to it: exact, genus, family, typical of the group. The drawing depends on it. In the prototype, 305 of 800 Mediterranean shapes were exact, 149 of 931 in East Africa and 152 of 813 in the Caribbean. The rest are drawn pale, which is why the pale version has to look good.

Prefer a typical animal of the same **series** over one of the same order. In the catalogue, 17 whales and dolphins fall back to an order-level shape, and that order also contains the hoofed land mammals. Review by eye the exact shapes too: the Masai and reticulated giraffe drawings are only pieces of coat pattern in PhyloPic. Whether the app shows them today has not been checked.

### 6.6 Memories, goal and awards

- **Memory of the day:** the first that applies of: an outing on this date in an earlier year, a large trip, a first sighting of an Icon, a place not visited for a long time, the latest outing. It changes once a day, not each time the app opens. All sentences are templates over stored facts.
- **Goal:** one at a time, no deadline, no XP. The user picks a series; until then the app suggests the Essentials page for a small collection, or a series that is close to complete. Saved on the device.
- **Awards:** the Essentials and Icons pages exist in the game rules. Four more were shown as proposals: first complete series, one place in all four seasons, all five animal groups, and the same species in five different years. They give no XP. **Open:** the owner agreed the look, not yet these rules one by one.

### 6.7 Rarity

No screen reads `encounterRarity`. The field stays in the catalogue. **Open:** the XP rules still give up to 300 XP for it, which the app could not explain on screen. The recommendation is to switch that bonus off until the data is reliable. XP is recalculated, so totals would drop.

## 7. Screen contracts

Layout and content are in `style.md` §10. This section has the behaviour that must survive.

### Records (home)

- Reads only stored data, so it opens at once and offline.
- Without an account or sightings it explains how to begin; that state is still to be drawn.
- After photos are handed to iNaturalist, it shows that they are on their way until a new observation appears, the user hides it or a day passes. It never claims that the observation was submitted.

### Collection and regions

- Replaces both the current Collection and Explore's species guide.
- Opens on the region where the phone is, as Explore does now. The user can open another for that session. Without a location it opens the last known region and says so; it never picks one silently.
- A sighting counts only in the region where it was made.
- Extra discoveries are shown apart, without a number, and never change the total, the Essentials or the Icons.
- Species from regions without a catalogue stay in the user's history and are mentioned on the regions page.
- Captive animals do not count. Sightings without a species are not cards. Both remain visible among the outings with the reason.
- Search covers the open region and works offline.
- Works without a linked account: every species is still to find.

### Species

- `speciesDetailState` still combines the guide, earlier downloads and the user's sightings, and the page opens with what is stored.
- A species the user has found leads with **their** photo. A missing one leads with the silhouette. The licensed reference photo appears when asked for, or directly when coming from Nearby. This replaces the current order, which puts the reference photo first.
- Author and licence are shown with the reference photo and can be tapped.
- A species outside the guides gets the same page with less on it. Family, description, conservation and photo are added from iNaturalist when online and kept for 30 days. The guide's own facts always win.
- A failed download is one line with **Try again**.

### Outing, sighting, place, photos, timeline

- A sighting links to its species, place and outing, and to the public record on iNaturalist.
- The app never edits or deletes an observation.
- Community confirmation is a sentence with an icon, not a stamp.
- One place shows when the data was last updated and allows a retry. It replaces the current Observations list; still to be drawn.

### Map

- The map is MapLibre with the app's own local land shapes. It requests no map tiles.
- Photos are placed at the centre of a **0.1° cell**, about 10 km, never at the exact point. The small map on a sighting follows the same rule and says that the place is approximate.
- Hidden, approximate and user-hidden locations are three separate states in words. The user can still hide a sighting from the map.
- Regional progress leaves this map and moves to the regions page.
- The exact boundary file still decides which region a sighting belongs to. The simplified one is only for drawing.

### Nearby

- Asks for the location only when the user acts, for the first search.
- Uses the current region's guide, whatever region Collection has open.
- Species order is how often they were reported. The text says so and never calls it rarity.
- Reference photos need a reusable licence and show author and licence with the photo. Otherwise the silhouette is used. This replaces the "silhouettes by default" rule for Nearby only.
- Results are stored in `NearbyDiscoveryStore` under four rules, all of them necessary:
  - The stored location is **rounded to 0.01°**, about 1 km.
  - The automatic refresh **never asks for permission**.
  - It reads **one last-known location** and never turns on the GPS.
  - It runs **only if the user has searched before**.
- `NearbyCachePolicy` decides when to search again: 5 km of movement, a new month, another radius, or 7 days. If that fails, the previous results stay.

### Capture and celebration

- `CaptureScreen` is one step between the gallery and the official iNaturalist app. It opens the system file picker, shows the photos and whether they have date and location, and shares the original files. It stores nothing.
- Use `ACTION_OPEN_DOCUMENT`, never the Android photo picker, which removes the location.
- Without iNaturalist installed, offer to install it or open the website. Never write through the API.
- The celebration belongs to the app shell and can appear over any main screen. It has three forms: a summary of past sightings (once), one sighting, or several. It shows `Celebration`, which the repository derives from unseen news. Closing it marks exactly what was shown as seen.
- States: new, community confirmed, captive (no XP), not identified yet, no photo and large text.

### Profile, settings and account

- Profile owns rank, XP, awards, goal and statistics. Home shows only the emblem.
- An earned rank can be chosen as the user's title. This exists today and was not in the prototype; keep it.
- Settings holds theme, language, account, stored data, the privacy-safe report and deletion. Deleting asks for confirmation and removes only Wildlife's data from the phone.
- `AccountLinkScreen` asks for a username only.

## 8. Photography and attribution

Every reusable published image record must contain:

```text
provider + stable provider asset ID
direct thumbnail/detail URL
source page URL
creator / attribution when the provider publishes one (never fabricate it)
licence code + licence URL
taxon ID
matched taxon name + match rank; matched catalogue taxon ID only for exact species assignments
dimensions / MIME type / expected bytes
checksum where the published variant is frozen
selection evidence and content generation
```

The content-authoring refresh resolves reference photos in this order: reviewed Wikimedia Commons Featured/Quality image associated with the taxon, licensed iNaturalist taxon default, compatible research-grade iNaturalist observation photo, then no reference photo. It resolves PhyloPic into two independent frozen roles for every published taxon: species→genus for the specific role and family→order for the family role. It records each assignment's real matched name even when one provider image is reused by several catalogue taxa. It records selected direct variants and provenance in frozen inputs before the network-independent Android content build. All authored and stored licence codes use exactly `pdm`, `cc0`, `cc-by` or `cc-by-sa`; the licence URL carries the version. On the phone, Species Detail may ask iNaturalist for a missing photo of its one opened species, and accepts only CC0, CC BY and CC BY-SA with a named author. Grids never look for images.

Where each kind of image appears:

| Place | Image |
|---|---|
| Records, outings, sightings, map | The user's own photos |
| Collection, species the user has | The user's own photo |
| Collection, species still to find | Silhouette |
| Species page | As above; the reference photo on request |
| Nearby | Licensed reference photo with author and licence, otherwise the silhouette |

A sighting without a usable photo shows the licensed reference photo or the silhouette, and never presents it as the user's. Images are downloaded only when shown. One Coil loader keeps them in a 250 MB cache in Android's cache folder and identifies the app to every image host. Do not silently fall back to an unlicensed URL, an AI-generated animal or an unrelated generic animal image. Silhouettes, including the animals in the posters, need their author and licence in the credits.

User observation photos can represent observed cards subject to privacy and local caching rules. Reference catalogue photos and user photos are different sources and must remain distinguishable in data.

## 9. State model

Every product screen must design explicit states rather than treating them as exceptions:

```text
Loading
Content
Empty
Offline with cached content
Offline without cached content
Recoverable error
Unlinked account
Stale data
```

Every species card must support:

```text
Not observed
Observed, not research grade
Observed, research grade
Awaiting species-level identification
Image unavailable / silhouette
```

Rarity is not shown. See section 6.7.

Regional projections additionally support:

```text
Not in selected catalogue
In catalogue, not unlocked in this region
Unlocked in this region
Region assignment uncertain
Regional Essential
Regional Essential / Icon
```

Regional standing, conservation, observed state and verification are independent fields.

## 10. Navigation

One `Scaffold`, Navigation Compose and a bottom bar with **Records, Col·lecció, camera, A prop**. The app opens on Records.

| Destination | Owns |
|---|---|
| Records (`home`) | Memories, trips, recent additions, and the way into photos, places and outings |
| Col·lecció (`collection`) | Species by region, regions, Essentials and Icons |
| Camera | Opens `CaptureActivity` and returns to where the user was |
| A prop (`nearby`) | What has been seen around here |

Secondary pages: `outing`, `sighting`, `species`, `place`, `photos`, `map`, `timeline`, `regions`, `region`, `profile`, `awards`, `stats`, `goals`, `settings`. They have a back button and no bottom bar. Back returns to the same scroll position.

- Tabs keep their position and filters when switching.
- The rank emblem on the three tabs opens the profile. There is no profile tab.
- `explore` and `observations` disappear; their content is in Collection, Nearby and the outings.
- A number or control has one owner. Home may show a teaser that links to it.

## 11. Order of work

A proposal. Agree the plan before writing code. Each step ends with tests, screenshots in both themes and a review by the owner.

1. **Missing designs.** Draw the states in `style.md` §15 and settle the open points in §6.
2. **Foundation.** Fonts, tokens for both themes and three regions, posters, emblems, badges, controls and `SpeciesCard`, all with previews.
3. **Data.** Series, numbers, outings, places, note field, Catalan names, with unit tests.
4. **Collection and regions.** Replaces Collection and Explore's guide.
5. **Species.**
6. **Records, outings, sightings, places and map.**
7. **Nearby, then the new navigation bar.**
8. **Profile, statistics, awards and goal.**
9. **Capture, celebration, account and settings.** Delete everything left of the old look.

Localisation is part of every step: a converted screen has no text in code.

## 12. UI definition of done

A screen is complete only when:

- It uses `WildlifeTheme`, shared tokens and shared components.
- It has no invented biological, personal or progression data, and shows no rarity.
- Reference images have an approved source, author and licence, or a silhouette is used.
- Loading, empty, offline, error and unlinked states work.
- It has been checked in light and dark, at 360dp and 412dp, in Catalan and English, and with large text.
- It has been checked with a small and a large collection.
- System bars, 48dp targets, TalkBack labels, contrast and reduced motion are right.
- Shared components have previews.
- Unit tests pass, the debug APK builds, and it has been looked at on a real phone.

## 13. Not goals

- A pixel-perfect copy of the prototype.
- Generated wildlife images.
- Rewriting the data layer.
- Tablets, iOS or a server.
- A custom navigation or drawing engine.
- Colours or components that belong to one screen.

## 14. History of the previous look

These notes describe how the current app was built. Where they disagree with the sections above, the sections above are right.

- **Screens connected — December 2026:** every screen reads `WildlifeRepository.snapshot` and Coil loads every image. This replaces, in the notes below: background and full-region image downloads, `MediaPrefetchStatus`, runtime image repair, “Find another reference image”, bio-code verification, the stored XP ledger, Profile's quality-change list and manual refreshes between screens. Their code is deleted.
- **Gate 1 passed — 21 August 2026:** the product owner accepted the core field loop after one week of testing. Closed beta still measures reliability; implementation work may now proceed past feasibility.
- **Historical-status note:** the bullets below are implementation history. Where they conflict with the December 2026 status above, that status is right.
- **Complete:** shared `SpeciesGrid` reads the regional encounter-rarity field and achievement membership, which are independent of each other. Its shared Field Marks use encounter traces plus Essential and Icon stamps; rarity, standing and verification remain independent.

- **Complete:** Compose compiler/dependencies, dark Field Guide Classic theme, semantic colours, centralized typography/shapes/spacing, safe-edge scaffold, compact filter tabs, summary panel and reusable image-led species card.
- **Complete:** Collection migrated from programmatic Views to Compose and verified on device with the real 57-entry / 89-observation cache. It uses real user observation photographs, accessible microscope icons for research-grade observations, near-square 3-column cards with 2-column and 1-column large-font fallbacks, search and filters, and actionable unlinked/error plus explicit empty/filter-empty states. The oversized summary panel was removed in favour of compact truthful stats and stored/sync context; no completion percentage appears before the catalogue denominator is curated.
- **Complete:** Lora is bundled under the SIL Open Font License for display headings; sans-serif remains the compact UI/body face.
- **Complete:** Species Detail uses a shared local taxon cache and lazily refreshes public iNaturalist taxon metadata. It can show scientific/common names, group, family, Wikipedia summary and global IUCN status for observations outside the regional catalogue without OAuth. Cached content remains available offline and enrichment failures are non-blocking.
- **Complete:** Explore reads the selected installed regional catalogue with the shared Compose grid, offline/error states, regional search, observed/not-observed discovery filters and responsive taxonomic filters. The observed state is regional: sightings assigned to another region do not unlock the selected guide. Unobserved taxa remain silhouettes. Observed cards lead with the user's sighting and can fall back to an attributed stored reference.
- **Complete:** Species Detail is internally reachable from Collection and Explore and receives the originating current/browsed region explicitly. Its discovery state is resolved from observations assigned to that region and the screen shows encounter rarity and Essentials/Icons membership separately. It also provides an image-led identity, truthful local facts, compatible CC0/CC BY/CC BY-SA reference imagery with attribution, explicit missing-data states and links back to the corresponding iNaturalist records.
- **Superseded implementation:** the earlier device resolver searched PhyloPic by species, genus, family and order for Detail only. Schema v4 moves that policy to authoring and forbids its overlay result from changing a published catalogue projection. If an iNaturalist default photo is unusable, bounded missing-photo repair may still select an explicitly compatible alternative and records its direct source and recovery status.
- **Current catalogue scope:** Explore uses the bundled pilot catalogues for Mediterranean Europe, East Africa and the Caribbean. Their curated contents prioritise mammals, birds, reptiles, fish and amphibians; plants, fungi and invertebrates are outside this pilot scope.
- **Complete:** Shared Navigation Compose shell with Home, Collection, central Capture action, Explore and Profile. Home shows truthful local collection/catalogue/queue state; Profile exposes the existing account flow and permanent read-only boundary. Collection and Explore retain their screen/filter state when switching destinations.
- **Replaced — December 2026:** Capture with its own camera, drafts, submission questions and match confirmation gave way to sharing gallery photos, and celebration after sync (see Capture and celebration).
- **Complete:** Core sync no longer depends on a local or hosted Wildlife backend. Android directly reads public APIs through an on-device repository, stores observation/catalogue/taxon projections in SQLite and records confirmation XP in an idempotent local ledger. The existing regional catalogue is reused until an explicit refresh. Stored screens remain usable offline. A future social service is optional and outside this core data path.
- **Complete:** Species Detail separates curated reference media from personal sightings. Media pipeline v9 inspects eligible images across the linked article, uses a taxon-verified Wikidata scientific-name fallback, requires creator metadata for every reusable photo, paces and retries Wikimedia requests, and stores selected files outside Android's disposable cache while retaining attribution and repair URLs. Off-catalogue silhouette pipeline v3 stores raster files durably and does not let a broad or stale result replace a closer current match; published catalogue silhouettes use only schema-v4 assignments.
- **Complete:** Catalogue storage schema v8 journals refresh attempts independently from the last complete snapshot. Catalogue and taxon-detail replacement is one SQLite transaction, a failed/interrupted refresh leaves the stored guide readable, and Explore requires confirmation before a refresh. Provisional revision IDs hash the stable taxon denominator instead of the fetch date. App-owned reusable media has a 384 MiB ceiling, retains valid files across catalogue refreshes and removes only abandoned temporary downloads older than 24 hours. The curated release catalogue/media pack remains a launch-content deliverable rather than something generated silently on each device.
- **Complete:** Public JSON networking is routed through one injectable read-only client with per-service pacing, bounded 429/5xx and network retries, stable typed failures, shared URL encoding and identifying headers. iNaturalist, Wikimedia and PhyloPic retain separate biological/media parsing policies but no longer maintain separate connection machinery. Photo and silhouette lookup use the same typed resolution outcome, allowing a temporary earlier failure to preserve better stored media without being confused with a clean no-result. Reference-image display and durable downloads share one request identity. Explore and the Species Detail hero no longer overlay redundant “not observed” or “representative silhouette” text; exact/representative rank remains in accessibility and source credits.
- **Complete:** Media presentation distinguishes personal photos, attributed reference photos and exact/representative silhouettes in accessibility text. Explore cards recover in order from a personal photo to stored and remote attributed references before using a silhouette. Species Detail offers an explicit retry when reference media or enrichment fails. Collection, Explore and Species Detail include large-text previews; the shared grid reduces to one column at very large font scales, and compact collection statistics stack instead of clipping.
- **Complete:** Final lifecycle hardening commits catalogue refresh success in the same SQLite transaction as the replacement snapshot, serializes durable media writes against the shared storage ceiling, rejects invalid existing files, and distinguishes retryable transport failures from permanent failures. Only temporary failures preserve an earlier media result and leave its pipeline stage incomplete.
- **Field validation accepted for Gate 1:** real-world testing is sufficient for the product go decision. This does not replace the larger closed-beta reliability sample or permit ambiguous matches to auto-confirm.
- **Complete:** Account linking migrated from programmatic Views to standard themed Material 3 Compose. The Activity coordinates the existing public bio-code verification and immutable user-ID store while the reusable screen covers username entry, pending instructions, selectable/copyable code, external profile actions, loading/status feedback, expiry, verified and unlink-confirmation states. Start, pending and verified previews plus projection tests cover the state contract.
- **Complete:** Placeholder progression v0.1 centralizes enabled XP values and level thresholds, migrates existing ledger events without rewriting points, projects lifetime XP into a level, and adds a Profile surface with progress, recent reward sources and selectable earned titles. Rarity, badges and streaks remain disabled. Research Grade XP is enabled only through the idempotent lifecycle transition described below.
- **Complete:** Foreground observation lifecycle synchronization persists public quality changes, exposes last checked/stale/syncing/error/retry state. A previously known observation that first transitions to Research Grade records one `research_grade:<UUID>` event. The future background policy is per observation: new/Needs ID records remain eligible, Research Grade leaves routine refresh after one confirmation pass, manual and rare reconciliation remain available, and due records are batched rather than fetched one by one. Gate 1 now permits implementing conservative WorkManager batching after the observation-management slice.
- **Complete:** Explore discovery/map foundation adds an explicit one-shot Near me query. My Map is a field atlas with 24 dissolved display regions, restrained completion fills, owner-supplied Essential/Icon marks, selectable regional status and an accessible legend. The regional-progress and privacy-safe coarse observation layers toggle independently. The local atlas works without external map tiles; accurate assignment continues to use the separate full-resolution versioned boundary asset. Linked, empty/unavailable-location, area-list and content states are represented. A local map-visibility override is stored separately from the replaceable iNaturalist cache, so users can exclude or restore individual observations without changing iNaturalist; obscured, unavailable and user-hidden states remain distinct in the projection and UI.
- **Complete — destination ownership revision, 26 August 2026:** Collection now owns the user's all-regions recorded Species, the Observations ledger and My Map. The former regional Collection header/checklist moved to Explore's Species guide, which retains the independent browsed-guide selector, missing silhouettes, completion, rarity and standing. Explore now contains only Species guide and Near me. Home's map and general-observation links select the corresponding Collection section; focused species observation entry remains available. Collection keeps regional rarity/standing off its all-regions species projection because those claims require a selected regional context.
- **Complete:** Profile exposes a retained-data inventory and privacy-safe test report using aggregate counts only. The report contract excludes login/user ID, coordinates, species labels, URLs and local paths. Confirmed local deletion clears Wildlife’s account preferences, handoff state/private capture files, observation/progression/map databases, catalogue/reference media and temporary cache, then reloads all shell projections. It does not call an iNaturalist write or deletion path. Structured user-data export remains a later privacy deliverable.
