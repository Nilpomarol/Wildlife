# Wildlife — Regional Catalogue Contract

**Status:** Adopted product and data contract
**Date:** 21 August 2026
**Content-pipeline amendment:** 24 August 2026
**Authority:** [`Wildlife_prd.md`](Wildlife_prd.md) remains the product authority. This document defines the regional catalogue system and its authoring inputs.

## 1. Scope decision

Wildlife is moving from one Catalonia-only catalogue to a versioned system of **24 world regions**. The runtime and authoring formats must support adding, splitting or retiring regions without a bespoke application migration.

The region names and country/area groupings below come from the owner-supplied workbook `DOC-20260817-WA0009.xlsm`, sheet `Regions`, cells `A1:D25`. The workbook's `Animals` sheet is explicitly **not** an approved catalogue, Essentials list or Icons list and must not be imported.

The workbook is the product input for the regional grouping, not a runtime asset. Runtime identifiers, ISO country membership and polygons are produced by the catalogue toolchain and reviewed in version control.

## 2. Adopted regions

| ID | Stable key | Region | Country / area grouping supplied by the owner |
|---:|---|---|---|
| 1 | `mediterranean_europe` | Mediterranean Europe | Spain, Portugal, Italy, Greece, Croatia, Albania, Montenegro, Malta, Cyprus |
| 2 | `temperate_europe` | Temperate Europe | France, Germany, Belgium, Netherlands, United Kingdom, Ireland, Switzerland, Austria, Czechia, Poland and related countries |
| 3 | `boreal_europe` | Boreal Europe | Norway, Sweden, Finland, Iceland |
| 4 | `eastern_europe_steppe` | Eastern Europe / Steppe | Romania, Bulgaria, Moldova, Ukraine, Belarus |
| 5 | `siberia_boreal_asia` | Siberia and Boreal Asia | Russia, Mongolia |
| 6 | `maghreb_sahara` | Maghreb and Sahara | Morocco, Algeria, Tunisia, Libya, Egypt, Mauritania |
| 7 | `sahel` | Sahel | Senegal, Mali, Burkina Faso, Niger, Chad, Sudan and related areas |
| 8 | `west_central_tropical_africa` | West / Central Tropical Africa | Guinea to Nigeria, Cameroon, Gabon, Congo, Democratic Republic of the Congo and related areas |
| 9 | `east_africa` | East Africa | Ethiopia, Kenya, Uganda, Tanzania, Rwanda, Burundi, South Sudan |
| 10 | `southern_africa` | Southern Africa | Angola, Zambia, Zimbabwe, Botswana, Namibia, South Africa, Mozambique, Malawi |
| 11 | `madagascar_west_indian_ocean` | Madagascar and Western Indian Ocean | Madagascar, Comoros, Mauritius, Seychelles |
| 12 | `middle_east_arabia` | Middle East and Arabia | Turkey, Syria, Iraq, Israel, Jordan, Saudi Arabia, Oman, Yemen, United Arab Emirates and related areas |
| 13 | `central_asia` | Central Asia | Iran, Afghanistan, Kazakhstan, Uzbekistan, Turkmenistan, Kyrgyzstan, Tajikistan |
| 14 | `indian_subcontinent` | Indian Subcontinent | India, Pakistan, Nepal, Bhutan, Bangladesh, Sri Lanka |
| 15 | `temperate_east_asia` | Temperate East Asia | China, North Korea, South Korea, Japan |
| 16 | `mainland_southeast_asia` | Mainland Southeast Asia | Myanmar, Thailand, Laos, Cambodia, Vietnam, Malaysia, Brunei, Singapore |
| 17 | `insular_southeast_asia` | Insular Southeast Asia | Indonesia, Philippines, Timor-Leste |
| 18 | `australasia` | Australasia | Australia, Papua New Guinea |
| 19 | `new_zealand_pacific` | New Zealand and Pacific | New Zealand and Pacific island states |
| 20 | `temperate_boreal_north_america` | Temperate / Boreal North America | Canada, United States |
| 21 | `mesoamerica` | Mesoamerica | Mexico, Guatemala, Belize, Honduras, El Salvador, Nicaragua, Costa Rica, Panama |
| 22 | `caribbean` | Caribbean | Cuba, Jamaica, Haiti, Dominican Republic, Bahamas and the Antilles |
| 23 | `tropical_north_south_america_amazon` | Tropical Northern South America / Amazon | Brazil, Colombia, Venezuela, Ecuador, Peru, Guyana, Suriname |
| 24 | `andes_southern_south_america` | Andes and Southern South America | Bolivia, Argentina, Chile, Paraguay, Uruguay |

The English names are working localisation copy. Stable keys never change when display copy is translated or refined.

## 3. Boundary completion required

The supplied groupings use phrases such as “related countries”, omit some countries and territories, and do not define offshore coverage. They therefore cannot be used directly for deterministic observation assignment.

Before the 24-region catalogue is frozen, the authoring source must contain:

- every supported sovereign state and relevant territory exactly once;
- explicit handling for transcontinental countries;
- local, versioned land polygons;
- explicit marine polygons or an explicit rule that offshore observations remain unassigned;
- no runtime use of vague labels such as “related areas”;
- a documented policy for Antarctica and other uncovered locations.

### Approved territory index — 21 August 2026

The owner approved the completed Natural Earth Admin 0 Map Units v5.1.1 review worksheet.
`country_territory_assignments.yaml` therefore contains both a 226-entry ISO review index and
298 source-map-unit assignments, including dependent territories and source geometry pieces that
do not have an ISO code. The 11 non-progressing entries are deliberately represented as either
`marine_worldwide` or `unsupported_for_regional_progression`; they are not assigned to one of
the 24 land regions. This establishes the region decision, but it does not by itself substitute
the required local, versioned geometry for runtime point-in-polygon assignment.

### Region of an observation — revised 24 December 2026

The region is that of the country iNaturalist publishes for the observation. This replaces the local
polygons, offshore buffers and `region_uncertain` result, because iNaturalist hides the exact
position of threatened species but still publishes their country. Under the previous rule most Icons
could never be recorded. Existing screens keep the previous behaviour until rebuild step 4.

`tools/generate_inaturalist_ids.py` joins iNaturalist's country IDs to the approved territory index
above and writes `inaturalist-ids.json`. It also lists the other identifiers of guide species that iNaturalist has renamed.
Run it again when the territory index or the guide species change.

### Approved marine and uncovered-location policy — 21 August 2026

Marine observations are retained rather than discarded. One counts toward a land region when
iNaturalist places it in a country, which includes many coastal waters. Otherwise it has no region:
it stays in the collection and earns standard XP, but no regional progress. The same applies to
Antarctica, other uncovered land and observations whose location is private.

For v1's single-country transcontinental policy, Turkey belongs to Middle East and Arabia,
Russia to Siberia and Boreal Asia, Egypt to Maghreb and Sahara, and Kazakhstan to Central Asia.
The policy is versioned so a future reviewed geographic split can preserve historical assignment
and ledger context.

## 4. Catalogue data model

Global taxon identity and regional membership are separate:

```text
Taxon
  taxon_id, rank, accepted taxon ID, scientific name, localised common names,
  taxonomy and source revision

TaxonDescription / TaxonConservation
  taxon_id, locale/status, sourced value, source URL, text attribution/licence where applicable,
  retrieval revision/date

TaxonChange
  previous taxon ID, accepted taxon ID, change type, source revision

MediaAsset / MediaVariant
  global asset ID, taxon ID, provider asset ID, media type, direct thumbnail/detail URLs,
  source page, creator, licence, dimensions, checksum, assessment and taxonomic match rank

Region
  region_key, localised names, polygon version, display order

CatalogueVersion
  region_key, catalogue_version, season/year, frozen_at, content rules version

RegionalTaxon
  region_key, catalogue_version, taxon_id, encounter_rarity,
  seasonality, sort order, inclusion/override provenance, series, album number

Series
  series_key, display order, animal group, localised names

RegionalAchievement
  region_key, catalogue_version, achievement_key, type, ordered taxon IDs
```

Taxon details and reusable media are deduplicated globally. A species may belong to several regional catalogues, but one observation unlocks only the region containing that observation. Published biological content is immutable for one content generation; user data lives outside the generated catalogue database.

At runtime `data/Catalogue.kt` is the only reader of this database. The guides ship inside the app
and change only with an app update, so there is nothing to install, repair or roll back.

## 5. Catalogue content policy

Catalogues focus on wildlife a normal user can intentionally encounter and photograph:

- mammals, birds, reptiles and amphibians;
- conspicuous, photographable fish selected through an allowlist;
- butterflies, odonates and a restrained set of distinctive invertebrates;
- occasional difficult species when they provide genuine regional collection value.

Routine vagrants, accidental records, taxa normally impossible to identify photographically and exhaustive invertebrate coverage are excluded. Inclusion is curated; raw iNaturalist reporting frequency never becomes the catalogue automatically.

Each published catalogue snapshot is frozen and versioned. The authoring sources remain deliberately editable: membership, rarity, 10 Essentials and 5 Icons may be revised, then promoted as a new version. Updates may change projected completion but never remove historical XP or an already-earned achievement.

## 6. Encounter rarity and regional standing

Wildlife uses two independent dimensions:

1. **Encounter rarity:** `common`, `uncommon`, `rare`, `very_rare`. This estimates how difficult the species is to encounter and photograph in that region, using a versioned regional evidence snapshot plus review.
2. **Regional standing:** membership of the region's Essentials or Icons checklist (§7). Standing is a manually curated game designation for the animals that introduce or define the region. It is not a claim of scarcity, threat or verification quality.

This permits truthful combinations such as:

```text
African elephant — Common · Regional Icon
Common warthog — Common
```

A separate `prestige` field once carried a `legendary` value alongside these. It marked
exactly the five species already on each region's Icons checklist — the checklist importer
required it — so the field was removed rather than kept as a second spelling of Icon
membership. Nothing that read it lost information.

### Broad draft catalogue entries

Broad pilot catalogues may contain an `unknown` encounter-rarity state while editorial
review is pending. This means only that Wildlife has not curated an encounter tier; it must
not be displayed as Common or used for a rarity reward. Regional Essentials and Icons retain
their reviewed rarity. A later frozen catalogue version replaces the draft state without
changing historical progression.

Standing is regional: the same taxon may be an Icon in one catalogue and carry no standing in another.

## 7. Regional achievements

Every frozen regional catalogue defines:

- **Regional Essentials:** 10 manually curated, reasonably attainable species that introduce the region.
- **Regional Icons:** 5 manually curated species that express the region's wildlife identity and may be substantially harder to complete. This is the app's highest standing, and carries a per-species discovery bonus as well as a completion award.

The two sets are curated independently from raw frequency. A taxon should not appear in both sets for the same catalogue unless a reviewed exception explains why.

Achievement identity includes region, catalogue version and type. Once awarded, an achievement remains in history even if a later catalogue version changes its checklist.

## 8. Current region and browsing

- Location is sampled after permission has been granted; it is never monitored continuously.
- A unique supported polygon match sets the current region. The user cannot manually override it.
- A single last-known fix is labelled as such. Unsupported, ambiguous or absent fixes remain unavailable and never fall back silently to the first catalogue.
- Explore remembers a separate browsed catalogue. This does not change current-region progress.
- Names, taxonomy, achievement definitions, rarity, seasonality, available sourced summaries/conservation snapshots and media manifests are local for every published catalogue. Missing description/conservation renders unavailable.
- Direct thumbnail/detail URLs are selected and validated during content authoring. They remain primary. Species Detail alone may repair a missing photo or taxon-specific silhouette for its opened taxon; the answer is kept for 30 days without modifying the published catalogue.
- Broad-group silhouettes are bundled and the most specific reusable silhouettes available are curated incrementally. Images are downloaded only when shown. Reference photos are used on detail pages, not as catalogue-grid substitutes.

## 9. Authoring contract

The future developer toolchain uses reviewable source files rather than Android source-code edits:

```text
catalogues/
  regions.yaml
  boundaries/
  taxa.yaml
  taxon_descriptions.yaml
  taxon_conservation.yaml
  taxon_changes.yaml
  regions/<region_key>/catalogue.yaml
  regions/<region_key>/overrides.yaml
  regions/<region_key>/album_numbers.yaml
  candidate_exclusions.yaml
  series.yaml
  achievements.yaml
  media_manifest.yaml
```

The networked authoring refresh and offline generator are separate commands. Source refresh resolves approved biological fields and media provider identities/direct variants into frozen reviewable inputs. The normal Android/Gradle build performs no network request. The generator produces one deduplicated deterministic SQLite content generation for all published regions, boundary assets, localisation checks, media/provenance manifests and a human-readable diff. Validation fails when:

- a region key, catalogue version or taxon ID is invalid;
- a country/territory has zero or multiple region assignments;
- an Essentials or Icons list has the wrong size;
- a listed achievement taxon is not in the regional catalogue;
- an unexplained taxon appears in both regional checklists;
- rarity or override provenance is missing;
- reusable media lacks creator, source and compatible licence metadata;
- a media URL is temporary, non-HTTPS, on an unapproved host or not a decodable declared image;
- an Essentials/Icon taxon lacks an approved photo or explicit reviewed waiver;
- a taxon change is cyclic or points outside the published global taxon set;
- an album number is repeated, missing, changed or reused;
- a species leaves a catalogue without being listed in `candidate_exclusions.yaml`;
- identical frozen inputs produce a different logical output.

The runtime content/cache, prefetch, migration and 25-region scale contract is defined in [`species_content_pipeline_plan.md`](species_content_pipeline_plan.md). A later twenty-fifth region must be addable through content rows and media manifests without an Android schema migration.

## 10. Pilot strategy

The engine targets all 24 regions, but the pipeline is proven with three contrasting pilots before bulk curation:

1. Mediterranean Europe — migration path from the current Catalonia prototype.
2. East Africa — validates common-but-iconic species and large iconic fauna.
3. Caribbean — validates island/territory boundaries and media packaging with a more manageable
   first curation scope than Insular Southeast Asia.

Pilot choice may change without changing the architecture. Scaling the remaining catalogues begins only after deterministic generation, assignment tests, catalogue diffs, direct-media validation, bounded cache behavior and the production-schema/insertion 25-region runtime gate are trustworthy.

### Pilot content status — 24 August 2026

Mediterranean Europe, East Africa and the Caribbean currently have editable broad draft
catalogues plus ten Essentials and five Icons each. Those lists are owner-directed working
versions, not final biological or balance claims. They remain draft until an approved revision is
promoted individually; the audit currently reports that no region is frozen.

### Temperate Europe draft — 29 December 2026

The bundled draft contains 461 species, 10 Essentials and 5 Icons. Its
[iNaturalist evidence snapshot](../catalogues/review/catalogue_pipeline/temperate_europe-candidates.json)
covers the 20 country-level places assigned to Temperate Europe in the app. Candidate counts
support membership review. The review added 42 species to cover familiar omissions and habitats
such as reedbeds, uplands, rivers and Atlantic waters. The guide still uses a fish allowlist
and excludes domestic animals and selected captive-origin records.

The Essentials list uses Mallard, European Common Frog and Viviparous Lizard in place of
Brown Trout, European Toad and Common Wall Lizard. All three former Essentials stay in the guide.
The Icons remain Eurasian Lynx, Wisent, Alpine Ibex, Atlantic Puffin and White-tailed Eagle.

The [rarity review](../catalogues/review/catalogue_pipeline/temperate_europe-rarity-review.csv)
records the observer-based tier and editorial decision for each species. Its
[evidence snapshot](../catalogues/review/catalogue_pipeline/temperate_europe-rarity-evidence.json)
uses a pool of 478,973 regional observers. The provisional thresholds are 6,097 for common,
2,032 for uncommon and 610 for rare. Counts below 10 remain unknown. Evidence that may mix living
encounters with landed fish, strandings or feral animals can also leave a tier unknown.

### Southern Africa draft

The bundled draft contains 536 species, 10 Essentials and 5 Icons. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/southern_africa-candidates.json)
covers 11 iNaturalist places assigned to Southern Africa. A
[focused snapshot](../catalogues/review/catalogue_pipeline/southern_africa-focused-candidates.json)
helped include birds from Saint Helena and fish from Malawi. The guide includes ten cartilaginous
fish, including sharks and rays.

The Essentials span mammals, birds, a reptile and an amphibian. The five Icons are African
Penguin, Blue Crane, Meerkat, Black Rhinoceros and Southern Right Whale. The
[rarity review](../catalogues/review/catalogue_pipeline/southern_africa-rarity-review.csv)
records regional observer totals, suggested tiers and editorial decisions.
Its [evidence snapshot](../catalogues/review/catalogue_pipeline/southern_africa-rarity-evidence.json)
uses a pool of 49,047 regional observers. The provisional thresholds are 624 for common, 208 for
uncommon and 62 for rare. Five fish that are often reported as catches, and three introduced
mammals, stay unknown so that they earn no rarity bonus.

### Temperate / Boreal North America draft

The guide contains 555 species across 109 mammals, 263 birds, 75 reptiles, 61 amphibians
and 47 fish, including 10 sharks and rays. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/temperate_boreal_north_america-candidates.json)
covers Canada, the United States, Greenland, Bermuda, and Saint Pierre and Miquelon.
The [focused snapshot](../catalogues/review/catalogue_pipeline/temperate_boreal_north_america-focused-candidates.json)
supported 24 additions, including Arctic Hare, Rock Ptarmigan, Bermuda Petrel and Boreal
Chickadee. Fish use a curated allowlist. The draft excludes domestic animals and selected
introduced or feral taxa.

The 10 Essentials include American Beaver, American Robin, Western Fence Lizard, Common
Snapping Turtle and Wood Frog. The five Icons are American Bison, Bald Eagle, Polar Bear,
American Alligator and Sea Otter. All 15 checklist species have licence-verified
reference photographs.

The [rarity evidence](../catalogues/review/catalogue_pipeline/temperate_boreal_north_america-rarity-evidence.json)
counts 1,680,978 regional observers, with thresholds of 21,399 for Common, 7,133 for
Uncommon and 2,140 for Rare. The
[review](../catalogues/review/catalogue_pipeline/temperate_boreal_north_america-rarity-review.csv)
records a provisional tier for 520 species. The other 35 stay unknown where evidence is
sparse or may include landed catches, strandings or human-associated records of introduced species.

### Temperate East Asia draft

The bundled draft contains 550 species across 105 mammals, 245 birds, 76 reptiles, 57 amphibians
and 67 fish, including 11 sharks and rays. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/temperate_east_asia-candidates.json)
covers the 7 iNaturalist places assigned to Temperate East Asia: Japan, South Korea, China,
Hong Kong, Taiwan, North Korea and Macao. Editorial review added 60 flagship and regional
species across mainland China, Japan, Korea and surrounding waters, and excluded 34 domestic
and introduced or invasive non-native taxa.

The 10 Essentials span mammals, birds, a reptile and an amphibian: Sika Deer, Pallas' Squirrel,
Eurasian Tree Sparrow, Eastern Spot-billed Duck, Mandarin Duck, Oriental Magpie, Light-vented
Bulbul, Daurian Redstart, Japanese Grass Lizard and Black-spotted Frog. The five Icons are Giant
Panda, Japanese Macaque, Red-crowned Crane, Steller's Sea-Eagle and Japanese Giant Salamander.

The [rarity evidence](../catalogues/review/catalogue_pipeline/temperate_east_asia-rarity-evidence.json)
uses a pool of 121,342 regional observers, with provisional thresholds of 1,545 for Common,
515 for Uncommon and 154 for Rare. The
[review](../catalogues/review/catalogue_pipeline/temperate_east_asia-rarity-review.csv)
records a provisional tier for 536 species. Giant Panda stays unknown because fewer than 10
verifiable wild non-captive observers were recorded, and 13 fish and elasmobranchs whose reports
frequently mix ornamental, angling or market catches also stay unknown so that they earn no
rarity bonus.

### Boreal Europe draft

The guide contains 348 species across 65 mammals, 221 birds, 7 reptiles, 14 amphibians
and 41 fish, including 6 sharks and rays. The
[iNaturalist candidate snapshot](../catalogues/review/catalogue_pipeline/boreal_europe-candidates.json)
covers Norway, Sweden, Finland, Iceland, Estonia, Åland, the Faroe Islands, and Svalbard
and Jan Mayen. Membership includes Arctic, North Atlantic and Baltic representatives
such as Ivory Gull, Siberian Tit and Walrus. Fish use a reviewed allowlist. Domestic,
introduced and exceptional out-of-range candidates are documented in the regional exclusions.

The 10 Essentials span forest, freshwater and coastal encounters. The five Icons are
Moose, Atlantic Puffin, White-tailed Eagle, Arctic Fox and Polar Bear. Polar Bear
represents the [Svalbard Arctic fauna](https://npolar.no/en/themes/fauna-svalbard/).
All 15 checklist species have licence-verified photographs.

The [rarity evidence](../catalogues/review/catalogue_pipeline/boreal_europe-rarity-evidence.json)
uses 52,787 regional observers, with thresholds of 672 for Common, 224 for Uncommon and 67
for Rare. The [review](../catalogues/review/catalogue_pipeline/boreal_europe-rarity-review.csv)
assigns provisional levels to 320 species. The other 28 stay unknown where evidence is sparse
or aggregate counts can include landed catches, strandings or managed reindeer. The Arctic Fox
and Polar Bear levels account for how concentrated encounters are within the region.

The [regional sources](../catalogues/regions/boreal_europe/) hold the catalogue and its
album numbers. The app bundles the draft with the owner-supplied [poster layers](../app/src/main/assets/landscapes/boreal_europe/)
and [regional palette](style.md#32-page-colours-one-set-per-region).

### Eastern Europe / Steppe draft

The guide contains 560 species across 105 mammals, 285 birds, 44 reptiles, 30 amphibians,
92 ray-finned fish and 4 sharks and rays. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/eastern_europe_steppe-candidates.json)
covers the seven iNaturalist places assigned to Eastern Europe / Steppe: Belarus, Bulgaria,
Kosovo, Moldova, Romania, Serbia and Ukraine. A
[focused country snapshot](../catalogues/review/catalogue_pipeline/eastern_europe_steppe-focused-candidates.json)
across Belarus, Bulgaria, Kosovo, Moldova, Romania and Serbia balances Carpathian, Balkan
upland, Danubian and Polesie fauna against Ukraine's observer volume. Fish use a curated
allowlist spanning the Danube, Dniester and Dnieper basins and the Black Sea coast, and 73
domestic, synanthropic, introduced or accidental out-of-range candidates are documented in
the regional exclusions.

The 10 Essentials span mammals, birds, a reptile and an amphibian: Northern White-breasted
Hedgehog, Brown Hare, Eurasian Beaver, White Stork, Great Egret, Western Marsh Harrier,
Red-backed Shrike, Corn Bunting, European Pond Turtle and European Fire-bellied Toad. The
five Icons are Wisent, Brown Bear, Bobak Marmot, Dalmatian Pelican and Great Bustard. All
15 checklist species carry verified Catalan names and licence-verified reference photographs.

The [rarity evidence](../catalogues/review/catalogue_pipeline/eastern_europe_steppe-rarity-evidence.json)
uses a pool of 26,296 regional observers, with provisional thresholds of 335 for Common,
112 for Uncommon and 33 for Rare. The
[review](../catalogues/review/catalogue_pipeline/eastern_europe_steppe-rarity-review.csv)
assigns provisional levels to 451 species. The other 109 stay unknown where fewer than 10
verifiable non-captive, non-sign observers were recorded or where observer totals may mix
feral pigeons, Black Sea cetacean strandings or landed commercial and angling fish catches.

The [regional sources](../catalogues/regions/eastern_europe_steppe/) hold the catalogue and
its album numbers. The app bundles the draft with the owner-supplied
[poster layers](../app/src/main/assets/landscapes/eastern_europe_steppe/) and
[regional palette](style.md#32-page-colours-one-set-per-region).

### Siberia and Boreal Asia draft

The guide contains 549 species across 119 mammals, 269 birds, 51 reptiles, 29 amphibians
and 81 fish, including 9 sharks and rays. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/siberia_boreal_asia-candidates.json)
covers Russia and Mongolia, and the
[focused snapshot](../catalogues/review/catalogue_pipeline/siberia_boreal_asia-focused-candidates.json)
covers Mongolia and 11 Asian Russian sub-regions across Siberia, Lake Baikal, the Altai,
Yakutia, the Amur-Primorye basin, Sakhalin, Kamchatka and Chukotka so eastern taiga,
Arctic and steppe fauna are balanced against western observer volume. Fish use a reviewed
allowlist, and 32 domestic, introduced or exceptional vagrant candidates are documented in
the regional exclusions.

The 10 Essentials span mammals, birds, a reptile and an amphibian: Eurasian Red Squirrel,
Siberian Chipmunk, Eastern Roe Deer, Mountain Hare, Great Spotted Woodpecker, Eurasian
Bullfinch, Bohemian Waxwing, Whooper Swan, Viviparous Lizard and Moor Frog. The five Icons
are Baikal Seal, Tiger, Snow Leopard, Sable and Steller's Sea-Eagle. All 15 checklist
species have licence-verified reference photographs.

The [rarity evidence](../catalogues/review/catalogue_pipeline/siberia_boreal_asia-rarity-evidence.json)
uses a pool of 38,765 regional observers, with provisional thresholds of 493 for Common,
164 for Uncommon and 49 for Rare. The
[review](../catalogues/review/catalogue_pipeline/siberia_boreal_asia-rarity-review.csv)
assigns provisional levels to 492 species. The other 57 stay unknown where fewer than 10
verifiable non-captive, non-sign observers were recorded, where reports frequently mix
landed commercial or angling catches, or where aggregate counts mix free-ranging managed
reindeer herds with wild tundra and taiga populations.

The [regional sources](../catalogues/regions/siberia_boreal_asia/) hold the catalogue and
its album numbers. The app bundles the draft with the owner-supplied
[poster layers](../app/src/main/assets/landscapes/siberia_boreal_asia/) and
[regional palette](style.md#32-page-colours-one-set-per-region).

### Maghreb and Sahara draft

The 488-species draft includes 72 mammals, 230 birds, 101 reptiles, 21 amphibians,
51 ray-finned fish and 13 sharks and rays. The
[regional snapshot](../catalogues/review/catalogue_pipeline/maghreb_sahara-candidates.json)
covers Algeria, Cape Verde, Egypt, Libya, Mauritania, Morocco, Tunisia and Western Sahara.
Thirty [focused queries](../catalogues/review/catalogue_pipeline/maghreb_sahara-focused-candidates.json)
support additions such as Cape Verde Shearwater, Egyptian Tortoise and Blackchin Guitarfish.
The fish allowlist covers Red Sea reefs, the eastern Atlantic and Cape Verde, the
Mediterranean, and freshwater species. Domestic animals and selected introduced taxa
are excluded. Addax and Scimitar-horned Oryx were left out while regional records
cannot be distinguished reliably from fenced reintroductions.
[IUCN Addax reintroduction account](https://www.iucn-ctsg.org/publication/reintroduction-of-addax-to-djebil-national-park-tunisia/)

The 10 Essentials are Barbary Ground Squirrel, North African Hedgehog,
House Bunting, Laughing Dove, Common Bulbul, Common Hoopoe, Cape Verde Sparrow,
Bosc's Fringe-toed Lizard, Sahara Frog and Red Sea Anemonefish. The five Icons are
Barbary Macaque, Fennec Fox, Northern Bald Ibis, Desert Horned Viper and Dugong.
The checklists cover island, desert, inland and reef encounters.
All 15 checklist species have licence-verified reference photographs. The draft
has attributed reference photographs for 457 species and provides silhouettes
for species without a reference photograph.

The [rarity evidence](../catalogues/review/catalogue_pipeline/maghreb_sahara-rarity-evidence.json)
uses a pool of 13,386 regional observers. The provisional thresholds are 170 for Common,
57 for Uncommon and 17 for Rare. The
[review](../catalogues/review/catalogue_pipeline/maghreb_sahara-rarity-review.csv)
assigns tiers to 436 species. The other 52 stay unknown because the observer pool is
small or the records can include catches, strandings, or feral or managed animals.

The app uses the owner-supplied [poster layers](../app/src/main/assets/landscapes/maghreb_sahara/)
and [regional palette](style.md#32-page-colours-one-set-per-region).

### Sahel draft

The [regional sources](../catalogues/regions/sahel/) contain 415 species across
59 mammals, 227 birds, 57 reptiles, 40 ray-finned fish, 8 sharks and rays, and 24
amphibians. The [regional snapshot](../catalogues/review/catalogue_pipeline/sahel-candidates.json)
contains 986 iNaturalist candidates across Burkina Faso, Chad, The Gambia, Mali, Niger,
Senegal and Sudan. The 38 queries in the
[country-level snapshot](../catalogues/review/catalogue_pipeline/sahel-focused-candidates.json)
surface 212 distinct taxa outside the initial shortlist, with local fish counts for
reviewing the aquatic selection.

The draft excludes domestic species and sets aside Southern Giraffe, Plains Zebra and
Impala pending review of introduced or managed populations. The fish allowlist covers
inland waters, the Atlantic coast and estuaries, and Sudan's Red Sea coast. The draft
includes Blue Nile Patas Monkey, Arabian Bustard, African Arowana and Senegal Bichir.
[FishBase basin records for Senegal Bichir](https://www.fishbase.se/Fieldguide/FieldGuideSummary.php?c_code=566&genusname=Polypterus&speciesname=senegalus)

The Essentials are Green Monkey, Striped Ground Squirrel, Village Weaver, Red-billed
Firefinch, Abyssinian Roller, Pied Kingfisher, Rainbow Agama, Nile Monitor, Egyptian
Toad and Atlantic Mudskipper. The Icons are Red-fronted Gazelle, Scimitar-horned Oryx,
Black Crowned Crane, West African Crocodile and African Spurred Tortoise. Fourteen
checklist species have licensed direct photos. Red-fronted Gazelle uses the silhouette
fallback under a media waiver. In all, 369 species have attributed reference photographs.

The [rarity evidence](../catalogues/review/catalogue_pipeline/sahel-rarity-evidence.json)
uses a pool of 2,341 regional observers and provisional thresholds of 30 for Common
and 11 for Uncommon and Rare. The
[review](../catalogues/review/catalogue_pipeline/sahel-rarity-review.csv) assigns tiers
to 313 species. The other 102 stay unknown where counts are low or may include
catches, strandings, managed populations or indirect evidence. Scimitar-horned Oryx
uses the Chad records only. The three eligible observers are below the ten-observer
minimum. [Convention on Migratory Species reintroduction report](https://www.cms.int/sites/default/files/document/cms_cop14_inf.29.2.1_SSMF%20AP_e_0.pdf#page=44)

The app bundles the draft with the owner-supplied [poster layers](../app/src/main/assets/landscapes/sahel/)
and [regional palette](style.md#32-page-colours-one-set-per-region).

### West / Central Tropical Africa draft

The [regional sources](../catalogues/regions/west_central_tropical_africa/) contain 549
species across 135 mammals, 262 birds, 75 reptiles, 53 amphibians, 20 ray-finned fish
and 4 sharks and rays. The
[regional candidate snapshot](../catalogues/review/catalogue_pipeline/west_central_tropical_africa-candidates.json)
covers the 16 iNaturalist places assigned to West / Central Tropical Africa: Benin,
Cameroon, Central African Republic, Côte d'Ivoire, Democratic Republic of the Congo,
Equatorial Guinea, Gabon, Ghana, Guinea, Guinea-Bissau, Liberia, Nigeria, Republic of
Congo, São Tomé and Príncipe, Sierra Leone and Togo. A 23-query
[sub-regional snapshot](../catalogues/review/catalogue_pipeline/west_central_tropical_africa-focused-candidates.json)
across Upper Guinea, the Guinean Coast and Dahomey Gap, Nigeria and the Cameroon
Highlands, Lower Guinea, the Congo Basin, and São Tomé and Príncipe balances localized
rainforest, highland and Gulf of Guinea island endemics (such as Okapi, Bonobo, Pygmy
Hippopotamus, Drill, Bongo, Jentink's Duiker, Congo Peafowl, Bannerman's Turaco,
Grey-necked Rockfowl, Sabre-toothed Frog, Hairy Frog and São Tomé island endemics).

Aquatic coverage uses a restrained allowlist of 20 ray-finned fish and 4 sharks and rays
spanning mangrove mudflats, forest rivers and Gulf of Guinea reefs (including Atlantic
Mudskipper, Elephantnose Fish, Freshwater Butterflyfish, Congo Tetra, Ornate Bichir,
Monrovia Doctorfish, West African Seahorse and Thorny Freshwater Stingray) while leaving
out commercial croaker, threadfin and shad landings. Domestic animals, human-associated
rats and mice, introduced urban or port colonists, out-of-range Saharan records, and
fenced non-native game-reserve ungulates (such as Blue Wildebeest in Togo and mixed
Plains Zebra ranch records) are documented in `candidate_exclusions.yaml`.

The 10 Essentials span mammals, birds, a reptile and an amphibian: Straw-coloured Fruit
Bat, Putty-nosed Monkey, Red-legged Sun Squirrel, Great Blue Turaco, Palm-nut Vulture,
Woodland Kingfisher, Piping Hornbill, African Jacana, Dwarf Crocodile and Crowned
Bullfrog. The five Icons are Western Gorilla, Okapi, Pygmy Hippopotamus, Mandrill and
Grey Parrot. All 15 checklist species have licence-verified reference photographs with
no media waivers.

The [rarity evidence](../catalogues/review/catalogue_pipeline/west_central_tropical_africa-rarity-evidence.json)
uses a pool of 6,813 regional observers, with provisional thresholds of 87 for Common,
29 for Uncommon and 11 for Rare. The
[review](../catalogues/review/catalogue_pipeline/west_central_tropical_africa-rarity-review.csv)
assigns provisional levels to 506 species. The other 43 stay unknown where fewer than 10
verifiable non-captive, non-sign observers were recorded (including Okapi and Pygmy
Hippopotamus) or where observer totals may mix fishery landings or coastal strandings.
Western Gorilla is set to rare to account for how concentrated wild encounters are
within Lower Guinean protected areas across the 16-country region.

The app bundles the draft with the owner-supplied
[poster layers](../app/src/main/assets/landscapes/west_central_tropical_africa/) and
[regional palette](style.md#32-page-colours-one-set-per-region).
