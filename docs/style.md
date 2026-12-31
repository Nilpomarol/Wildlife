# Wildlife UI Style Guide

**Status:** Agreed by the product owner on 24 December 2026. Every screen has it since 26 December 2026.
**Style name:** Àlbum
**Reference:** [`design-exploration/wildlife-album-matur.html`](design-exploration/wildlife-album-matur.html), with the **Softer** setting and the **Front page** home
**Implementation contract:** [`ui_architecture.md`](ui_architecture.md)

## 1. How to use this document

- Product truth is in [`Wildlife_prd.md`](Wildlife_prd.md). This document decides how things look and behave. `ui_architecture.md` decides how they are built.
- If the prototype and this document disagree, this document wins. The prototype is a picture of the intent; its **Before** setting, Gallery home and Places home were not chosen.
- Sample counts, dates, notes and people in the prototype are invented. Never copy them into the app.
- The prototype loads photos and silhouettes from the internet. Open it online.
- A screen or state that is not in §10 needs a drawing and the owner's agreement first. See §15.

**The previous look**, called Ranger's Journal in the code, is deleted. Its rules are in git: `git show d082ef9:docs/style.md`. The images in `docs/assets/` and `docs/reference/` belong to it and are no longer references.

## 2. Direction

> A premium naturalist's collection album: distinctive, mature and rewarding, with some charm.

In order of importance, the app shows the animals the user has seen, what they have and lack in each region, and what they can find nearby. Outings and trips are a record of the past, not the centre of the app.

Five ideas carry the look. Everything else stays quiet.

1. **A frame is something collectible: a species.** With your own photo it is yours. Nothing else has a frame (§7.5).
2. **A dashed line is something still to come.** Species and undiscovered regions use it, and nothing else does.
3. **Each region is an album** with its own page colour and its own landscape poster.
4. **The landscape fills in** as you find species, so early progress shows long before a percentage would.
5. **Large condensed lettering** gives the pages their voice. Photos give them their colour.

Avoid:

- postage stamps, perforated edges, postmarks and passport motifs. A version like that was made and rejected. The stamp of an Icon or an Essential (§7.1) is a plain label;
- beige or brown pages, and loud ones. The soft yellow, clay and green pages are the identity. They are backgrounds, so they stay softer than the photos;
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
| `cardNumber` | Album number on a card | `#8A3518` | `#8A3518` |
| `cardRule` | Lines on the back of a card | `#EFDCB4` | `#E0CAA0` |
| `button` / `onButton` | Main action, selected tab | `#451C43` / `#FFF5DC` | `#E2BA62` / `#261829` |
| `confirmed` (text / strip) | Research grade | `#3B6200` / `#DDEBB5` | `#B4DB72` / `#34421F` |
| `waiting` (text / strip) | Needs identification | `#6E4C00` / `#FFE29A` | `#F6C95A` / `#4D3A17` |
| `casual` (text / strip) | Casual | `#564B58` / `#E3DAE0` | `#CFC4CF` / `#443847` |
| `problem` (text / strip) | What failed, and what deletes something | `#9A1B1E` / `#F9D3C8` | `#FFA79A` / `#58221F` |
| `nav` | Navigation bar | `#2B102A` | `#2A1B2C` |
| `navIdle` / `navActive` | Its labels and icons | `#D9B9C4` / `#FFEABD` | `#CFAEA2` / `#F7E6C4` |
| `silhouette` | Silhouettes | `#3A1838` | `#C9986F` |
| `map` (`MapColors`) | Everything on a map: land, sea, forest, parks, names, the four steps of species found (`found`) and the five of what other people see (`seen`), and the mark of the user (`own`) | Pale, in `AlbumColor.kt` | Dark, in `AlbumColor.kt` |

Cards stay cream in dark mode. They are the brightest thing on the page, like photos in an album under a lamp.

### 3.2 Page colours, one set per region

A page about one region, one of its species, an outing or a place has the colours of its own region. Every other page, with Nearby and the bar, has the colours of the region where the phone is. Without a location, or in a region without an album, they are those of the latest sighting; before the first one, the Mediterranean set. The app reads the location it already has: it never asks for it only to choose a colour.

| Role | Use | Mediterranean light | Mediterranean dark | East Africa light | East Africa dark | Caribbean light | Caribbean dark | Temperate Europe light | Temperate Europe dark | Southern Africa light | Southern Africa dark |
|---|---|---|---|---|---|---|---|---|---|---|---|
| `page` | Background | `#EFD9A4` | `#1C111F` | `#E8C9B1` | `#21130F` | `#C3D9CF` | `#0F1D1E` | `#D5D8B2` | `#171B0F` | `#D8CADD` | `#14142A` |
| `surface` | Quiet panels | `#FBF3E0` | `#30202F` | `#FBF3E0` | `#38231B` | `#FBF3E0` | `#1D3332` | `#FBF3E0` | `#2B311D` | `#FBF3E0` | `#262745` |
| `slot` | Behind a loading photo, empty large card | `#E5CB8E` | `#291B2B` | `#DDB99E` | `#2F1E18` | `#B3CDC1` | `#182B2A` | `#C6CB9F` | `#242A18` | `#CABACF` | `#1F2039` |
| `line` | Dividers only, never text or a control edge | `#CDB073` | `#46314A` | `#C5A189` | `#523829` | `#97B5A8` | `#2F4B48` | `#AAB183` | `#434B2D` | `#AF9CB7` | `#3C3E62` |
| `inkSoft` | Secondary text | `#5B3056` | `#D3BBA9` | `#54294F` | `#D3BBA9` | `#4F2A4B` | `#D3BBA9` | `#4F2A4B` | `#D3BBA9` | `#4F2A4B` | `#D3BBA9` |
| `number` | Numbers written on the page | `#6E2A12` | `#E2BA62` | `#6E2A12` | `#E2BA62` | `#6E2A12` | `#E2BA62` | `#6E2A12` | `#E2BA62` | `#6E2A12` | `#E2BA62` |
| `accent` | Bars and filled marks, not text | `#A03A17` | `#E2BA62` | `#84351A` | `#E2BA62` | `#8E3B1D` | `#E2BA62` | `#8E3B1D` | `#E2BA62` | `#8E3B1D` | `#E2BA62` |

Orange-red is for the add button and the charts. Text uses `number`, which is darker and calmer.

Temperate / Boreal North America takes its blue from the river in its poster. The light page, slot and line are `#CCDDE8`, `#B9D0DE` and `#8DAABD`. The dark page, surface, slot and line are `#142330`, `#23394A`, `#1B2F3F` and `#3C566A`. Other colours use the shared Mediterranean values. Its celebration uses `#234A60` for the page, `#396179` for the light and `#172F40` for panels.

Temperate East Asia takes its dawn rose from the winter sunrise reflected on the river in its poster. The light page, slot and line are `#E8CCD0`, `#DCBAC0` and `#C49CA4` (with `inkSoft` `#4F2A4B`, `number` `#6E2A12` and `accent` `#8E3B1D`). The dark page, surface, slot and line are `#23131A`, `#3A212B`, `#301B24` and `#543341`. Its celebration uses `#732D3D` for the page, `#8B4051` for the light and `#4A1925` for panels.

Boreal Europe uses the palette supplied with its poster. The light page, slot and line are `#CBDFE9`, `#B6CDDD` and `#8FA7C2`, with `inkSoft` `#354D64`, `number` `#723018` and `accent` `#8C371B`. The dark page, surface, slot and line are `#101E2B`, `#1C3445`, `#172B3B` and `#355368`. Other colours follow the Mediterranean palette.

Eastern Europe / Steppe uses the palette supplied with its poster. The light page, slot and line are `#F5EACF`, `#E8D8AE` and `#BFA671`, with `inkSoft` `#49472C`, `number` `#6C311F` and `accent` `#8E321A`. The dark page, surface, slot and line are `#132427`, `#233A39`, `#1A2F30` and `#49645A`. Its celebration uses `#245558` for the page, `#48786C` for the light and `#1B3336` for panels. Other colours follow the Mediterranean palette.

Siberia and Boreal Asia takes its winter ice blue from Lake Baikal in its poster. The light page, slot and line are `#D2DEED`, `#BFCFE4` and `#98B0CE`, with `inkSoft` `#394766`, `number` `#712B18` and `accent` `#913518`. The dark page, surface, slot and line are `#101D33`, `#223553`, `#1A2944` and `#425E80`. Its celebration uses `#295179` for the page, `#386E95` for the light and `#162F50` for panels.

Maghreb and Sahara uses the palette supplied with its poster. The light page, slot and line are `#F8E5C8`, `#F0D1AD` and `#C89472`, with `inkSoft` `#60404A`, `number` `#792E22` and `accent` `#913317`. The dark page, surface, slot and line are `#24182C`, `#3A2339`, `#301D32` and `#71435A`. Other colours follow the Mediterranean palette.

Sahel uses the palette supplied with its poster. The light page, slot and line are `#F6E9CE`, `#EAD5AD` and `#BF9365`, with `inkSoft` `#50403B`, `number` `#712A1C` and `accent` `#913A16`. The dark page, surface, slot and line are `#171A2A`, `#283044`, `#212637` and `#516578`. Other colours follow the Mediterranean palette.

West / Central Tropical Africa uses the palette supplied with its poster. The light page, slot and line are `#E2EBD4`, `#CDDDBF` and `#8BAB83`, with `inkSoft` `#314D40`, `number` `#723318` and `accent` `#8B3216`. The dark page, surface, slot and line are `#0B2029`, `#16353B`, `#0F2B32` and `#3D6764`. Its celebration uses `#195952` for the page, `#368570` for the light and `#122F38` for panels. Other colours follow the Mediterranean palette.

`heat` has four steps, from a few to many, for the table of groups by month. Light: `#F3DFBD`, `#DFAB87`, `#9F4A2A`, `#5F2814`. Dark: `#5D3340`, `#8A4A35`, `#D99440`, `#FBD77C`. The number is always written on top, in `ink` on the first two and in `onButton` on the others.

`chart` has five colours for different things in one chart, always in this order. Light: `#A03A17`, `#2A78B0`, `#C48A00`, `#7A3E9E`, `#7C9E2C`. Dark: `#C44E2A`, `#4AA3D0`, `#BF8F1E`, `#9A5CC4`, `#84AE3A`. Neighbours, also around a ring, can be told apart by colour-blind people. A thing keeps its colour whatever its number is, and its name and number are always written next to it.

### 3.3 Landscape colours

The landscapes are pictures with their own colours, the same in both themes. A layer still to come keeps its shapes and its light in one quiet tone, `toCome`: from `#B7A3A4` to `#F6EAD2` in light, and from `#1C1624` to `#7D6C8A` in dark.

A new region needs its page colours here and its six pictures before its album opens. Choose a page colour clearly different from its neighbours, then check every text role on it.

### 3.4 Special surfaces

| Surface | Background | Text | Number or accent |
|---|---|---|---|
| Completed Essentials or Icons page | `#2B102A` light, `#120613` dark | `#FFEABD` | `#F8C64E` |
| Sighting, in both themes | `#190A1A`, panels `#351C34`, lines `#523450` | `#FFEABD`, secondary `#DCBCA6` | `#F8C64E` |
| Celebration in the Mediterranean, in both themes | `#74501A`, light `#8F6828`, panels `#4A300A` | `#FFF5DC` | `#F8C64E` |
| Celebration in East Africa | `#7A3520`, light `#934730`, panels `#4F1E10` | `#FFF5DC` | `#F8C64E` |
| Celebration in the Caribbean | `#1F5A54`, light `#2F7068`, panels `#123C37` | `#FFF5DC` | `#F8C64E` |
| Celebration in Temperate Europe | `#4C5A24`, light `#606F33`, panels `#2E3812` | `#FFF5DC` | `#F8C64E` |
| Celebration in Southern Africa | `#4A3A6E`, light `#5F4E86`, panels `#2E2249` | `#FFF5DC` | `#F8C64E` |
| Celebration in Temperate East Asia | `#732D3D`, light `#8B4051`, panels `#4A1925` | `#FFF5DC` | `#F8C64E` |
| Celebration in Temperate / Boreal North America | `#234A60`, light `#396179`, panels `#172F40` | `#FFF5DC` | `#F8C64E` |
| Celebration in Boreal Europe | `#1F5061`, light `#286D78`, panels `#142F48` | `#FFF5DC` | `#F8C64E` |
| Celebration in Eastern Europe / Steppe | `#245558`, light `#48786C`, panels `#1B3336` | `#FFF5DC` | `#F8C64E` |
| Celebration in Siberia and Boreal Asia | `#295179`, light `#386E95`, panels `#162F50` | `#FFF5DC` | `#F8C64E` |
| Celebration in Maghreb and Sahara | `#81384B`, light `#BD593C`, panels `#47233B` | `#FFF5DC` | `#F8C64E` |
| Celebration in Sahel | `#215264`, light `#347980`, panels `#222B41` | `#FFF5DC` | `#F8C64E` |
| Celebration in West / Central Tropical Africa | `#195952`, light `#368570`, panels `#122F38` | `#FFF5DC` | `#F8C64E` |
| New rank | `#3A1838`, light `#5A2B53`, panels `#220A21` | `#FFF5DC` | `#F8C64E` |
| Finished list, its celebration | `#E2B049`, light `#F0C767` | aubergine | clay |
| Camera button | `#C14C25` | `#FFF5DC` | — |
| Rarity: uncommon, rare, very rare | `#24756A`, `#2F6FC4`, `#8A3FB5` | `#FFF5DC`; the colour of the card for the edge of a leaf | — |

The frame of an **Icon** is gold: `#D99A1C` in light mode, `#F8C64E` in dark mode, on a completed page and in a celebration. The frame of an **Essential** is clay, `#B5482A`.

### 3.5 Rules

- Text needs a contrast of at least 4.5 on every page colour, in both themes. The tables above meet it.
- Colour never carries meaning alone. Found and missing also differ by photo or silhouette and by solid or dashed edge; an Icon and an Essential are also named on their page and to screen readers.
- Gold means a completed page, an Icon, an award with all its stars, one of the last two ranks, or the main action in dark mode. Do not use it as decoration.

## 4. Themes

Light, dark and follow system, with follow system as the default. Both are complete designs. Switching at sunset and sunrise can come later.

One screen looks the same in both themes: the celebration.

## 5. Type

| Voice | Family | Use |
|---|---|---|
| Display | **Sofia Sans Extra Condensed** | Titles, species names on cards, numbers, buttons |
| Text | **Sofia Sans** | Everything that is read as a sentence, labels, controls |

Both are on Google Fonts under the SIL Open Font License. Two families only. They replace Eczar, Barlow and IBM Plex Mono.

Sizes in sp, for a 412dp phone. The smaller value is for a 360dp phone.

| Style | Family, weight | Size | Line height | Use |
|---|---|---|---|---|
| `celebration` | Display 700 | 62 / 46 | 0.90 | Title, XP and new rank in the celebration |
| `pageTitleLarge` | Display 700 | 50 / 44 | 0.95 | Outing, place, profile |
| `pageTitle` | Display 700 | 40 | 0.98 | Other pages |
| `memoryTitle` | Display 700 | 41 / 36 | 0.97 | The headings of the first launch |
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
- Nothing is smaller than 13sp.
- Long Catalan names wrap and hyphenate; they are never cut off with "…" on a card.

Lessons from the current fonts that still apply:

- Bundle one static file per weight. Declaring one variable file at several weights makes them all draw the same.
- Subset to Latin and Latin Extended-A, keep `l·l`, `’`, `«»` and `kern`, `liga`, `ccmp`, `mark`, `mkmk` and `tnum`.
- Use tabular figures wherever numbers line up.

## 6. Shape, spacing and depth

Square enough to feel printed, soft enough to feel friendly. Never pills.

Three sizes of corner:

| Corner | For |
|---|---|
| 4dp | A photo inside a frame, and small marks |
| 8dp | Cards, photos without a frame, panels and maps |
| 12dp | The card of a species page, buttons, filters, tabs and the top of a sheet |

- Spacing stays on the 4dp grid: 4, 8, 12, 16, 24, 32. The page margin is 16dp. Sections are 24dp apart.
- A grid has 8dp between columns and 10dp between rows. The regions to pick, in two columns, have 10dp and 12dp.
- The frame of a species is 4dp, and 7dp on the species page.
- Photos are 4:3, because most photos of animals are horizontal. On a page of cards they are 3:2, to see more of them. Only the small photos of a list are square.
- Depth is one soft shadow under framed cards. Photos, panels and buttons have none. In code this is a single shared elevation.
- The dashed line is 1.5dp, `ink` at 62% over the page. On the species page it is 2dp at 70%.

## 7. Cards and spaces

### 7.1 A species you have

- 4:3 photo in a solid cream frame, then the album number and the name on the same line.
- The photo is the user's own. The best one is used, not necessarily the first.
- An **Icon** has a gold line in its frame and an **Essential** a clay one: 3dp, 2dp on the small photos of a list and 4dp on the large card. The card stays cream. Decided by the owner on 27 December 2026, instead of the dark card of an Icon.
- A found Icon or Essential also keeps the **stamp** of its celebration, a little crooked, over the top right corner of its card: a **crown** on gold for an Icon and a **star** on clay for an Essential. The large card of the home and of the species page has the icon and the word, without the exclamation mark of the celebration. The other cards have only the icon, 24dp. The photos of a list and the sightings have none. Decided by the owner on 30 December 2026.
- **Rarity** is always at the **bottom right**, and never in the stamp, so that the two cannot be mixed up. An **uncommon** species has one leaf, a **rare** one two and a **very rare** one three, each level in its own colour (§3.4), so that the colour is not the only sign. A common species, and one without a reviewed level, has none. The leaves are on the photo of a card, 16dp, or 11dp on the small photo of a list. A large card has a pill in the same corner of its photo, filled with the colour of the level, with the leaves and the name. For a common species it is cream and has only the name. A leaf is a simple shape with one line in the middle. Screen readers hear the level. Decided by the owner on 30 December 2026, instead of white diamonds.
- The two-column card adds the date it was found, and in Animals also how many times. On the page of a place, how many times is a small label on the photo. Apart from the stamp, no other badge, count, status or button goes on a card.

### 7.2 A species still to find

- Same size and position, so the page does not move when it is found.
- Dashed edge, no fill, silhouette, number and name. Never a photo, except in Nearby (§10.8). The edge of an Icon and an Essential has the colour of its frame. It has no leaves and no stamp, which is earned by finding it.

### 7.3 Silhouettes

| What we have | How it is drawn |
|---|---|
| That exact species | Solid `silhouette` colour |
| A relative in the same genus, the family, or a typical animal of the group | Pale: 26% fill with a 1.3dp outline |
| Nothing closer than the class | The drawing for that animal group, also pale |

- There is never an empty space and never a label such as "similar silhouette" in the collection.
- The card of the species page says what an approximate shape is, for example "Shape of a close relative".
- Screen readers hear "not found yet", not a description of the shape.
- An exact match can still be a bad drawing. Two giraffes had only a coat-pattern fragment. Check silhouettes by eye before publishing them.

### 7.4 The album number

Each species has its own number in its region's catalogue, given once and never changed or reused. The first numbering goes series by series, with close relatives together. A species added later takes the next free number and stands at the end of its series. The number is not a rank or a count, and it is never written as "195 of 798". A species outside the catalogue has no number. The rules are in `ui_architecture.md` §6.2.

### 7.5 What has no frame

What is collected is the species, not each sighting. So these are a photo with round corners and its text under it, on the page: a sighting, an outing, a region and a small photo in a list. The card on top of a page, and a photo with a note, hold their text on a panel: §10.2 and §10.3. On the home and in Animals a species has no number, because its page mixes regions.

### 7.6 Carousels

A few cards of a longer list, in one row that moves sideways, with the next card partly in view. All its cards have the same height. On the home, a species has one line for its name, without its number, and one for the day; what does not fit ends in an ellipsis, and screen readers get the whole name. With large text the cards are wider, but the next one always shows. The heading above it leads to the whole list when there is one. Some carousels have at most six cards and end in one more that says "Show all".

## 8. Illustration

All illustration is flat vector shapes in a few colours. No generated images, outlines, textures or shading. The prototype's **The parts** section shows every piece, and [`design-exploration/source/art.js`](design-exploration/source/art.js) holds the shapes.

### 8.1 Region poster

One illustrated landscape per region, with something typical of it, in six layers: a cove of the Costa Brava, the savanna at the foot of Kilimanjaro, a bay with the Pitons, an autumn valley with red deer, a sunset in the Okavango delta. Layers not reached yet are there in one quiet tone (§3.3), pale in light and plum in dark. Every place shows the same picture, cropped on both sides or above and below when it needs to be.

| Species found in the region | Layer that fills in |
|---:|---|
| 1 | The sky and the sun |
| 10 | The mountains |
| 25 | Land and water |
| 50 | The trees |
| 100 | The animals |
| 250 | The plants in front |

The invertebrates found in the region count too, although its catalogue does not list them. A caption says how many species are missing for the next layer. The poster never shows a percentage.

### 8.2 Rank emblem

A round emblem with a drawing for each rank, chosen by the owner on 30 December 2026 instead of the small landscapes. First come the tools, then a trace, then the animals. The field is one flat colour, and the metals of the edge only go up.

| Rank | Drawing | Edge |
|---|---|---|
| Turista | Binoculars | Stone |
| Explorador/a | Compass | Leaf green |
| Naturalista | Swallow | Teal |
| Rastrejador/a | Paw print | Bronze |
| Guarda de camp | Owl | Silver |
| Guarda major | Stag | Gold |
| Guarda de llegenda | Golden eagle | Bright gold, with rays |

**Each rank has three levels**, and the last one only one. The frame says which: **I** is plain, **II** has a laurel, and **III** has the laurel, a star and an inner ring. It is never dashed, because a dashed line is something still to come. The frame is too quiet to be the only sign, so the name says it too: "Rastrejador/a II". Screen readers hear "Rastrejador/a, nivell 2".

Where progress is shown, a ring around it fills towards the next level. Ranks not reached are grey, with the plain frame. The animals are ones that can be in an album. The colours are `RankColors`.

### 8.3 Awards

A hexagonal badge with an animal or a landscape, unlike the round emblem and the square cards. At its lower edge it has three stars, filled as they are won.

- **No star yet:** no colour. The field is `surface`, the edge is `line` and the animal is pale.
- **One or two:** its own colour and a cream edge, with a dark line around it so that it can be read on a light page.
- **All three:** the edge is gold.
- **A region** has its landscape instead of an animal, and no colour of its own. Two of the six layers get their colours with each star.
- **Being won,** it changes on a page of its own (§10.10).

Under it go its name and how far the next star is, "4 of 10", or "Complete". A screen reader also hears "1 of 3 stars". The animals are PhyloPic silhouettes, CC0 or in the public domain. The stars, the levels and the rules are in `ui_architecture.md` §6.6.

### 8.4 Icons

Simple 1.7dp outline icons on a 24dp grid with round ends. Material Symbols are fine if they match that weight. Animal group marks reuse the existing group drawings.

## 9. Controls

- **Button:** full width, at least 52dp high. Main: filled with `button`. Secondary: 2dp outline. One main button per screen.
- **Small button:** the action of a panel, next to its title: an icon and one word, filled with `button`, 40dp high in a 48dp target.
- **Segmented tabs:** for two or three exclusive views of the same thing. Selected is filled, and the fill slides to the new one. 40dp high in a 48dp target.
- **Slim search field:** the same height, for finding by name.
- **Menu:** under its button, for one or two short lists of choices, each with an icon.
- **Filter:** text and a group mark in a row that scrolls sideways. The selected one has its text and mark in `accent`, and a 2dp line under them so that colour is not the only sign.
- **Round icon button:** 48dp, on `surface` when it floats over a picture.
- **Text link in a heading:** text plus a small chevron, 48dp high.
- **Bottom sheet:** for longer choices that do not deserve a screen.
- **Navigation bar:** aubergine, 86dp including the system inset. Home, Animals, Regions and Nearby, with labels, and a round 52dp "+" button in the exact centre that adds a sighting. The current one has brighter, bolder text and a short underline. Nothing rises above the bar.
- Every target is at least 48dp, even when the drawing is smaller.
- Pressing shows a ripple in the shape of the thing pressed.

## 10. Screens

Names are Catalan first, with English in brackets.

### 10.1 Inici (Home) — opens first

A landing page about the animals, agreed on 27 December 2026. Each block shows a few things and leads to the page that has the rest. Outings and trips are not on it.

1. **The map of the regions**, as a picture of the world with round corners, 320dp high, with the colours and edges of §10.6 and a small key over its lower right corner (under the map with large text), and the cards of the regions under it, the ones with more species found first, always with "0 of 925". It opens Regions. Settings can put one animal there instead of the map (§10.18).
   **One animal** in the large frame of the species page, with its photo, name, day, place and, on the photo, how rare the species is in that region. Without an exact place it says the region; without a reviewed level it says no rarity. The title of the page says why it is there: "2 years ago today", "This week, 2 years ago" (up to three days before or after), or else "Your latest species". It opens the species.
2. **How many species**, how many are new in 2026 (the year, not "this year"), and the last eight that entered. It leads to Animals.
3. **The regions**, as the same cards, when the page begins with the animal.
4. **The goal**, only as a count and a bar. It opens the page of the goal.
5. **To find nearby**: eight species of the last search, if it was in this month of the year. Its link says the distance and the month.

Parts 2, 3 and 5 are carousels (§7.6). Without a species yet, the landscape of the region takes the place of the animal.

**Old data or no connection** is a mark on the rank emblem, not a line on the page. The emblem opens the profile, which says it in words at the top.

The rank emblem at the top right of the four main pages opens the profile.

Every sentence is built from stored facts: dates, places, counts, first sightings. The app never invents a mood, the weather or an event.

### 10.1b Animals

Everything the user has seen, in any region, with one switch: **Species, Sightings, Map**. The title says how many there are of what is shown.

- **Species:** each one once, by the first time it was seen, with how many times when there are more.
- **Sightings:** every one, the newest first, also captive animals and those without a species. The place goes after the day. A captive animal says so in a small label on its photo.
- **Map:** the photos on a map of the whole page, with the places in a sheet over it (§10.7).

- **Cards** are compact: a 3:2 photo, one line for the name and one for the rest. The day has no year when the heading says it. Three in a row, or two; the choice is kept.
- **Finding:** a magnifier opens a slim field in the place of the filter. It finds any name of the user's own animals and ignores the filter, which cannot be seen then. Back or the cross closes it.
- **Filter** by animal group. Invertebrates have theirs. Plants and what has no group are "Others".
- **One menu** filters the species by rarity, as in a region (§10.5), groups by year or outing and has the columns. The name of an outing opens its page.
- The switch and the filter stay on top while the list scrolls, except with large text.
- The emblem has the same mark as the home when the data is old or there is no connection.

### 10.2 Sortida (Outing)

Agreed with the owner on 28 December 2026, from top to bottom:

1. **One card**, the same as on an observation: the best photo, which opens its observation, the name, the dates, and a strip that closes it with the numbers of observations, species and new ones. A number that is zero is left out.
2. **The new species**, as cards of the album, with number and name on one line.
3. **The places**, when there is more than one: a map and, in one line under it that moves sideways, their names, which lead to their pages. An outing in one place has no such part: the name on the card leads to it.
4. **Day by day.** The heading has the day, its date and, at the right, its place. An observation with a note is a card with its photo and the note. The others are square photos in three columns, with their name over the lower edge. One or two in a day fill the width. An Icon and an Essential have a line of their colour around the photo, as on their cards, and screen readers hear it.
5. **Labels on those photos** say that a species is new, that an animal is in captivity or has no species, and that there is no photo. What is not in the album is in its day, like the rest.

### 10.3 Observació (Observation)

One sighting, in the colours of its region. **Decided with the owner on 28 December 2026.** From top to bottom:

1. **One card**, chosen by the owner on 28 December 2026, with the corners of a card and the one soft shadow. No frame, because a sighting is not collected. It holds, from top to bottom:
   - **The photo**, in its own shape. One that is higher than wide is cut to a square. When another photo of the same sighting still does not fit, the same photo, blurred, fills the rest. "Primera observació" or "En captivitat" is a label at its top left, and the dots of several photos are at the bottom, or a number for more than six. The filled dot stretches to the next one with the finger. Touching it opens it whole on the screen, where a finger goes to the next and two enlarge it. Without a photo, the silhouette and the label "Sense foto".
   - **The name**, which opens the species, and the scientific name in italics.
   - **The day and the time**, in one small line, each with its icon.
   - **The state**, a slim strip across the card with the name iNaturalist gives it. A sentence follows only when the name does not say enough: in captivity, without a species, or casual. Colour, icon and name always go together: Grau de recerca, green with a seal; Necessita identificació, yellow with a question; Ocasional, grey with a notebook.
2. **The user's note.**
3. **Place:** its name is the heading of the map and opens it. See §10.17.
4. **The user's other sightings** of the species, as on the species page.
5. **Outing**, a panel with an icon.
6. **Obre-la a iNaturalist**, a secondary button with the bird of iNaturalist in its green. The bird is only for what opens iNaturalist.

### 10.4 Espècie (Species)

Agreed on 27 December 2026.

- **One large card** with the number, the names, the family after the scientific name, and one more line, which ends with how rare the species is in that region. Nothing goes behind the card. A tap opens the photo on the whole screen.
- **The stamp** of a found Icon or Essential is on the corner of the card, on both of its sides (§7.1). **Small labels on the photo** say Icon or Essential while it is still to find, with the edge of its frame, and the conservation status when it is Near Threatened or worse. A missing fact is left out.
- **The switch under it** turns the card over to the reference photo and back, in 550ms: "Your photo" or "Silhouette", and "Reference photo". Both sides have the same size, so nothing under the card moves. The reference photo is downloaded when the page opens, so it is there when the card turns.
- **The line of the card,** smaller than the scientific name (`credit`) on both sides: the first day and place on the user's photo, the author and licence on the reference photo, such as "Photo: Ann / CC BY", and "Shape of a close relative" or similar on an approximate silhouette.
- **Not found:** a dashed card with the silhouette, and no sentence about it. After a recent search, "14 observations · 25 km · December" goes under the switch.
- Then the series with its progress, which opens it, the sightings, those in other regions, the months it was seen, the map, the text in 4 lines with "Read more", and a button to the species on iNaturalist. A single sighting is a row across the page, not a small photo with nothing next to it.
- **The map** shows where the user has seen it, as a dot in `own` with a gold star, over where other people see it, as dots in five steps, from small and dull to large and strong. A step compares each place with the others of the same species, so that a common one also shows where there are most. A key under it says which is which, with one line of text at most. A switch over it chooses between all the observations of other people and the ones of the past year. It opens on the whole page when it is touched.

### 10.5 One region, in the tab Regions

One page has everything about a region, agreed on 27 December 2026. It replaced Collection and the page of a region.

- **The head:** the landscape of the region, and over its lower edge a panel with everything about it: the name, "129 of 925 species · 4 invertebrates · 3 outside the catalogue", the steps of the landscape with their numbers, and what is missing for the next one. The found number leads.
- **Totes les regions (All regions)**, a wide button with a map and an arrow under the panel, opens the page of the regions (§10.6), the only place to choose another one. There will be too many to show them here. A region starts from its top and keeps the filters, order and columns.
- Below, in this order: the **Icons** and the **Essentials**, each in a carousel with the found ones first, and **All the species**. Where they were found is on the map of Animals.
- All, Found and To find. Then search, the animal groups, each with the count of what the list shows, and the menu. Both rows stay visible while scrolling.
- Species in **series**, such as Waders or Marine mammals. Each series shows everything found, then only enough spaces to complete the row, and a "+23 to find" tile that opens the rest. A last tile, "Show less", closes it again. This avoids a wall of blanks.
- Series with something found come first. The arrow at the right of each heading, or a tap on the heading, closes the series and opens it again.
- **Cards or squares:** a switch beside "All the species" changes the same list. Squares show one small square per species, so the whole catalogue fits on a few screens. The filters and the search stay; the menu has only the rarity, because squares have one order and one width. Each series has its name, its count and its squares: found ones first, an Icon with a hole as well as its colour, then those outside the catalogue with only an edge, then those to find. A line at the top explains them. Tapping a series shows its cards.
- **One menu**, the same as in Animals, has the rarity, the order (by series, most recently found, seen most often, name) and the columns: three by default, or two. The columns are one setting for both pages.
- **Filter by rarity:** the four levels, each with its leaves, which is also where they are explained. More than one can be on, and none means all. It goes together with the group and with Found and To find, and the counts follow it. While it is on, a line under the groups has the levels and how many species there are, with a cross to clear it. Species without a reviewed level are not shown then.
- Names have one line, as in Animals.
- **Invertebrates** have their own series, such as Butterflies and moths, or Spiders and scorpions, and their own filter. The catalogues hardly have any, so a series appears with the first species found in it, and its heading says how many there are, "3 species", with nothing to find. Before the first of them, one sentence says that they are not part of the catalogue but count for the landscape. Their cards are like the others, without a number, and do not say "Outside the catalogue". They never change the total. Decided by the owner on 30 December 2026.

### 10.6 Regions

Agreed on 27 December 2026.

- **The map** fills the page. Its colour, in steps of violet, says how many species the user has found in a region: 0, 1, 25, 100 or 250 and more. Gold and clay are only for its lists. A region with a catalogue and nothing found has a dashed edge. A region with a complete list has the frame of its cards as an edge: gold for all the Icons, clay for all the Essentials, and only gold for both, as on a card. The edge is slim from far and grows as the map comes closer. Names show when the map is close enough for them. There will be about 24 regions, so nothing else goes on it.
- **Touching a region** opens a panel with its landscape, the species found and its Icons and Essentials as dots, which leads to its page. One without a catalogue says so. Until then a key says what the colours and the edges mean.
- **The list** is a sheet over its lower half. Pulled down, it leaves nearly the whole map. Each region has its landscape, its name, the species found and how many of its Icons and Essentials. The one where the phone is comes first and says "You are here", then those with something found, then the others.
- **Filters:** all, with finds and to start, when there are both.
- **Search**, over the map, finds a region or a species in every album (§10.11).
- Each region opens its page (§10.5).
- In landscape the list is on the right of the map.

### 10.7 Mapa and Lloc (Map and Place)

**Every map** is the same: pale land and sea (in dark, dark land in a clear blue sea, so that the coast always shows) with thin borders (in dark, of the colour of the sea), relief, forests, parks, rivers, main roads and towns, and few of each. More of them show as it comes closer, and the closest view is about 40 km. It says "© OpenStreetMap" in a corner, where no name is written, and its whole-view and where-I-am buttons are in another. Where the phone is is a blue dot, only after the user asks for it.

- **A sighting** is marked by the square of about 10 km it is in, with the name of the place, never by a point. A place that iNaturalist hides is a wide pale circle.
- **A small map** is 200dp high and does not move. Touching it opens the same map on the whole page.
- **Without internet** the whole world is there, less close, and the places of the user are there in full.

The map of Animals has the user's photos on it, each with a pale edge and the name of its place where it fits, and grouped with a count when they are close. The places on the visible part are in a sheet like the one of the regions, with "2 of 4" when some are outside it.

A place page has the same card as an outing, with its first observation and its numbers of observations, species and outings. Then the months the user has been there, a small map, the six species seen there most, with the rest on demand, and its outings, by date. How many times a species was seen there is on its photo, such as "×3", when it is more than one.

### 10.8 A prop (Nearby)

Agreed on 27 December 2026. Species seen nearby this month that the user does not have, with **real photos**, because the aim is to recognise the animal.

- **One line** under the title: "18 to find · Barcelona · 25 km · December". The town is there when the phone knows it.
- **The menu**, the same button as in Animals, has the distance (10, 25 or 50 km), "Search again" and what the order means. The animal groups, with their counts, stay visible while scrolling.
- The first animal has a photo across the page, wide and low (16:9). The others are in two columns, as compact as in Animals.
- **The edge:** each photo has the dashed edge of the space it would fill in the album, in the colour of an Icon or an Essential when it is one. Screen readers say which. A small label on the photo says "Goal".
- The species of the goal come first, then the most reported. The number is how often a species was reported, and the text never calls it rarity.
- Each photo shows its author and licence with it, on one line. The species page has all of it.
- **You already have these** is one carousel at the end, with the count.
- **The first time**, the landscape of the region, in pale grey, is over the text, except in landscape orientation.

### 10.9 Carnet (Profile)

- **One card on top:** the emblem (120dp) at the left, and at its right the name, the rank with its level and a bar with the XP and the next level. Three numbers that open their pages close it. Until the first sighting it says how to begin.
- **The name** is the iNaturalist username until the user writes another one. It stays on the phone. Tapping it opens a sheet with one field; an empty one goes back.
- **All the ranks** are on a sheet that opens from the emblem: one row for each with its three levels side by side and the XP where each one begins, the ones still to come in grey. The current rank is on a panel that says "Your rank", with the XP of its level in bold. With large text the emblems go under the name. There is no other title to wear: the card always says the real rank.
- **Two filled buttons** under the card: statistics and iNaturalist, with how recent the data is.
- **The goal** has the same bar as on the home, with its count, and its missing species slide sideways: six, and then "Show all".
- **Awards** slide sideways too, the ones with the most stars first and then the closest to the next.
- **The page of awards** has a section for each thing they are about: animals, regions, in the field and finds. Each award is always in the same place, and the page begins with how many stars there are.
- **A sheet explains each award:** what counts, what each of its three stars needs with a bar on the next one, the species that count, or the ones that are missing when the star is for a list, and a button to the region or the place.
- **Statistics:** species found over time, new species each year, the three days with the most new species, species by month, most seen species with their "×5", species seen only once, which have a page of their own, and where the XP comes from: a ring with the total inside and a list with every name and number.
- **Choosing a goal:** slim rows with a silhouette, the bar and the count. The silhouette is of a species of that very series, never the drawing of its animal group. The chosen one is on a card with a tick.

### 10.10 Celebration

It is a game, so this is the most playful place of the app. One thing happens at a time, each in its own way: first the species, then what makes it special, then the XP, then what changed (owner's decision, 28 December 2026). The size of the moment decides the form:

| What happened | Form |
|---|---|
| First sighting of a species | Full page: the date and "New species!", the framed card with its place, the XP and the region |
| A new Icon or Essential, with other things | Its own full page, as above, one after another, for **three at most**, the Icons first. The rest comes after them, in the form that it has by itself |
| Several things at once, with at least one new species | Full page: how many, a carousel with **all** of them that have no page of their own, the Icons and Essentials first, the XP, what else there was as pills, and the region |
| A list of Essentials or Icons is complete | Its own full page, after the previous one, on gold: all the cards of the list, dealt one by one, and its XP |
| A new rank | Its own full page, always the last, on aubergine: the ring of the old emblem fills up and the new emblem comes out of it. Under it, the rank before and the way to the next level |
| A new level of the same rank | No page: one panel with the emblem and "New level", on the last page or sheet about the sightings |
| Everything found before linking | Full page, shown once: how many species, some of them in a carousel, the regions with their count, and the rank with its bar |
| Several updates with no new species | A bottom sheet with a row for each: photo, name, icon of its state, what happened and XP. A row opens its observation. Then the total |
| Another sighting of a species, a community confirmation, or an animal not identified yet | A bottom sheet: a wide photo, name with the XP, day and place, its state and how many times it was seen as pills, **Done**, and **Open the observation** as a second button |

- **The background** is a deep version of the colour of the region, with a soft light behind the picture. Rays open only behind an Icon, an Essential, a finished list and a new rank.
- **The stamp.** An Icon or an Essential first arrives as any other. After a silence a stamp falls on its corner, the card shakes and takes its coloured frame. The stamp has the crown or the star (§7.1) and the name. In the carousel, small stamps fall on its Icons and Essentials at the same time. The phone vibrates briefly.
- **The leaves.** The level of an uncommon, rare or very rare species is at the bottom right of its photo. The leaves of a rare or very rare one fall one by one, after the stamp or, when there is none, after the silence and with more confetti.
- **The XP** is one large total. Its reasons are small pills with an icon, and the total grows with each one.
- **What changed** is one panel: the region, "11 of 798" and a bar that fills up. With several pages, each one adds only its own, so the bar goes on where the page before left it. Outside every region with a catalogue it says how many species the user has. The goal, when reached, is a panel under it, and so is a new level of the rank, also in the sheets.
- **Every earned award or star** has its own page after the sightings and any finished list, in its colour or the one of the region, completed badges and regions first. The badge lands as it was and changes before its star falls on it with the stamp's shake:
  - **New:** the colour opens from the middle, and there is confetti.
  - **Second star:** the star falls straight onto the badge, with confetti.
  - **All the stars:** a light runs around the edge and leaves it gold. Then come rays and gold confetti.
  - **A region:** the layers of its landscape get their colours one by one, from the sky to the front, and then the edge changes.
  Under it go the name, what was counted and how far the next star is.
- The button of a page only says **Continue**. It leads to the next page, or back to where the user was.
- An unidentified animal says that it will enter the region once its species is known.

### 10.11 Search

- One page, opened by the magnifier at the start of the animal groups of a region and by the search of the regions page. The field has the focus.
- Under the field a switch says where it looks: **the region** or **All regions**. It starts with the one the user came from. Without a region there is no switch.
- It finds Catalan, English and scientific names, ignores accents and works offline. It ignores the filters of the page behind.
- **Before writing:** "Opened recently", the last six species opened from the search, as rows like the results, or the list of regions. The first time there is only the sentence. The sentence about names is small and goes last.
- **Results** are rows with a small card, the album number, the name with the matching part underlined, and the scientific name. If another name matched, it goes first on the second line. "Icon" or "Essential" is written at the end of the row.
- Order: matching groups with their progress, **Found**, **To find**, then up to three from **other regions**, with "Show all" when there are more. Found and To find can be closed. Names that start with the text come first.
- The region is on the second line only when it says something: in all the regions, and in "other regions".
- **All regions:** matching regions come first. Each species comes once, with the regions that have it in their catalogue, or "Outside the catalogue".
- The words can go in any order. One wrong letter is forgiven, in words of four letters or more, only when nothing has that name; the page then says "Perhaps you meant".
- **Nothing found** is an empty page, centred, with a magnifier. It offers a shorter text, or a button to all the regions when something is there.

### 10.12 First launch and no account

- No tour and no wall. The app opens on Home: a title that says what is happening, and the whole landscape of the region **in pale grey until there is an account**. Under it, on the same panel, how the app works in three steps with icons: photograph an animal, share it on iNaturalist, fill your region.
- **On the landscape:** the name of the region, or a small button to find it. The app does not ask for the location when it opens.
- **The main button** links iNaturalist and has its icon. Under it, an outlined one opens a sheet that explains in three steps how to create an account on its website: the form, the confirmation of the email, and coming back to link it.
- Below are the regions in a carousel, each with "0 of 798", and a button to Nearby.
- **Linking** asks for the username only. Under the field, where to find it; an error takes that same place, so that nothing moves. A panel says three things with icons: public observations are read, nothing changes on iNaturalist, and the copy stays on the phone.
- **Is this you?** Before linking, a sheet shows the photo, the name and the number of observations of that account, because one letter can lead to another person. Nothing is saved until the user says yes.
- **Downloading** shows the real count and a bar on the same page, and the landscape takes its colours from left to right as it advances. The rest of the app can be used. It ends in the summary of past sightings. An account without observations has the landscape in colour.
- **Animals** without sightings shows the Icons of the region as silhouettes. **The profile** shows every rank, the ones to come in grey.
- **Regions without a location:** the page looks for the region of the phone by itself, and asks for the permission if it has none. Without it, it opens the last known region, or the one of the latest sighting, and says so. Only with neither does it ask which region to open, with a button that looks for it.
- The page of a region with nothing found says "800 species to find". The home always says "0 of 800".

### 10.13 Empty, loading, offline and error

A whole page with nothing in it has its icon, its heading and its sentence in the middle.

- **There is content:** one line on `surface` with an icon, a sentence and at most one action. The content stays. On the home it is a mark on the rank emblem (§10.1).
- **There is none:** a heading, a sentence that says what will be here or what to do, and usually one button. No drawing and no apology.
- **Loading:** still shapes in `slot` with a sentence, one of them large where the page begins with a large card. The species page has its own: its large card, with the sentence in place of the photo and two bars for the names, and the map. The card does not move when the species arrives. No spinner and no shimmer.
- A found species whose photo is not on the phone keeps its solid cream card, with the drawing of its group on `cardRule`. It never becomes dashed.
- A silhouette that is not on the phone is replaced by the drawing of its group.

### 10.14 iNaturalist

One page for the account and its data, opened from the profile, Settings and the warnings that the data is old.

- **The state**, under the account, on its colour, with its icon, its words, the date and its button: up to date in green, old in yellow, failed in red, updating in grey.
- **The account**, on top, is a card with its name, a button to its public profile with the iNaturalist icon, and three numbers: observations, confirmed and waiting. Waiting opens its list.
- Two rows lead to the observations that are in no region and to the ones about locations. A row with none does not show.
- Unlinking is a link at the bottom.
- After seven days without an update, the emblem on the home has a mark and the profile has a line leading here.

### 10.15 Adding an observation

- One step between the gallery and the official iNaturalist app.
- **Before choosing**, always: three steps on one panel, one under another, with a round icon each: choose the photos, submit them in iNaturalist, it enters your region. They end in the landscape of the region. It says that Wildlife publishes nothing, and why Android will ask to see the location of the photos.
- **The photos:** one large, and with more than one a row of small ones under it, which ends in a "+". Touching one shows it large. Each can be removed. One that is not the first has "Make it the first", because the first is the main one in iNaturalist. While they open, there are still shapes in `slot`.
- **The observation**, on one panel: the day and the time, and the place with its name and a small map. What no photo has is in the same panel in the yellow of `waiting`, with "You will have to add it in iNaturalist". When Android hides the location, it says so instead of saying that there is none, with a link to allow it.
- A line asks whether they are of the same animal when they are from different days or more than 1 km apart.
- **The main button** comes after everything else, and stays at the bottom when the page does not fit. It has the iNaturalist icon.
- Without iNaturalist, a sheet offers to install it or use the website, and says that there the photos must be chosen again.
- **On its way:** a panel under the large card of Home, with the first photo, one sentence and three steps: Shared, Public, In the region. Only the first has a tick, because iNaturalist does not say whether it was submitted. A button opens iNaturalist, and it can be hidden.

### 10.16 What has no number, or is in no region

- **Outside the catalogue:** a solid card without a number that says "Outside the catalogue", in its series and after the others. A series that the catalogue does not have gets its own heading, without a count. What has no series, such as a plant, is in a section after the last one. Invertebrates are not shown like this: §10.5. The count above says how many there are, and they are never part of the total.
- **Seen in a region without a catalogue:** only in Animals and in the profile. They count in the user's history and enter the region when it has one.
- Both have a species page with the user's photo and the reason there is no number.
- **Not identified to species, and captive:** not cards. They appear in their day of their outing, with a label, and together on the page **No són a cap regió (In no region)**, always with the reason. An animal without a species shows its scientific name in italics; a captive one has an outlined label.
- **A sighting without a photo** shows the silhouette and says that it has no photo. It never shows a reference photo as if it were the user's.

### 10.17 Where a sighting was

| Situation | What the sighting shows |
|---|---|
| Public | Small map, and that it is drawn within about 10 km |
| Approximate on iNaturalist | The map with a circle, and that iNaturalist publishes only an area |
| No public location | No map. The app cannot tell a private location from one that was never added, so it says it may be either |
| Hidden by the user | No map. It is hidden only on this phone, with a link to show it again. Since 28 December 2026 no page offers to hide one; this is for those already hidden |

Without a map, a panel with a crossed-out map says why.

**Ubicacions (Locations)** lists the last three together, each group with its icon and its reason. It opens from the map and the iNaturalist page.

### 10.18 Configuració (Settings)

- Plain rows with an icon in three groups: appearance, your data and Wildlife. No cards.
- **The theme** is chosen between three small pages with the landscape of the region: half and half for the one of the phone, light and dark. The chosen one has an edge, a tick and a bolder name.
- **Portada d'Inici (Top of Home)** chooses what the home begins with: the map of the regions, which is there at first, or the latest species, with the memories of §10.1.
- **Your data:** the iNaturalist page, whether the location is allowed, which opens the phone's settings, and the stored images, which can be freed.
- **What is not for the user**, the error report, is on a grey panel apart, with the code icon and "For testing only". In debug builds the panel also opens the map of the regions with complete lists, and every celebration of §10.10 with the user's own sightings, without storing anything.
- **Deleting is the last row, alone and in red.** Its sheet lists what is lost and what stays, and its red button works only after typing the word ESBORRA (DELETE).
- Unlinking and freeing images open a sheet that says what disappears and what does not. The filled button keeps things as they are, and the outlined one names the action.
- **Fonts i llicències (Sources and licences)** says what comes from each source and its licence. Each row opens its website.

## 11. Motion

Motion answers the user or marks a discovery. Nothing moves on its own and nothing loops.

| Moment | Motion |
|---|---|
| Screen and state changes | 150–250ms fade |
| The fill of a switch, sliding | 200ms |
| Turning the species card | 550ms |
| Celebration: a title, a number, a pill, a button | Pops, going slightly too far and coming back, 240–400ms |
| A card | Thrown from below, turning, and it lands straight, 600ms. Several land 130ms apart, turning to opposite sides |
| The photo | Fills the silhouette from the bottom up, 700ms, and a little confetti jumps |
| The stamp | 350ms of silence, falls from close to the eye in 220ms, the card shakes 350ms, more confetti, and the rays open |
| The leaves of a rare species | One every 260ms, from close to the eye |
| A new rank | The ring fills up while the emblem trembles, 1s; it shrinks to nothing and the new one comes out |
| Panels | Rise 32dp while their bar or disc fills up, 700ms |

`CelebrationScore` puts these one after another, so a page lasts only as long as what it has to say.

A tap skips to the end of the page, without vibration. A phone with little room scrolls by itself to what appears. With reduced motion everything appears at once and the card changes sides without turning.

Screenshot tests hang if any animation loops forever, so a component that animates takes its progress as a parameter.

## 12. Words

- **Region, never album.** The user sees regions: "In no region", "It will enter the region". Where that is not clear, "the catalogue of the region". "Outside the catalogue" stays for a species found in a region whose list does not have it. Album is only a word of the code and of these documents.
- Catalan first, then Spanish and English. All text is in string resources from the first screen, with plural forms.
- Interface language and species names are separate. A species without a Catalan name shows its English name, then its scientific name. A missing name never blocks a Catalan interface.
- Short, plain sentences that speak to the user. Nothing apologises, and only the celebration exclaims.
- Say what the user has before what is missing.

| Idea | Catalan | English |
|---|---|---|
| Home | Inici | Home |
| Animals, regions | Animals, regions | Animals, regions |
| Nearby | A prop | Nearby |
| Outing, sighting, species (texts call a sighting an observation since 28 December 2026) | Sortida, observació, espècie | Outing, observation, species |
| Found, to find (a species) | Trobades, per trobar | Found, to find |
| Essentials, Icons | Imprescindibles, icones | Essentials, Icons |
| Awards | Insígnies | Badges |

## 13. What is never shown

- **Encounter rarity** other than its leaves and its name (§7.1), and the filter of a region (§10.5) and of Animals (§10.1b), which the owner asked for on 30 December 2026. No order uses it. The XP also depends on it: a species that fewer people see gives more, and the app says so where it gives it.
- A percentage of a catalogue. Use counts, series and poster layers.
- "Similar silhouette" labels in the collection.
- A fact, name, photo credit or achievement that is not in the data.

Essential and Icon, conservation status, community confirmation and found or missing are four separate things. Never use one mark for two of them.

## 14. Accessibility

- 48dp targets and labels on every navigation item.
- Text grows with the system setting. Three columns become two at large sizes and one at very large sizes. No sentence is cut off or has to be scrolled sideways.
- With large text, controls go one under another, and at very large sizes cards become rows with the photo on the left.
- In landscape the bar becomes a rail on the left and the grid has six columns, or four instead of two. A sighting and the celebration put the photo on the left and the text on the right.
- Screen readers hear the name, "found" or "not found yet", and "Icon", "Essential", "rare" or "very rare" when it applies. Poster, emblem and progress have a text equivalent.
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
