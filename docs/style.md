# Wildlife UI Style Guide

**Status:** Agreed by the product owner on 24 December 2026. The shared pieces are built; every screen still has the previous look.
**Style name:** Àlbum
**Reference:** [`design-exploration/wildlife-album-matur.html`](design-exploration/wildlife-album-matur.html), with the **Softer** setting and the **Front page** home
**Implementation contract:** [`ui_architecture.md`](ui_architecture.md)

## 1. How to use this document

- Product truth is in [`Wildlife_prd.md`](Wildlife_prd.md). This document decides how things look and behave. `ui_architecture.md` decides how they are built.
- If the prototype and this document disagree, this document wins. The prototype is a picture of the intent; its **Before** setting, Gallery home and Places home were not chosen.
- Sample counts, dates, notes and people in the prototype are invented. Never copy them into the app.
- The prototype loads photos and silhouettes from the internet. Open it online.
- A screen or state that is not in §10 needs a drawing and the owner's agreement first. See §15.

**The previous look.** Until a screen is converted it keeps the look it has now, called Ranger's Journal in the code. Do not mix the two on one screen and do not build anything new in the old one. Its rules are in git: `git show d082ef9:docs/style.md`. The images in `docs/assets/` and `docs/reference/` belong to it and are no longer references.

## 2. Direction

> A premium naturalist's collection album: distinctive, mature and rewarding, with some charm.

In order of importance, the app helps the user relive their sightings, browse and complete their collection, and find wildlife nearby.

Five ideas carry the look. Everything else stays quiet.

1. **A card is something you have.** Cream card, your own photo, its album number and its name.
2. **A dashed line is something still to come.** Species, poster layers, awards and undiscovered regions all use it, and nothing else does.
3. **Each region is an album** with its own page colour and its own landscape poster.
4. **The landscape fills in** as you find species, so early progress shows long before a percentage would.
5. **Large condensed lettering** gives the pages their voice. Photos give them their colour.

Avoid:

- stamps, perforated edges, postmarks and passport motifs. A stamp version was made and rejected;
- beige or brown pages. The yellow, clay and green pages are the identity, and softening them further loses it;
- tilted cards, sticker outlines, confetti, glow, bounce, and gradients used as decoration;
- wood, leather, paper texture, tape and handwriting;
- a standard Material app with new colours.

## 3. Colour

Raw colours live only in `ui/theme/AlbumColor.kt`. Everything else uses the role names below.

### 3.1 Roles that do not change with the region

| Role | Use | Light | Dark |
|---|---|---|---|
| `ink` | Text and icons on the page | `#3A1838` | `#F7E6C4` |
| `surface` | Quiet panels: tabs, view buttons, sheets | `#FBF3E0` | see 3.2 |
| `card` | Cards for things you have | `#FFFBF2` | `#EFE2C8` |
| `onCard` | Text on a card | `#3A1838` | `#3A1838` |
| `onCardSoft` | Secondary text on a card | `#61365A` | `#61365A` |
| `cardNumber` | Album number on a card | `#A03A17` | `#A03A17` |
| `cardRule` | Lines on the back of a card | `#EFDCB4` | `#E0CAA0` |
| `button` / `onButton` | Main action, selected tab | `#3A1838` / `#FFF5DC` | `#E2BA62` / `#261829` |
| `nav` | Navigation bar | `#3A1838` | `#352237` |
| `navIdle` / `navActive` | Its labels and icons | `#D9B9C4` / `#FFEABD` | `#CFAEA2` / `#F7E6C4` |
| `silhouette` | Silhouettes | `#3A1838` | `#C9986F` |
| `mapSea` / `mapLand` / `mapLandLine` | Maps | `#3B7F7C` / `#F6E1AB` / `#CDB27A` | `#1D4648` / `#4C3549` / `#7A5070` |

Cards stay cream in dark mode. They are the brightest thing on the page, like photos in an album under a lamp.

### 3.2 Page colours, one set per region

Screens that belong to no region use the Mediterranean set.

| Role | Use | Mediterranean light | Mediterranean dark | East Africa light | East Africa dark | Caribbean light | Caribbean dark |
|---|---|---|---|---|---|---|---|
| `page` | Background | `#F0C973` | `#261829` | `#EAB28B` | `#2C1A15` | `#ABD3C2` | `#152829` |
| `surface` | Quiet panels | `#FBF3E0` | `#3A273B` | `#FBF3E0` | `#432A21` | `#FBF3E0` | `#243F3D` |
| `slot` | Behind a loading photo, empty large card | `#E7BC62` | `#332136` | `#E1A37A` | `#3B251E` | `#9AC7B4` | `#1F3836` |
| `line` | Dividers only, never text or a control edge | `#D2A853` | `#523A50` | `#C79A78` | `#5E4033` | `#8FB5A4` | `#375652` |
| `inkSoft` | Secondary text | `#5B3056` | `#D3BBA9` | `#54294F` | `#D3BBA9` | `#4F2A4B` | `#D3BBA9` |
| `number` | Numbers written on the page | `#81300F` | `#E2BA62` | `#702708` | `#E2BA62` | `#76290C` | `#E2BA62` |
| `accent` | Bars and filled marks, not text | `#A03A17` | `#E2BA62` | `#84351A` | `#E2BA62` | `#8E3B1D` | `#E2BA62` |

`accent` on the light Mediterranean page has a contrast of 4.3, so small text there uses `number`.

`heat` has four steps, from a few to many, for the table of groups by month. Light: `#F3DFBD`, `#DFAB87`, `#9F4A2A`, `#5F2814`. Dark: `#5D3340`, `#8A4A35`, `#D99440`, `#FBD77C`. The number is always written on top, in `ink` on the first two and in `onButton` on the others.

### 3.3 Poster colours

| Layer | Mediterranean light | Mediterranean dark | East Africa light | East Africa dark | Caribbean light | Caribbean dark |
|---|---|---|---|---|---|---|
| Sky | `#F8E4B2` | `#4B2E42` | `#F5DFC0` | `#5D3429` | `#DFECE2` | `#2B514D` |
| Sun | `#D15A35` | `#B55C3B` | `#B9502F` | `#C87A4F` | `#DBA35A` | `#D09A55` |
| Horizon | `#7A5A74` | `#6C4A60` | `#6D4A60` | `#412739` | `#476F68` | `#1E3C39` |
| Land and water | `#3B7F7C` | `#275C5A` | `#CD9553` | `#84542E` | `#3C8D87` | `#2C706B` |
| Its lighter band | `#4D918B` | `#326B68` | `#B1743E` | `#6C4025` | `#5BA49C` | `#38807A` |
| Foreground | `#2C524A` | `#1F3F39` | `#663226` | `#381A13` | `#EFDFBC` | `#B89F78` |
| Its accent | `#C9623F` | `#B55C3B` | `#663226` | `#381A13` | `#CB8061` | `#AE6A4C` |
| Trees | `#1F3F39` | `#142A26` | `#3A2237` | `#1B0F14` | `#2A4D47` | `#0F211F` |

Animals in every poster are `#2A1029`. The snow on the East African mountain is `#FFF5DC` in light and `#FFEABD` in dark.

A new region needs one full column pair here before its album opens. Choose a page colour clearly different from its neighbours, then check every text role on it.

### 3.4 Special surfaces

| Surface | Background | Text | Number or accent |
|---|---|---|---|
| Icon species you have, light | `#3A1838` | `#FFEABD`, secondary `#E2C4AE` | `#F8C64E` |
| Icon species you have, dark | `#F8C64E` | `#2A142C`, secondary `#4A2A3C` | `#8A290B` |
| Completed Essentials or Icons page | `#3A1838` light, `#1B0A1C` dark | `#FFEABD` | `#F8C64E` |
| Sighting, in both themes | `#200D21`, panels `#40233F`, lines `#5C3A57` | `#FFEABD`, secondary `#DCBCA6` | `#F8C64E` |
| Celebration, in both themes | `#A5401D`, lines `#B9765C` | `#FFF5DC` | — |
| Camera button | `#C14C25` | `#FFF5DC` | — |
| "First sighting" tag | `#A5421F` | `#FFF5DC` | — |
| Count on a map photo | `#97401F` | `#FFF5DC` | — |

On a completed page the Icon cards switch to `#F8C64E` with `#2A142C` text, so they still stand out.

### 3.5 Rules

- Text needs a contrast of at least 4.5 on every page colour, in both themes. The tables above meet it.
- Colour never carries meaning alone. Found and missing also differ by photo or silhouette and by solid or dashed edge; an Icon is also named on its page and to screen readers.
- Gold means a completed page, an Icon, or the main action in dark mode. Do not use it as decoration.

## 4. Themes

Light, dark and follow system, with follow system as the default. Both are complete designs. Switching at sunset and sunrise can come later.

Two screens look the same in both themes: a sighting, which is always dark so the photo leads, and the celebration.

## 5. Type

| Voice | Family | Use |
|---|---|---|
| Display | **Sofia Sans Extra Condensed** | Titles, species names on cards, numbers, buttons |
| Text | **Sofia Sans** | Everything that is read as a sentence, labels, controls |

Both are on Google Fonts under the SIL Open Font License. Two families only. They replace Eczar, Barlow and IBM Plex Mono.

Sizes in sp, for a 412dp phone. The smaller value is for a 360dp phone.

| Style | Family, weight | Size | Line height | Use |
|---|---|---|---|---|
| `celebration` | Display 700 | 62 / 46 | 0.90 | Species name in the celebration |
| `pageTitleLarge` | Display 700 | 50 / 44 | 0.95 | Region, outing, profile |
| `pageTitle` | Display 700 | 40 | 0.98 | Other pages |
| `memoryTitle` | Display 700 | 41 / 36 | 0.97 | The memory on the home screen |
| `section` | Display 700 | 27 | 1.00 | Section headings |
| `series` | Display 700 | 24 | 1.02 | Series headings in the collection |
| `cardNameLarge` | Display 700 | 29 / 26 | 0.95 | Species card on its page |
| `cardNumberLarge` | Display 700 | 42 / 36 | 0.80 | Its number |
| `cardNameTwo` | Display 700 | 22 | 1.02 | Card in two columns |
| `cardName` | Display 700, 600 when missing | 18 | 1.02 | Card in three columns |
| `button` | Display 700 | 20 | 1.00 | Buttons |
| `lead` | Text 400 | 18 | 1.36 | First sentence under a title |
| `body` | Text 400 | 16 | 1.40 | Normal text |
| `label` | Text 600 | 15 | 1.20 | Tabs, filters, links |
| `small` | Text 400 | 14 | 1.32 | Dates, counts, places, navigation |
| `credit` | Text 400 | 13 | 1.35 | Photo credits, axis labels |

- Common names lead. Scientific names are in the Text family, italic and secondary. When a species has no common name, its scientific name takes the main place in italics.
- Sentence case everywhere. No capitals for labels and no letter spacing.
- Nothing is smaller than 13sp. Names on the five-across Essentials and Icons pages are 14sp.
- Long Catalan names wrap and hyphenate; they are never cut off with "…" on a card.

Lessons from the current fonts that still apply:

- Bundle one static file per weight. Declaring one variable file at several weights makes them all draw the same.
- Subset to Latin and Latin Extended-A, keep `l·l`, `’`, `«»` and `kern`, `liga`, `ccmp`, `mark`, `mkmk` and `tnum`.
- Use tabular figures wherever numbers line up.

## 6. Shape, spacing and depth

Square enough to feel printed, soft enough to feel friendly. Never pills.

| Element | Corner | Photo inside |
|---|---|---|
| Card, three columns | 8dp | 5dp |
| Card, two columns | 10dp | 6dp |
| Card, five across | 6dp | 4dp |
| Large cards, outing covers, region cards, view buttons, maps | 10dp | 6dp |
| Species card on its page, completed page | 13dp | 8dp |
| Buttons, filters | 12dp | — |
| Segmented tabs | 14dp, inner 11dp | — |
| Bottom sheet | 16dp, top only | — |
| Photo on a map | 8dp | 5dp |
| Tag | 6dp | — |

- Spacing stays on the 4dp grid: 4, 8, 12, 16, 24, 32. The page margin is 16dp. Sections are 32dp apart.
- The three-column grid has 8dp between columns and 10dp between rows; the two-column grid has 10dp and 12dp.
- The cream border around a photo is 5dp in three columns, 7dp in two, 9dp on the species page.
- Depth is one soft shadow under cards. Panels and buttons have none. In code this is a single shared elevation.
- The dashed line is 1.5dp, `ink` at 62% over the page. On the species page it is 2dp at 70%.

## 7. Cards and spaces

### 7.1 A species you have

- Square photo with a cream border, then the album number and the name on the same line.
- The photo is the user's own. The best one is used, not necessarily the first.
- An **Icon** has a dark card in light mode and a gold card in dark mode. It is the only variation. An Essential looks like any other card; its page is what makes it special.
- The two-column card adds the date it was found. No other badge, count, status or button goes on a card.

### 7.2 A species still to find

- Same size and position, so the page does not move when it is found.
- Dashed edge, no fill, silhouette, number and name.

### 7.3 Silhouettes

| What we have | How it is drawn |
|---|---|
| That exact species | Solid `silhouette` colour |
| A relative in the same genus, the family, or a typical animal of the group | Pale: 26% fill with a 1.3dp outline |
| Nothing closer than the class | The drawing for that animal group, also pale |

- There is never an empty space and never a label such as "similar silhouette" in the collection.
- The species page explains an approximate shape in one sentence, for example "The pale shape is approximate: it shows a close relative in the same genus."
- Screen readers hear "not found yet", not a description of the shape.
- An exact match can still be a bad drawing. Two giraffes had only a coat-pattern fragment. Check silhouettes by eye before publishing them.

### 7.4 The album number

Each species has its own number in its region's catalogue, given once and never changed or reused. The first numbering goes series by series, with close relatives together. A species added later takes the next free number and stands at the end of its series. The number is not a rank or a count, and it is never written as "195 of 798". A species outside the catalogue has no number. The rules are in `ui_architecture.md` §6.2.

## 8. Illustration

All illustration is flat vector shapes in a few colours. No generated images, outlines, textures or shading. The prototype's **The parts** section shows every piece, and [`design-exploration/source/art.js`](design-exploration/source/art.js) holds the shapes.

### 8.1 Region poster

One landscape per region in six layers. Layers not reached yet are pale shapes with a dashed edge.

| Species found in the region | Layer that fills in |
|---:|---|
| 1 | The sky |
| 10 | The horizon |
| 25 | Land and water |
| 50 | The foreground |
| 100 | The trees |
| 250 | The animals |

A caption says how many species are missing for the next layer. The poster never shows a percentage.

### 8.2 Rank emblem

One small round landscape that gains something at each rank: sun and ground, hill, tree, mountains, tent, eagle, sunrays. Where progress is shown, a ring around it fills towards the next rank. Colours are those in `art.js` at 85% saturation. Ranks not reached are grey.

### 8.3 Awards

A flat disc with one simple shape. Earned: filled. Not yet: dashed circle, shape at 55%, and the count, for example "3 of 5".

The awards are the Essentials and Icons pages of each region, ten of a series, four seasons, all five groups and old friends. Their rules are in `ui_architecture.md` §6.6.

### 8.4 Icons

Simple 1.7dp outline icons on a 24dp grid with round ends. Material Symbols are fine if they match that weight. Animal group marks reuse the existing group drawings.

## 9. Controls

- **Button:** full width, at least 52dp high. Main: filled with `button`. Secondary: 2dp outline. One main button per screen.
- **Segmented tabs:** for two or three exclusive views of the same thing. Selected is filled.
- **Filter:** text and a group mark in a row that scrolls sideways. Selected has a 2dp outline.
- **Round icon button:** 48dp, on `surface` when it floats over a picture.
- **Text link in a heading:** text plus a small chevron, 48dp high.
- **Bottom sheet:** for order and columns, and any other choice that does not deserve a screen.
- **Navigation bar:** aubergine, 86dp including the system inset. Three destinations with labels and a camera button in third place. The current one has brighter, bolder text and a short underline. The camera is a 64dp plain circle that rises 12dp above the bar.
- Every target is at least 48dp, even when the drawing is smaller.
- Pressing shows a ripple in the shape of the thing pressed.

## 10. Screens

Names are Catalan first, with English in brackets.

### 10.1 Records (Memories) — opens first

1. **One memory chosen for today**, with two or three to swipe between. A strip of the region's poster, a large photo with two smaller ones over its corner, a sentence and a line of detail.
2. Three buttons with counts: photos, places, outings.
3. Trips, as tall covers.
4. Just added: the three newest species.
5. One goal, with three species still missing.
6. Outings close to home with three sightings or more, as small covers.

The rank emblem at the top right opens the profile. With a small collection, trips are replaced by the user's outings.

Every sentence is built from stored facts: dates, places, counts, first sightings. The app never invents a mood, the weather or an event.

### 10.2 Sortida (Outing)

Large photo, name, dates, a sentence with the counts, the species that were new, a map when there were several places, then the photos day by day in rows of equal height. The names of everything seen follow each day, with new species in bold.

### 10.3 Trobada (Sighting)

Always dark. The photo at full width, all its photos as dots, then the species name, day and time, the user's note, whether the community has confirmed it, a map, the place, the outing it belongs to, and the user's other sightings of that species.

### 10.4 Espècie (Species)

- The region poster behind one large card.
- **Found:** the user's photo. Tapping turns the card over to show first date, place, times seen, places and family. The turn takes 550ms. The same facts are also available without turning the card. Below: every sighting, the months it was seen, a map, facts, text about the species, and a button for the reference photo.
- **Not found:** a dashed card with the silhouette, one sentence if the shape is approximate, how many were seen nearby this month, and a button that shows the reference photo.
- Facts are a short list: Icon or Essential, its series and progress, and conservation status when it is Near Threatened or worse. A missing fact is left out.

### 10.5 Col·lecció (Collection)

- One region at a time. Poster, region name, which opens the regions, and "48 species found of 798". The found number leads.
- Animal groups, each with the count found. Then All, Found and To find. Both rows stay visible while scrolling.
- Species in **series**, such as Waders or Marine mammals. Each series shows everything found, then only enough spaces to complete the row, and a "+23 to find" tile that opens the rest. This avoids a wall of blanks.
- Series with something found come first.
- **Tot el catàleg (The whole catalogue)** shows one small square per species, so all 798 fit on a few screens. Tapping a series jumps to it.
- Order: by series, most recently found, seen most often, name. Columns: three by default, or two.

### 10.6 Regions

A world map and one card per open region with its poster. Found regions are filled, open ones without sightings are dashed, and the rest are neutral. A region page shows its poster, the next layer, its Essentials and Icons as two pages of cards, the most advanced series and a map.

### 10.7 Mapa and Lloc (Map and Place)

Flat land and sea with the user's photos on it, grouped with a count when they are close. A list of places follows, each with the months the user has been there. A place page adds the species seen there most and its outings.

### 10.8 A prop (Nearby)

Species seen nearby this month that the user does not have, with **real photos**, because the aim is to recognise the animal. Species that belong to the current goal come first. Those the user already has are listed after. The number is how often a species was reported, and the text never calls it rarity.

Each reference photo shows its author and licence with it. The prototype has a single line at the bottom of the page, which is not enough.

### 10.9 Carnet (Profile)

Large emblem, rank, XP and what is left to the next rank, then all the ranks, three figures, the goal, awards and where the XP comes from. Statistics has species found over time, a table of groups by month, and the species seen most.

### 10.10 Celebration

It says what happened in this order: the photo, the name, the XP and its reasons, and what changed in the collection. The size of the moment decides the form:

| What happened | Form |
|---|---|
| First sighting of a species | Full orange page with the motion in section 11 |
| Several things at once, with at least one new species | One full orange page: how many new species, three of them as cards, the rest in words, the XP by reason and its total |
| Everything found before linking | One full orange page, shown once: species, sightings, eight photos, one poster per region, rank and XP |
| Several updates with no new species | A bottom sheet with a list: photo, name, what happened and XP, then the total |
| Another sighting of a species, a community confirmation, or an animal not identified yet | A bottom sheet over the current screen: photo, what happened, one sentence, XP, **Done**, and a link to the sighting |

- Only the first form has the long motion. The other pages fade in within 250ms.
- The card of a new species takes up to 28% of the height of the phone, so that its name, its XP and what changed fit under it. The strip of the landscape shows the height where the new layer is.
- An unidentified animal says that it will enter the album once its species is known.

### 10.11 Search

- A magnifier at the start of the animal groups in Collection. It stays visible while scrolling.
- It opens a page with the field focused. The field names the region it searches.
- It finds Catalan, English and scientific names, ignores accents and works offline. It ignores the filters of the page behind.
- Results are rows with a small card, the album number, the name with the matching part underlined, and the scientific name. If another name matched, that name is shown.
- Order: matching series, **Found**, **To find**, then up to three from **other regions** with their region. Names that start with the text come first.
- With no result it says so, and offers other regions or a shorter text.

### 10.12 First launch and no account

- No tour and no wall. The app opens on Records with the usual layout, all dashed: poster, one large space and two small ones.
- One main button links iNaturalist. A text link leads to creating an account there. Below, **In the meantime** leads to the albums and to Nearby.
- **Linking** asks for the username only and says three things: public observations are read, nothing changes on iNaturalist, and the copy stays on the phone. An error is written under the field, with an icon and a thicker edge.
- **Downloading** shows the real count and a bar on the same page. The rest of the app can be used. It ends in the summary of past sightings.
- **Collection without a location:** the first time it asks which album to open, with a button that finds the region. Later it opens the last known region and says so.
- An album with nothing found says "800 species to find", not "0 of 800".
- The profile shows the first rank and all the others in grey.

### 10.13 Empty, loading, offline and error

- **There is content:** one line on `surface` with an icon, a sentence and at most one action. The content stays.
- **There is none:** a heading, a sentence that says what will be here or what to do, and usually one button. No drawing and no apology.
- **Loading:** still shapes in `slot` with a sentence. No spinner and no shimmer.
- A found species whose photo is not on the phone keeps its solid cream card, with the drawing of its group on `cardRule`. It never becomes dashed.
- A silhouette that is not on the phone is replaced by the drawing of its group.

### 10.14 Dades d'iNaturalist (iNaturalist data)

The one place that explains how recent the data is, opened from the profile and Settings. It also leads to the sightings that are not in the album. It shows the state in words, the date, one button to update or retry, and the counts: public, confirmed and waiting. Records shows a line leading here only after seven days without an update.

### 10.15 Sharing a sighting

- One step between the gallery and the official iNaturalist app. Before choosing, it says that the photos open there, that the user submits them there and that Wildlife publishes nothing.
- The chosen photos: one large and the rest in two columns. Under each, its date and whether it has a location. Each can be removed.
- A line warns only when no photo has a date, or none has a location, and says to add it in iNaturalist.
- Without iNaturalist, a sheet offers to install it or use the website, and says that there the photos must be chosen again.
- **On its way:** a panel above the memory in Records, with the first photo, one sentence and a link to iNaturalist. It can be hidden. It says "once you have submitted it", never that it was submitted.

### 10.16 What has no number, or is not in the album

- **Outside the catalogue:** a section after the last series, with solid cards without a number, and a link to it under the count. It is never part of the total.
- **Seen in a region without an album:** solid cards at the end of the regions page. They count in the user's history and enter the album when it opens.
- Both have a species page with the user's photo and the reason there is no number.
- **Not identified to species, and captive:** not cards. They appear at the end of their outing and together on the page **No són a l'àlbum (Not in the album)**, always with the reason. An animal without a species shows its scientific name in italics; a captive one has an outlined label.
- **A sighting without a photo** shows the silhouette and says that it has no photo. It never shows a reference photo as if it were the user's.

### 10.17 Where a sighting was

| Situation | What the sighting shows |
|---|---|
| Public | Small map, and that it is drawn within about 10 km |
| Approximate on iNaturalist | The map with a circle, and that iNaturalist publishes only an area |
| No public location | No map. The app cannot tell a private location from one that was never added, so it says it may be either |
| Hidden by the user | No map. It is hidden only on this phone, with a link to show it again |

**Fora del mapa (Not on the map)** lists the last three together. It opens from the map and Settings.

### 10.18 Configuració (Settings)

- Plain rows in groups: appearance, iNaturalist, this phone, Wildlife. No cards and no illustrations.
- The user chooses here the title to wear, among the ranks already reached.
- Unlinking and deleting open a sheet that says what disappears, what does not change on iNaturalist and whether it can be undone. The filled button keeps things as they are. The outlined one names the action: "Delete everything".

## 11. Motion

Motion answers the user or marks a discovery. Nothing moves on its own and nothing loops.

| Moment | Motion |
|---|---|
| Screen and state changes | 150–250ms fade |
| Turning the species card | 550ms |
| Celebration, 0.1s | The card settles from 24dp above with a slight scale, 500ms. It is straight, not tilted |
| 0.95s | The photo fills the silhouette from the bottom up, 800ms |
| 1.7s | Name and XP fade in, 400ms |
| 2.3s | What changed in the collection, 400ms |
| 2.7s | A new poster layer rises 30dp into place, 1s |

A tap skips to the end of the celebration. With reduced motion everything appears at once and the card changes sides without turning.

Screenshot tests hang if any animation loops forever, so a component that animates takes its progress as a parameter.

## 12. Words

- Catalan first, then Spanish and English. All text is in string resources from the first screen, with plural forms.
- Interface language and species names are separate. A species without a Catalan name shows its English name, then its scientific name. A missing name never blocks a Catalan interface.
- Short, plain sentences that speak to the user. Nothing apologises and nothing exclaims.
- Say what the user has before what is missing.

| Idea | Catalan | English |
|---|---|---|
| Home | Records | Memories |
| Collection | Col·lecció | Collection |
| Nearby | A prop | Nearby |
| Outing, sighting, species | Sortida, trobada, espècie | Outing, sighting, species |
| Found, to find | Trobades, per trobar | Found, to find |
| Essentials, Icons | Imprescindibles, icones | Essentials, Icons |
| Awards | Distincions | Awards |

## 13. What is never shown

- **Encounter rarity**, until its data is reliable. No label, icon, colour, filter or order uses it.
- A percentage of a catalogue. Use counts, series and poster layers.
- "Similar silhouette" labels in the collection.
- A fact, name, photo credit or achievement that is not in the data.

Essential and Icon, conservation status, community confirmation and found or missing are four separate things. Never use one mark for two of them.

## 14. Accessibility

- 48dp targets and labels on every navigation item.
- Text grows with the system setting. Three columns become two at large sizes and one at very large sizes; the five-across pages become three. No sentence is cut off or has to be scrolled sideways.
- With large text, controls go one under another, and at very large sizes cards become rows with the photo on the left.
- In landscape the bar becomes a rail on the left and the grid has six columns, or four instead of two. A sighting and the celebration put the photo on the left and the text on the right.
- Screen readers hear the name, "found" or "not found yet", and "Icon" when it applies. Poster, emblem and progress have a text equivalent.
- Reduced motion is respected.
- Check outdoor reading in light mode on a real phone. This has not been done yet.

## 15. Drawing something new

Every screen and state in section 10 is drawn in the prototype and agreed. Large text and landscape are drawn for the main screens only; the others follow section 14. Anything else needs a drawing and the owner's agreement before it is built.

## 16. Checks before accepting a screen

1. Does the user's own photo or the animal lead?
2. Is everything dashed really still to come, and everything on a card really theirs?
3. Is it recognisably Àlbum in light **and** dark, without looking like a children's game?
4. Does it work with 24 species and with 900 sightings?
5. Does it work with ordinary phone photos: far away, dark, vertical?
6. Is every sentence true for this user's data?
