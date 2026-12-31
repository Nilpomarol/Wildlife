# Wildlife UI Architecture

**Status:** Design agreed on 24 December 2026. Every screen uses it since 26 December 2026
**Visual system:** Àlbum
**Platform:** Android phones, Kotlin, Jetpack Compose, Material 3
**Source of visual truth:** [`style.md`](style.md)

## 1. Decision

The app has one look, **Àlbum**. The previous one, called Ranger's Journal in the code, was deleted on 26 December 2026.

- Screens were converted one at a time. The data layer rebuilt in December 2026 stayed.
- The new look stays on its own branches until the owner merges them. Users never get half of each.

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
│   ├── theme          AlbumTheme, AlbumColor, AlbumType, AlbumShape, Spacing
│   ├── album          shared components
│   ├── art            the drawings in assets/
│   ├── navigation
│   └── screens
│       ├── records        home, animals, outings, sightings, places
│       ├── collection     species by region, regions
│       ├── species
│       ├── nearby
│       ├── capture
│       └── profile        statistics, awards, goal, settings
└── MainActivity.kt
```

This is a migration target, not permission for an unrelated repository-wide move. Move code when its slice is converted.

## 4. Theme contract

`AlbumTheme` owns every visual value of the new look. Raw colours, fonts, corners and spacing appear only in `ui/theme`, in the files that start with `Album`. General spacing is `WildlifeSpacing`. Each screen wraps itself in `AlbumTheme`; nothing around the app does it. A page about a region passes its key; the others get `LocalAppRegion`, which each activity provides from `appRegion()`: where the phone is, or the region of the latest sighting. `RegionContextStore.appRegion` keeps the last one for the next start and for the capture and account activities.

- **Mode:** light, dark or follow system. Follow system is the default, and the user can choose another in Settings. `AppSettings` keeps the theme and the language, and `Context.withAppSettings()` applies both to a whole activity in `attachBaseContext`. The three activities do it.
- **`AlbumColors`** holds the roles in `style.md` §3, with one instance per theme and region. `RegionTheme(regionKey)` provides the region's page colours to everything inside it. A component asks for `page` or `number`; it never checks which region or theme it is in.
- **Material `ColorScheme`** is filled from the same roles, so standard dialogs, forms and menus match.
- **Type, shapes, spacing, elevation and motion** follow `style.md` §5, §6 and §11.
- `CelebrationTheme` wraps the celebration, with `celebrationColors(regionKey)`, `ListCompleteColors` or `NewRankColors`, and `CompletedPageTheme` a finished page of Essentials or Icons.
- **Texts** are in `res/values` (Catalan, the default) and `res/values-en`.

## 5. Components

Look in `ui/album` before creating anything. A pattern used on two screens is one component with parameters.

**Built on 25 December 2026:** `SpeciesCard`, `SpeciesSilhouette`, `SpeciesGrid`, `SpeciesRow`, `ProgressDots`, `RegionPoster`, `RegionCard`, `RankEmblem`, `AwardBadge`, the controls, `WildlifeStrip`, `WildlifeMessage` and `WildlifeLoading`. `FlipCard`, `MonthStrip` and `SightingCard` came with the species page, `PhotoMap` with the map, and `WildlifeBar` and `RankButton` with Nearby, on 26 December 2026. The others come with the first screen that needs them. `AlbumPreviews.kt` shows every piece, and `AlbumPiecesScreenshotTest` makes the pictures.

| Component | Contract |
|---|---|
| `SpeciesCard` | One component for found and missing, in the grid, carousel, row and thumbnail sizes. Takes a ready model: photo or silhouette, number, name, optional line, whether it is an Icon or an Essential (the colour of its frame, and its stamp once found) and its rarity (leaves). No repository or rule inside |
| `SpeciesSilhouette` | Draws an exact shape solid and any other pale with an outline. Falls back to the animal group. Never empty |
| `SpeciesGrid` | Rows for a `LazyColumn`, with stable keys. Three or two columns; fewer with large text. Its last space can be a `RestCard`, which opens or closes the rest of a series, six or four in landscape |
| `SectionHeader` | The only heading inside a page: a name with, on its right, a detail, a link, or dots and a count. `small` for a part inside another, such as a series. The cards under a series are `SpeciesCardRow`, which can end with the "+N to find" tile |
| `PageTitle`, `PictureTitle` | The two tops of a page: its name with a button before or after it, or its name under a picture with the lines about it. `PagePhoto` is that picture when it is a photo |
| `ProgressDots` | 2 to 12 steps; above that, the count alone |
| `ProgressBar` | A filled part of a line. The number is always next to it |
| `ProgressChoice` | One of several things to complete, such as a goal: a drawing, its name, its count and a bar. The chosen one is on a card with a tick |
| `RegionLandscape` | The landscape in pale grey, or with its colours up to a point |
| `StepList`, `StepLine` | What will happen, one step under another with its icon; and how far something has gone, side by side with ticks |
| `ProgressDoor` | The same row when it opens the page of that thing, with an arrow |
| `RegionPoster` | `regionKey` and layers reached, 0 to 6. It puts the six pictures of `assets/landscapes/REGION/` one over another, as large as it needs them, and keeps the last ones. A new region is a folder there and its key in `LANDSCAPE_REGIONS` |
| `RegionCard` | A region's poster in its own colours, with the name and one line under it, without a frame. `small` when several share a row |
| `RegionRow` | A region in a list: small landscape, name, one or two lines about it, and whether the phone is there |
| `WildlifeMap` | The map under all the others: MapLibre with a style of `MapStyle.kt`, the buttons, the credit and the dot of the phone. Composables go over it with `Modifier.over(state, point, size)`. In tests and previews, which cannot run MapLibre, the land is one colour and the rest is the same. What can be tapped on it must also be next to it as a normal control |
| `RankEmblem` | A `RankLevel` (the rank and which of its levels) and optional progress ring. `title()` writes it, "Tracker II", and `spoken()` is what screen readers hear. The drawings are paths in `RankArt`, one list of pieces for each `Rank`, and their colours are `RankColors` |
| `DoorButton` | A filled button to another page, with an icon and two lines. Two go side by side; one alone can have an arrow |
| `AwardBadge`, `AwardEmblem`, `AwardStar` | Award and stars, with the landscape of the region if it is of one. The badge has the name and the count and opens the explanation; the emblem is only the drawing, and can light its new stars. `ChangingAward` is the emblem while it changes on the page of a celebration |
| `UserPhoto` | One of the user's photos, or the drawing of its group. Asks for the large size when it fills the screen, and keeps the usual one if that is all there is |
| `AreaMap`, `StillMap`, `RegionsPicture` | `RegionsPicture` is the map of the regions as a picture, for Home, and `RegionsKey` says what its colours and edges mean, there and on the map of Regions. A small still map around some areas (`MapMarks`), with the note about how exact it is. It is a picture, so it can be in a list, and it opens the whole map. `common` adds where other people see a species, `zones` are the protected places |
| `PhotoMap` | `WildlifeMap` with the user's photos on it. Photos closer than 52dp are one group with a count. `top` says what is over it. It has buttons for everything a gesture does, and whatever it opens is also in the list with it |
| `MapWithSheet` | A map on the whole page with a list in a sheet over its lower half, and next to it in landscape: Regions and the map of Animals |
| `MonthStrip` | Twelve small bars, with a text equivalent |
| `FlipCard` | A card with two sides of the same size, turned by a control next to it. A tap can do something else, and `over` is something on its corner that turns with it |
| `PhotoViewer` | One or more photos on the whole screen: a finger goes to the next, two enlarge it. With its credit |
| `SightingCard` | One sighting, the cover of an outing or a species that others saw: 4:3 photo, title and lines, without a frame. `toFind` puts the dashed edge of its space in the album around the photo, for Nearby, and `wide` makes the photo 16:9. `compact` is the tighter one of Animals, with one line for each text and a `label` over the photo. Without a photo it has the group drawing |
| `WideCardRow` | A row of species, sightings or regions with 4:3 photos (`AlbumDimens.PHOTO_RATIO`), for the regions to pick. In Animals and Nearby they are `SpeciesCardSize.Compact`, with 3:2 photos (`PHOTO_RATIO_COMPACT`) |
| `Carousel` | The only row that moves sideways with cards: `style.md` §7.6. Gives each card its size, from the three `AlbumDimens.Carousel…` widths. With `onAll` it ends in a card that opens the whole list. It is lazy, so it also works with hundreds |
| `WildlifeButton`, `SmallButton`, `WildlifeTextField`, `SearchField`, `SearchButton`, `SegmentedTabs`, `IconTabs`, `FilterRow`, `IconCircle`, `WildlifeMenu`, `WildlifeSheet` | Controls in `style.md` §9 |
| `LargeCard` | One species as large as the screen allows: a picture in a slot, its number and its names. Used by the home, the species page and the celebration of a new species. It can have a line, in the `credit` style after a scientific name, and open something. In place of the line it can have a `ShortCredit`, the author and licence of the picture: a long name is cut, never the licence |
| `FactRow` | One line of a short list of things to know: icon and sentence, which can lead somewhere |
| `WildlifeBar` | Four tabs and the add button in the centre; a rail on the left in landscape. The button opens an Activity, so it is announced as a button, not a tab. It is drawn once, over the pages; a main page leaves it `barRoom()` |
| `RankButton` | The emblem at the top right of the main pages. It opens the profile. `MainPageTitle` is the name of a page with it. A `Notice` is a mark on it, for old data or no connection; `RecordsUiState.notice()` decides it for the home and the profile |
| `WildlifeStrip` | One line on a page with content: icon, sentence and an optional action |
| `PhotoCard`, `PageCard`, `NumberStrip`, `Fact` | A photo with what is known of it in one card. `PageCard` is the one on top of an observation, an outing and a place. `NumberStrip` closes it, and the card of the profile, with up to three numbers that may open a page, and `Fact` is a short line with an icon |
| `PhotoTile` | A photo among others, with its name over the lower edge and labels in the corner |
| `Pill` | An icon and a few words in a rounded shape, with an optional value at the end and the colours of a state. For the state of an observation and the reasons of the XP. It opens nothing |
| `IconPanel` | An icon in a circle, a title and a text, for something that deserves more than a line. It can open something or have an action |
| `WildlifeMessage` | One block for a page without content: heading, sentence and an optional button. With `icon` it is a whole page, in the middle |
| `WildlifeLoading` | Still pale cards and one sentence |
| `SpeciesStamp` | The stamp of an Icon or an Essential, from `stampLook()`: its icon, word and colours. `EarnedStamp` puts it over a found `LargeCard`, from outside, because the card would cut it. `SpeciesCard` draws the small one by itself with `earnedStamp()`, unless `stamp` is false, as in a celebration, which drops its own |
| `RarityLeaves`, `RarityPill`, `RarityChoices`, `RarityStrip` | The rarity of a species: its leaves, the pill of a `LargeCard` with the leaves and the name of the level, the part of a `WildlifeMenu` that filters by it, and the line that says what is filtered. All in `RarityMark.kt` |
| `LargeCardLoading` | The still shape of a `LargeCard`, as high as the real one. Used by the species page |
| `SpeciesRow` | Search result: small card, number, name with the match underlined, second line, and "Icon" or "Essential" in words |

These existing pieces lose their purpose and are deleted with the last screen that uses them: `RangerHeader`, `RecordHead`, `FieldStamp`, `RecordLine`, `JournalButton`, the encounter-rarity and regional standing marks, and the painted background.

### Lessons from the current code that still apply

- `capturePage` takes the picture of a page and fails when something that can be tapped has no name or is smaller than 48dp, or when a text is cut.
- A button that floats over a page needs `traversalIndex`, as in `BackOverPicture`: a screen reader would reach it last.
- Any endless animation keeps the Compose test clock busy and hangs screenshot tests. Components take the progress as a parameter.
- Bundled marks are drawn from their SVG path, not through an image loader, so they work offline and in screenshots. Use `TaxonSilhouette` for group drawings.
- A menu's `Popup` needs its own `Box` with its control, or it opens at the edge of the row. Keep it mounted until its exit animation ends.
- Use `BasicTextField` for the search field. Material's field keeps spacing that no theme setting removes.
- Balance icons with different proportions in one shared place, not at each use.

## 6. Data the design needs

The screens read `WildlifeRepository.snapshot`. These are new pure functions over it, tested without Compose, next to `calculateProgress`.

### 6.1 Outings

An outing is everything the user recorded in one visit to a place, or on consecutive days away from home. It is calculated, never stored as truth, so corrected observations are always reflected.

Its title comes from its place names, and its dates and counts from its sightings. Titles such as "Kenya and Tanzania" are possible; invented names are not.

**Built on 26 December 2026** in `game/Outings.kt`: `findHome`, `findOutings` and `outingPlaces`.

**Rules agreed on 25 December 2026,** after trying them on 22 public accounts with sightings in Spain. Check them with the owner's own sightings when the screen is built:

- **Home** is the area 25 km around where the user has sightings in the most different months, once there are 3 months. It was found for 17 of 22. For 14 of them, half of the sightings gave the same home; for 3 it was too early. The phone calculates it and it never leaves the phone. Settings lets the user choose another place or have none.
- **Near home** (up to 50 km), an outing is one day, with every sighting within 10 km of another.
- **Away**, sightings belong to the same outing while the next is at most 2 days later and there is none near home in between. From two days on it is called a trip. No distance limit, so Kenya and Tanzania stay together.
- **Without a home**, days in a row, at most 2 apart, are one trip if they have places more than 50 km from each other. All the others follow the rule for near home. The owner decided this on 26 December 2026: with someone who mostly records on trips, home is not known and each trip was split into many outings.
- **Hidden locations** (iNaturalist moves them on purpose) join the outing of that day and never decide the home or split an outing.
- **Not on the home** since 27 December 2026. Animals can be grouped by them.

Changing the numbers changes little: 121 trips with 50 km, 126 with 30 and 114 with 75; 121 with 2 days, 118 with 3 and 112 with 4.

Decided while building them:

- The same month of two years counts as two months for the home.
- A sighting near home splits an outing only if it is known to be in between. On the same day, that needs the times.
- A day with only hidden locations is an outing of its own, even next to a trip.
- Sightings without a date are in no outing.

**Place names.** iNaturalist gives none. `PlaceLabeler` asks the phone while the app is open, and the table `place_name` keeps the answers, also when there is none. It has one name for about 1 km, in the language of the app. Approximate and user-hidden places are never asked for. The names are deleted with the account.

An outing takes its towns if they are one or two, or else its districts, regions or countries. Without names, it can only say the region of its sightings.

### 6.2 Series and album numbers

**In the catalogue since 25 December 2026.** The 46 series (10 of them of invertebrates, since 30 December 2026), their Catalan and English names and the orders and families of each are in `catalogues/series.yaml`. The numbers are in `catalogues/regions/<region>/album_numbers.yaml`. The app database has both in `series` and `regional_taxon`; no screen reads them yet.

The album number is the position in the region's catalogue, in series order. If it were calculated each time, a new catalogue version would shift the numbers: the prototype follows the number of reports inside each series, and refreshing that order with the reports of 25 December 2026 moves 306 of 800 numbers in the Mediterranean, 501 of 931 in East Africa and 434 of 813 in the Caribbean.

**Agreed on 25 December 2026:**

- Each species has a stored number in its region's catalogue, given once, after the 21 agreed removals: 1 to 798, 925 and 800.
- The first order is by series, and inside a series by order, family and scientific name, so close relatives are together. It does not use the number of reports, which would be an order by rarity.
- A new species takes the next free number and appears at the end of its series. No other number changes.
- The number of a species that leaves is never used again. If the user had found it, the sighting and photo stay and it moves to "Outside the catalogue".
- A species renamed by iNaturalist keeps its number. If one species is split in two, the one that keeps the catalogue entry keeps the number and the other takes the next free one.
- Species leave only when someone puts them in `candidate_exclusions.yaml`, and enter only when someone adds them to the region's `catalogue.yaml`. A refresh changes neither; it chooses species only for a region that has none.
- The catalogue check fails if a number is repeated, missing, changed or reused.

Because of retired numbers, the highest number can be greater than the number of species. The app never writes "195 of 798" beside a number.

### 6.3 Extra fields from iNaturalist

| Field | For | Today |
|---|---|---|
| Observation text (`description`) | The user's note on a sighting | Stored in `Observation.note` since 26 December 2026; no screen shows it yet |
| All photos | Several photos per sighting | Stored since 26 December 2026, with the proportions of the first |
| Local time | When it was seen, by the clock there | Stored in `Observation.observedTime`; the exact moment would show the time on this phone |
| Time and place | Sighting page, outings | Time and public coordinates downloaded; place names from the phone |

Reading one more public field keeps the app read-only. The user's text is shown as it is and never translated or summarised.

### 6.4 Species names

**In the catalogue and the app since 25 December 2026.** Every species shows its Catalan name, or else the English one, or else the scientific one. On 30 December 2026, 1,891 of the 2,762 species have a Catalan name: 672 of 798 in the Mediterranean, 429 of 461 in Temperate Europe, 637 of 925 in East Africa, 502 of 800 in the Caribbean and 340 of 536 in Southern Africa. iNaturalist gave 829 and the articles of the Catalan Wikipedia and Wikidata the rest, each with its source. The others stay in English: none is written by hand (owner's decision). They come from iNaturalist, except the monk seal, from the Catalan Wikipedia.

They are in `catalogues/taxa.yaml`: `common_names.ca`, and the page each one comes from in `common_name_sources.ca`. The build fails if one is there without the other. Each build lists the species still without one in `catalogues/generated/missing-catalan-names.csv`, Essentials and Icons first.

The names of species outside the catalogue come from iNaturalist with the user's sightings, in the same order.

### 6.5 Silhouettes

Each species keeps the relationship its silhouette has to it: exact, genus, family, typical of the group. The drawing depends on it. In the prototype, 305 of 800 Mediterranean shapes were exact, 149 of 931 in East Africa and 152 of 813 in the Caribbean. The rest are drawn pale, which is why the pale version has to look good.

Prefer a typical animal of the same **series** over one of the same order. In the catalogue, 17 whales and dolphins fall back to an order-level shape, and that order also contains the hoofed land mammals. Review by eye the exact shapes too: the Masai and reticulated giraffe drawings are only pieces of coat pattern in PhyloPic. Whether the app shows them today has not been checked.

### 6.6 Home, goal and awards

- **Animal on top of the home, agreed on 27 December 2026:** the best photo of a day like today in another year, or else of up to three days before or after, or else the species that entered last. `highlight()` chooses it. It replaced the five kinds of memory, which were about outings.
- **Goal, agreed on 25 December 2026:** one at a time, no deadline, no XP. Until the user chooses, it is the Essentials page of the region of the latest sighting. Once that page is complete, it is the fullest series with at least 8 species. A chosen goal stays until it is complete or changed. Saved on the device.
- **Awards, rethought on 29 December 2026:** badges with three stars, which give no XP. There is always a next star close by, and the third is for the few. They replaced the six awards of 25 December. The levels were tried on 43 public accounts with sightings in Spain, from 1 to 447 species, chosen at random by how active they are:

| Award | What it counts | Levels | Accounts with 1, 2 and 3 stars |
|---|---|---|---|
| Birds of prey | Species of the series `rapd` and `noct` | 3, 10, 20 | 14, 6, 1 |
| Water birds | `anec`, `garsa`, `grua` and `limi` | 5, 15, 40 | 18, 9, 4 |
| Seabirds | `gavi` and `mari` | 3, 8, 20 | 16, 5, 1 |
| Woodland and field birds | Every other bird | 10, 30, 75 | 20, 6, 3 |
| Kingfishers and woodpeckers | `blau`, also counted above | 1, 4, 10 | 18, 5, 2 |
| Mammals | All but `cete` | 3, 10, 25 | 23, 10, 2 |
| Carnivores | `carn`, also mammals | 1, 3, 6 | 18, 8, 3 |
| Hoofed animals and elephants | `ungu`, also mammals | 1, 3, 8 | 17, 7, 2 |
| Marine mammals | `cete` | 1, 3, 5 | 6, 2, 1 |
| Reptiles | All | 3, 8, 15 | 26, 14, 5 |
| Snakes | `serp`, also reptiles | 1, 3, 6 | 28, 4, 1 |
| Turtles and crocodiles | `tort`, also reptiles | 1, 2, 3 | 13, 6, 4 |
| Amphibians | All | 2, 5, 10 | 24, 13, 3 |
| Fish | All | 3, 10, 25 | 9, 4, 2 |
| One for each region | 25 species of its catalogue, all its Essentials and all its Icons, in any order | one star each | 20 have the 25 species, 1 all the Essentials of a region and none all its Icons |
| All year | Different months with a sighting of any kind, in any year | 4, 8, 12 | 34, 23, 9 |
| Every week | The longest run of weeks with a sighting of any kind, from Monday to Sunday | 3, 6, 12 | 25, 8, 3 |
| Old friends | Different years with the same species | 2, 3, 5 | 25, 12, 3 |
| Favourite spot | Species at one place with a name. The trial used squares of about 10 km | 10, 25, 50 | 21, 8, 3 |
| New corners | Different areas of about 10 km. A place that iNaturalist hides does not count, because the public one is random | 10, 30, 75 | 22, 13, 4 |
| Big day | Species in one day | 5, 10, 20 | 21, 9, 2 |
| Great year | Species found for the first time in one year | 10, 40, 100 | 29, 9, 2 |
| Night watch | Species seen from 21:00 to 5:00, by the hour of the place | 3, 10, 20 | 20, 9, 3 |
| Early bird | Species seen from 5:00 to 9:00 | 3, 10, 30 | 13, 5, 3 |
| Rarely seen | Species that are rare or very rare where they were found | 1, 5, 15 | 27, 11, 3 |
| Threatened | Species that the catalogue has as VU, EN or CR on the IUCN Red List (`Catalogue.threatened`) | 1, 4, 10 | 23, 9, 3 |
| Confirmed | Research grade observations | 10, 50, 200 | 32, 18, 8 |
| Travels | Regions of the world with a sighting | 2, 4, 8 | 22, 7, 1 |

The trial of mammals also counted the marine ones. A third star of 25 birds of prey (0 of 43) and one of 6 marine mammals (0 of 43) were too hard. The five animal groups were left out, because the kinds of animals already say it. Eleven more came on 30 December 2026. Bats, owls and complete series were left out of them, because almost nobody would win a second star, and countries, because they are too close to Travels.

### 6.7 Rarity

The large card of the home, of the species page and of a celebration names `encounterRarity` (`SpeciesCardModel.rarity`, in the region of its album), and since 30 December 2026 a found species has one leaf if it is uncommon, two if it is rare and three if it is very rare. A region and the species of Animals can be filtered by it (`isOf()`). An unknown level shows nothing. The XP rules give up to 150 XP for it.

**Decided on 25 December 2026:** the bonus stays, and the data is made reliable first. The new levels and amounts below were agreed the same day and are in the catalogue and the app. A refresh keeps them, and a new species has no level until someone reviews it.

What was wrong before, checked on the Mediterranean catalogue:

- The tool ranked each animal group apart and always called the first 60% common. The roe deer (14,654 reports) and the monk seal (235) were both common.
- It counted reports, not people. One place with many photographers made an animal look easy to find.
- It left out sightings identified to a subspecies: it counted 3,032 of 8,091 wolf reports and 437 of 1,161 bear reports.
- Tracks and droppings counted like seeing the animal. Domestic and escaped animals were mixed in.

**Rule agreed on 25 December 2026:** count different people, including subspecies and without reports marked as tracks or droppings; use one scale for all animal groups, adjusted to how many people report in each region (in the Mediterranean: 1,500 people or more is common, 500 uncommon, 150 rare, fewer very rare); use "unknown", with no bonus, when there is too little data; mark domestic and escaped animals by hand; and review by hand every Icon, every Essential and the doubtful cases.

The rule was tried on all 800 Mediterranean species on 25 December 2026, without changing the catalogue: `catalogues/review/mediterranean_europe_rarity_trial.html`, and `.csv` for the data. It is the column *Simpler* in the list. A step that made animals found in few places one level rarer was tried and left out: it was too hard on island and mountain species that are easy to see where they live. Any run must use the current iNaturalist IDs in `inaturalist-ids.json`, because five species in this catalogue have retired ones.

The 195 doubtful species have a suggested level with its reason in `catalogues/review/mediterranean_europe_rarity_review.html`. The owner agreed them all on 25 December 2026; the levels of the 800 species are in the `suggested` column of the `.csv`. They follow three rules: close to a limit, a species seen in 50 map squares or more takes the easier level; for animals known mostly by tracks, only the share of marked reports that show the animal counts; introduced animals that would come out rare, and domestic ones, get no level and no bonus.

East Africa and the Caribbean were tried the same way on 25 December 2026 (`catalogues/review/east_africa_rarity_review.html` and `caribbean_rarity_review.html`). The owner agreed both lists the same day. The limits follow the number of people who report in each region:

| Region | People reporting | Common | Uncommon | Rare | "Widespread" |
|---|---|---|---|---|---|
| Mediterranean | 117,833 | 1,500 | 500 | 150 | 50 squares |
| East Africa | 12,633 | 160 | 55 | 15 | 25 squares |
| Caribbean | 25,783 | 330 | 110 | 35 | 15 squares |

Fewer than 10 people means no level. "Widespread" is the number of squares that almost half of the region's species reach. Known limit of the rule: in the Caribbean, a bird that is easy to see on its own island can come out rare, because most people report from other islands.

**Bonus amounts agreed on 25 December 2026:** half of the earlier ones: uncommon 25, rare 75, very rare 150.

**Leaving the catalogue, agreed on 25 December 2026:** 21 entries for domestic and extinct animals, as the Mediterranean list already does for dogs, cats and livestock. Mediterranean: Indian peafowl, water buffalo. East Africa: dog, cat, cattle, goat, donkey, dromedary. Caribbean: dog, cat, cattle, goat, donkey, horse, sheep, water buffalo, chicken, Muscovy duck, Indian peafowl, Caribbean monk seal and Puerto Rican hutia (both extinct). They left the catalogue the same day, so the regions have 798, 925 and 800 species.

**The amounts.** The new levels make many more species rare, so the earlier amounts (50, 150, 300) would have more than doubled the most a player can earn in the Mediterranean and the Caribbean:

| Region, all species found | Old levels, old amounts | New levels, old amounts | New levels, half (now) |
|---|---|---|---|
| Mediterranean | 31,050 XP | 76,300 XP | 38,150 XP |
| East Africa | 36,250 XP | 50,700 XP | 25,350 XP |
| Caribbean | 27,550 XP | 77,750 XP | 38,875 XP |

## 7. Screen contracts

Layout and content are in `style.md` §10. This section has the behaviour that must survive.

### Home and Animals

- Reads only stored data, so it opens at once and offline.
- Without an account or sightings it explains how to begin, as in `style.md` §10.12.
- The first download reports how many observations it has and how many there are. iNaturalist gives the total with the first page; the repository does not pass it on yet. Nothing is saved until all of it has arrived, so an interrupted download starts again.
- After photos are handed to iNaturalist, it shows that they are on their way until a new observation appears, the user hides it or a day passes. It never claims that the observation was submitted.

**Part (a) built on 26 December 2026** in `ui/screens/records`:

- `records()` turns the snapshot, the hidden sightings and the place names into everything that the home, an outing and a sighting show. `highlight()` and `goal()` choose from it. They are pure functions, tested in `RecordsTest`. `RecordsViewModel` keeps one copy for the three pages.
- **The home** takes the colours of the region of the app. The regions and the species to find nearby come from the albums and from the last search of Nearby: the home never searches. It begins with the map, or with the animal if the user chose that in Settings (`AppSettings.homeMap`).
- **Animals** (`AnimalsScreen`) has three views, `AnimalsView`. `RecordsViewModel` keeps the open one, because the profile opens the map. `Records.animalCards()` gives the cards and `animalParts()` groups them by year or outing, and `named()` finds them by any name; all are pure functions, tested in `RecordsTest`. `AppSettings.columns` keeps the columns, also for Regions. `PhotoMap` tells which areas are on screen (`onVisible`), and `Records.placesIn()` gives their places.
- **Species** is `Records.species`: one entry for each species with a card, by the day of its first sighting. Captive animals and sightings without a species are only in the sightings.
- **Outings are not stored,** so the `outing` route takes any of their sightings. An open page survives a sync that changes the outing.
- **Goal:** "Canvia" opens the page to choose another one. Its line opens the page or the series to complete.
- **Just added** are the species whose first observation reached iNaturalist last, whenever they were seen.
- An outing where no species has an album says "Seen for the first time", not "New in the album". A trip across two months shows both.
- After 7 days without an update, one line says how old the data is and can update it.
- **A sighting** shows the hour of the place where it was made. Its location has four cases: an area of about 10 km, the wide area of a protected animal, none, or hidden by the user, who can show it again there.
- The first download shows how many observations are here, with a bar.

### Regions

- `CollectionScreen` is the only page of a region, since 27 December 2026. Whatever leads to a region uses `onOpenAlbum`, with a series to go to or none. The `regions` page (`RegionsScreen`) is where another region is chosen: `PhotoMap` with a `BottomSheetScaffold` over it.
- `RegionHead` is the first item of the list. The list has the same first items in every region (`ROWS_START`), because a jump to a series counts them.
- A jump to a series clears the filters. Changing region does not.
- Opens on the region where the phone is. The user can open another for that session. Without a location it opens the last known region, or the one of the latest sighting, and says so; it never picks one silently.
- A sighting counts only in the region where it was made.
- Extra discoveries have no number and say that they are outside the catalogue. `albums()` puts each in its series: the one another catalogue gives it, or else the one of its family, order or class in `catalogues/series.yaml`, which the build copies into the app. `sync()` asks iNaturalist for those once, 30 species per request, and keeps them in the table `lineage`. It asks only for animals seen in a region with a catalogue that no catalogue has. Until the answer is there, and for what has no series, they go at the end. They never change the total, the Essentials or the Icons.
- **Invertebrates** are the group `INVERTEBRATES`, with series of their own. iNaturalist only says "Animalia" of a crab or a shark, so their group comes from their series. `Album.inLandscape` is what fills in the landscape everywhere: the species of the catalogue and the invertebrates. `Album.found` is still the one of every count. `AlbumRow.ExtraSeriesNote` is the sentence before the series that the catalogue does not have, and `SpeciesCardModel.isOutside` says which cards say "Outside the catalogue". They give no regional XP and have no award.
- Species from regions without a catalogue stay in the user's history: they are in Animals and in the profile.
- Captive animals do not count. Sightings without a species are not cards. Both remain visible in their outing and on one shared page, with the reason: see `style.md` §10.16.
- `SearchScreen` is one page with two routes, which differ in what its switch starts with. `search` in `AlbumSearch.kt` decides everything it shows: `searchAlbums` for one region, `searchEverywhere` for all of them, and only if nothing matches, the same with one wrong letter (`SearchText.guess`). It works offline.
- `RecentSearchStore` keeps the last six species opened from the search, on the device. `recentHits` finds them in the open region or else in another, and deleting the local data clears it.
- `List<AlbumEntry>.face` is the species whose silhouette stands for a group, in the search and in the goals.
- Works without a linked account: every species is still to find.
- Which album opens (`RegionContextStore.openAlbum`): the one the user chose this session, the region where the phone is, the last known region, the last album opened, the region of the latest sighting. If there is none, the page looks for the region of the phone, which asks for the permission, and lets the user choose.
- The photo of a card is the user's newest research-grade one, or else the newest.
- A series shows what was found and fills its last row with missing species. The "+N" tile opens the rest. Ordered by date or by times seen, the page has only found species.
- Sightings at sea or without a public region belong to no album. They keep their sighting page and their outing.
- The order is kept while the app is open, and the columns always.

### Species

**Built on 26 December 2026** in `ui/screens/species`. It is a route of the shell, no longer an Activity of its own.

- `speciesPage` combines the album, the guide, earlier downloads and the user's sightings, and the page opens with what is stored.
- The page belongs to one album: the one it was opened from, or else where the species was seen, or else where it can be found. Only the sightings of that region count there. The others are in a row of their own.
- A species without a number says why. A place that is hidden or approximate never gets a name.
- The nearby count is the one of the last stored search, for as long as that search is recent. The page never searches.
- Conservation is shown only when the source is the IUCN, and from Near Threatened to Extinct.
- A sighting opens its own page, which has the link to iNaturalist.
- The map also shows where other people see the species: every research-grade observation, or the ones of the past year. A switch over the map chooses, for every species (`AppSettings.pastYear`). `ObservationDensityStore` asks iNaturalist's public grid (`GET /v1/grid/{zoom}/{x}/{y}.grid.json`), which has them already counted in squares, about 50 km in Europe. It asks for the tiles that cover the region, or 5° around the user's own areas when there is no album: 12 at most, one a second. Each tile stays on the phone by itself and shows at once; after 30 days it is asked for again, for the next time. What is outside the region is drawn too, so that it does not end in a straight line, but the map fits nearly all of what is inside (`CommonAreas.inView`). The colour goes by how many of the places have fewer (`commonAreas`), in five steps. Without a connection it says that it is not known.
- A species the user has found leads with **their** photo. A missing one leads with the silhouette. The licensed reference photo appears when asked for, or directly when coming from Nearby. This replaces the current order, which puts the reference photo first.
- A reference photo at least as high as wide keeps its top in the 4:3 frame (`SpeciesImage.upright`), so that the head is not cut. It opens whole. The catalogue has one only if the owner approved it: `shape_approved` in `media_manifest.yaml`, which also makes a refresh keep it.
- Author and licence are on the card with the reference photo, on one line, without the other words of the credit (`CataloguePhotoPolicy.shortCredit`). On the whole screen they are complete and can be tapped.
- A species outside the guides gets the same page with less on it. Family, description, conservation and photo are added from iNaturalist when online and kept for 30 days. The guide's own facts always win.
- A failed download is one line with **Try again**.

### Outing, sighting, place

- A sighting links to its species, place and outing, and to the public record on iNaturalist.
- The app never edits or deletes an observation.
- Community confirmation is a sentence with an icon, not a stamp.
- **Place:** the sightings to which the phone gives the same name in the same country, or only their region when it knows no name. Sightings with an approximate place are in none. Like an outing, a place is never stored, and any of its sightings leads to it.
- The pages of photos and of the timeline were replaced by the sightings of Animals on 27 December 2026.
- `not-on-map` opens from the map. Settings leads to it and to `not-in-album`, and the data page to the second.
- One place shows when the data was last updated and allows a retry: see `style.md` §10.14. It is `DataScreen`, opened from Profile, Settings and the notice on top of the profile.

### Map

- **Agreed with the owner on 28 December 2026:** every map is drawn by MapLibre (`WildlifeMap`) with the app's own style and letters. The data is OpenStreetMap from OpenFreeMap, and the relief is the open Terrain Tiles on Amazon.
- **Three sources, in this order** (`MapTiles`): what is saved for the user's places, the world inside the app (zoom 0 to 6), and internet, with a cache of 100 MB. MapLibre asks for `https://map.invalid/…` and an interceptor answers from them, so no other request leaves the app. Without any of them, MapLibre keeps the less detailed square.
- **The world inside the app** is `assets/map`, about 46 MB, made by `tools/generate_world_map.py`. It keeps only the layers that the style draws, so a new layer in the style may need a new run.
- **The user's places are saved by themselves.** `MapSaver` keeps the squares up to 50 km around each area, and around the phone when it may know where it is, up to zoom 9. It waits for Wi-Fi and runs when the app opens or an update adds something. Unlinking or deleting everything deletes them.
- **What others receive:** OpenFreeMap and Amazon see which area is asked for, like any map. They never get the account, the sightings or the position of the phone.
- Small maps are pictures from `MapSnapshotter`, which fails if one square is missing, so they use only the world inside the app.
- It opens with everything in view. Touching a group opens its sighting or its place. When it has more than one place, the map comes closer.
- Photos are placed at the centre of a **0.1° cell**, about 10 km, never at the exact point. The small map on a sighting follows the same rule and says that the place is approximate.
- To save a whole region from its page, as agreed for later, the squares need a place to download them from. OpenFreeMap does not allow it.
- Regional progress leaves this map and moves to the regions page.
- The exact boundary file still decides which region a sighting belongs to. The simplified one is only for drawing.

### Nearby

- Asks for the location only when the user acts, for the first search.
- Uses the current region's guide, whatever region Collection has open.
- The species of the goal come first, then the most reported in this month, counting every year. The text says so and never calls it rarity.
- Those the user already has are a carousel. The menu chooses 10, 25 or 50 km, and the automatic refresh keeps that distance. When there is nothing new, a button searches up to 50 km.
- The search asks only for birds, mammals, reptiles, amphibians and fish (`taxon_id`), up to 200 species in one request. Before, plants and insects took most of 100 places: in Rome in May, 18 species of the album were left instead of 168. A stored search from then (`onlyAnimals` is false) is replaced when the page opens.
- `PlaceLabeler.nameOf` asks the phone for the town, with the place rounded to 0.01°, after the results are shown. It is stored with them. The text before the first search says so.
- `nearbyResults` compares the reports with the album of the region **where the search was made**, which is stored with them.
- It has five problems or empty cases, each with its own text: no permission, no location, no album in the region, no connection and nothing new. With earlier results, the problem is one line above them.
- Reference photos need a reusable licence and show author and licence with the photo. Otherwise the silhouette is used. This replaces the "silhouettes by default" rule for Nearby only.
- Results are stored in `NearbyDiscoveryStore` under four rules, all of them necessary:
  - The stored location is **rounded to 0.01°**, about 1 km.
  - The automatic refresh **never asks for permission**.
  - It reads **one last-known location** and never turns on the GPS.
  - It runs **only if the user has searched before**.
- `NearbyCachePolicy` decides when to search again: 5 km of movement, a new month, another radius, or 7 days. If that fails, the previous results stay.

### Capture and celebration

- **Sharing photos built on 26 December 2026, and again with the owner on 28 December.** `CaptureScreen` is one step between the gallery and the official iNaturalist app. It opens the system file picker, shows the photos with their day and place, and shares the original files in the order of the page. It copies no photo.
- `ShareStore` remembers when photos were shared and the address of the first one, with Android's permission to read it, for the panel "On its way" in Home. Both go away when a new observation arrives, when the user hides the panel, after 24 hours or when the local data is deleted.
- **The location of the photos.** Android removes it from what the picker gives to an app without `ACCESS_MEDIA_LOCATION`. The page asks for it before opening the picker, and the picker opens whatever the answer is. iNaturalist has its own permission, so it receives the location anyway.
- **The place is kept on the phone** (`photo_place`: the minute and the exact place), when the photos are shared. `Observation.withOwnPlace` uses it for the observation of that same minute **only when iNaturalist hides the place or moves it**, up to 35 km. A place that iNaturalist publishes wins. It is deleted with the account and with the local data. The only thing that leaves the phone is the square of about 1 km, to ask for the name of the place.
- The panel is under the large card, as an item of its own.
- One photo with a date and one with a location are enough, because iNaturalist takes them from any of the photos. `doubt()` decides whether to ask if they are of the same animal.
- Use `ACTION_OPEN_DOCUMENT`, never the Android photo picker, which removes the location.
- Without iNaturalist installed, offer to install it or open the website. Never write through the API.
- The celebration belongs to the app shell and can appear over any main screen; on any other it waits. It shows `Celebration`, which the repository derives from unseen news. Closing it marks exactly what was shown as seen.
- **Rebuilt on 28 December 2026.** `celebrationUi()` turns a `Celebration` and the `Records` into a list of steps, shown one after another by `Celebrate`: first a `NewSpecies` for each of three new Icons or Essentials at most (`OWN_PAGES`), then one page or sheet about the other sightings (`NewSpecies`, `Several`, `Past`, `Update` or `Updates`), then a `ListComplete` for each finished list, then a `NewAward` for every earned badge or star (completed badges, regions and new badges first), then a `NewRank`. A new level of the same rank is the `level` of the last step about sightings, and never comes with a `NewRank`. It is null until `Records` has the same sightings, so the two never disagree.
- The XP of a finished list is on its own page and not in the first step. A completed `Goal` goes on `ListComplete` when it is the Essentials list, or on the page or sheet of the sighting when it is a chosen series. Every earned badge or star is its own `NewAward` page after the sightings and finished lists, never inline on a sighting page or sheet.
- A sighting is a new species when it earned that reward, not when it is the oldest by date.
- `CelebrationScore` gives every part of a page its `MotionStep`, one after another, with the durations of `AlbumMotion`. `CelebrationPage` takes the time since it began as a parameter. Turning the phone does not begin the motion again. The button does nothing but skip until it can be seen.
- The page covers the bar, and hides what is behind from screen readers. Its button is always in view and the rest scrolls. Confetti, rays and the stamp are silent; the card says the same.
- The bonus of a species that fewer people see is its own reason, "Seen by fewer people" (owner's decision, 26 December 2026).
- `celebrationTrial()` opens any of them from the settings of a debug build, and stores nothing.

### Profile, settings and account

- Profile owns rank, XP, awards, goal and statistics. Home shows only the emblem.
- **The levels of a rank** are not in `progression.yaml`: `steps()` in `Progress.kt` divides the XP of each rank in three. In the code a `ProgressionLevel` is the rank and a `RankStep` is one of its levels.
- **Part (a) built on 26 December 2026** in `ui/screens/profile`: `ProfileScreen` and `AwardsScreen`. Both show `RecordsViewModel`'s state; `awards()` and `xpSources()` are pure functions, tested in `AwardsTest`.
- **Polished on 28 December 2026.** `RankCard` puts together the name, the emblem, the XP and the numbers. The title to wear is gone. `ProgressionStore` keeps instead the name that the user writes, one per iNaturalist account. It is never sent, and deleting the local data clears it.
- **To add an award:** an entry in `Award` with its `AwardGroup`, name, explanation, unit, three levels, colour and silhouette, and its rule in `awards()`. The page, the profile, the sheet and the celebration need no change. A new `AwardGroup` is a new section.
- `GoalBar` is the bar of the goal on the home and on the profile. `Goal.face` chooses the species whose silhouette stands for a series: one with a drawing of its own, an Icon or an Essential if there is one, and the most common.
- `SeenOnceScreen` lists the species with a single sighting. The statistics open it.
- Each region with something found has an award; with none, the first one shows. A place needs a name to be the favourite spot, because without one it is the whole region. `Sighting.seriesKey` says of which kind a species is, also outside every catalogue.
- The XP by source adds up to the total. The rarity bonus is counted with the regional discoveries, with a sentence under them that explains it with the amounts of the rules. The Icons and the complete lists are one source, so that the ring has five parts at most.
- **Part (b) built on 26 December 2026:** `GoalsScreen` and `StatisticsScreen`. `goalChoices()` and `statistics()` are pure functions, tested in `StatisticsTest`.
- `GoalStore` keeps the chosen goal in its own preferences, and deleting the local data clears it. Home, Profile and Nearby follow it.
- The goals are listed by region, first that of the latest sighting. In each: its Essentials, and up to seven series already begun. The ones with the most missing species in the last search of this month go first, and then the fullest.
- Statistics count neither captive animals nor sightings without a species. A sighting without a date is not in the chart or in the table.
- **Part (c) built on 26 December 2026 and polished on 28 December:** `SettingsScreen`, `DataScreen` (the iNaturalist page, which includes the account) and `CreditsScreen`. The previous profile is gone.
- Settings holds theme, language, iNaturalist, the location permission, stored images, sources, the privacy-safe report and deletion. `DeleteForm` asks to type a word, and removes only Wildlife's data from the phone. The theme and the language stay, because they say nothing about the user. `LocalDataManager.freeImages` deletes only images, which download again.
- A new source of data, texts or images also goes in the list of `CreditsScreen`.
- Unlinking or deleting first stops an update that is running. Unlinking also forgets which sightings were hidden from the map, and its question says so.
- The data is up to date during the first day after an update. Later, its age is said in days.
- "Waiting" counts only what iNaturalist marks as needing an identification. An observation that can never be confirmed, such as a captive animal, is only in the total.
- Rows are `ListRow`, with an icon, a note and a red variant for deleting, and the options of a sheet are `ChoiceRow`, both in `ui/album/Controls.kt`.
- Settings does not lead to the user's home yet: it has no design.

### First launch and linking

- **Built on 26 December 2026, and again with the owner on 28 December.** `LinkScreen` asks for a username. `WildlifeRepository.findAccount` looks for it and saves nothing; `linkAccount` follows it once the user has said, on the sheet with its photo, that it is theirs. The error is about the name as it was sent, and goes away when the user types.
- `CreateAccountSheet` explains how to create an account. Home and the page for linking open the same one.
- `RegionLandscape(color)` is the landscape of a page with nothing to show yet. It removes the colours from the finished picture instead of drawing it in another way, so it works with any drawing that takes its place.
- It is the only page in `AccountLinkActivity`, because Home and sharing photos both open it. It closes when the account is linked, and Home downloads the observations. A linked account is managed in `DataScreen`.
- `WildlifeRepository.downloading` says how many observations of the first download are here. It has no value in later updates.
- Text is written in `WildlifeTextField`, in `ui/album/Controls.kt`: the username uses it, and `SearchField` is its slim form for the search of a region and of Animals.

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
| Home, Animals, outings, sightings, map | The user's own photos |
| Collection, species the user has | The user's own photo |
| Collection, species still to find | Silhouette |
| Species page | As above; the reference photo on request |
| Nearby | Licensed reference photo with author and licence, otherwise the silhouette |

A sighting without a usable photo shows the licensed reference photo or the silhouette, and never presents it as the user's. Images are downloaded only when shown, and the reference photo when its species page opens. One Coil loader keeps them in a 1 GB cache in Android's cache folder and identifies the app to every image host. Do not silently fall back to an unlicensed URL, an AI-generated animal or an unrelated generic animal image. Silhouettes, including the animals in the posters, need their author and licence in the credits.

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

Rarity is shown only as section 6.7 says.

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

One `Scaffold`, Navigation Compose and a bottom bar with **Inici, Animals, +, Regions, A prop**. The app opens on Inici.

| Destination | Owns |
|---|---|
| Inici (`home`) | One animal, the total, and a few things of each of the other pages |
| Animals (`animals`) | Everything seen in any region, as species, as sightings or on the map |
| Regions (`collection`) | One page per region: Essentials, Icons, map and species, with the others at the top |
| + | Opens `CaptureActivity` and returns to where the user was |
| A prop (`nearby`) | What has been seen around here |

Secondary pages: `outing`, `sighting`, `species`, `place`, `regions`, `search`, `data`, `waiting`, `not-in-album`, `not-on-map`, `settings`, `credits`, `profile`, `awards`, `stats`, `seen-once`, `goals`. They have a back button and no bottom bar. Linking an account is an activity of its own, `AccountLinkActivity`.

- **Back** always returns to the page the user came from, as they left it: the same position, filters, view of Animals and region. No page decides where Back goes.
- `ui/navigation/Opening.kt` has the only ways to open a main page. `openTab` is for the bar: each tab keeps its place, and what links opened over it goes away. `openFromLink` and `openRegion` are for links: the page opens over the one with the link. From Home both are the same, and Back from a tab goes to Home.
- Tabs keep their position and filters when switching. Regions shows the region that was open last.
- The rank emblem on the four tabs opens the profile. There is no profile tab.
- `explore` and `observations` are gone; their content is in Collection, Nearby and the outings.
- A number or control has one owner. Home may show a teaser that links to it.

## 11. Order of work

**Agreed on 25 December 2026. Steps 0 to 9 are built.** What is open and what comes next is in `docs/design-exploration/HANDOFF.md`.

Every decision in §6 is closed. Each step is one or a few small pull requests from `main`. It ends with tests, pictures in both themes and languages, the app on the owner's phone and the owner's review. Until step 9 the app has new screens beside old ones, never both looks on one screen.

| Step | What is built | What the owner reviews |
|---|---|---|
| **0. Save the design** | Commit the documents, prototype and rarity lists on `design/album-matur`, then a pull request to `main` | The list of files |
| **1. Catalogue** | (a) The 21 removals, stored numbers, series, and a tool that never drops a species by itself. (b) The agreed rarity levels and the 25/75/150 bonus, together. (c) Catalan names with their source | The app looks the same, with 21 species fewer and different XP. A list of species still without a Catalan name |
| **2. Pieces** | (a) Fonts, colours, shapes, and texts in Catalan and English. (b) Posters, emblems and awards. (c) Species card, controls, strips and messages | Pictures of every piece. No screen changes yet |
| **3. Collection** | Collection, regions and search. Replaces Collection and Explore's guide | First new screens on the phone |
| **4. Species** | The species page and the reference photo | One found and one missing species |
| **5. Outings, without screens** | Outings, home, places with stored names, the user's note | A plain list of the owner's own outings, to correct the rules if needed |
| **6. Records** | (a) Home, outing and sighting. (b) Photos, timeline, places and map | The new home |
| **7. Nearby and navigation** | Nearby with credited photos, and the new bar. Explore and Observations disappear | The whole app in its final order |
| **8. Profile** | Rank, awards, goal, statistics and settings | Awards and goal with the owner's data |
| **9. The rest** | First launch, account, capture, celebrations, data status. Delete everything left of the old look | Every flow from an empty app |
| **10. Final check** | Large text, TalkBack, small phone, offline and a release build | A few days of normal use |

Order: 1 before 3 because the cards need numbers, series and names; 2 before every screen; 5 before 6. Steps 4, 5 and 8 do not depend on each other.

No species is named by hand (owner's decision, 30 December 2026).

## 12. UI definition of done

A screen is complete only when:

- It uses `AlbumTheme`, shared tokens and shared components.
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

These notes describe how the app was built before Àlbum. Where they disagree with the sections above, the sections above are right.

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
