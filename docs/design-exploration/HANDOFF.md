# Handoff — Àlbum design

**Date:** 24 December 2026
**Branch:** `design/album-matur`, made from `main` at `d082ef9`

## Prompt for the next session

Copy this into a new session opened in the repository:

```text
Continue the Wildlife redesign. First run `git fetch`, switch to the branch
`design/album-matur` and check that nothing here is unpushed or uncommitted
before you change anything.

Read, in this order: AGENTS.md, docs/design-exploration/HANDOFF.md,
docs/style.md, docs/ui_architecture.md sections 1 to 13, and the parts of
docs/Wildlife_prd.md that you need. Open
docs/design-exploration/wildlife-album-matur.html in a browser with internet.

The visual direction is agreed: Àlbum, with the Softer setting and the Front
page home. We are still in the design phase. Do not write app code yet.

Next step: draw the screens and states listed in docs/style.md section 15, in
the same prototype and the same style. Start with search in the collection,
first launch without an account, empty and offline states, and the other forms
of the celebration. Ask me about the open decisions in the handoff one at a
time, with your recommendation. When the designs are agreed, propose a build
plan and wait for my approval.
```

## Where things stand

- **Done:** three rounds of prototypes, the direction, and the design documents.
- **Not started:** any app code. The app still has the previous look.
- **Checked:** the prototype in light and dark, Catalan and English, large and small collections and two phone sizes, for layout, contrast and broken text. It has not been tried on a real phone or outdoors.

## What the owner decided

1. Phones only, Android. For the owner and some friends, so keep it simple and without servers.
2. Priorities: reliving sightings, then the collection, then nearby.
3. The favourite of the first three directions was Àlbum, made more mature.
4. The stamp version (`wildlife-album.html`) was rejected, both the stamps and its colours.
5. `wildlife-album-matur.html` was liked, "but maybe a bit less aggressive on the playful look (a bit)". The Softer setting is the answer to that, and it was accepted. It is deliberately still yellow: an earlier try that drifted to beige was undone.
6. The home is the Front page, not the Gallery or Places, and not a timeline.
7. Collection: three columns by default, two as an option.
8. Silhouettes stay, with generic shapes when there is no exact one. The approximation is explained on the species page, not on every card.
9. Outing, sighting and species are three separate things.
10. Catalan first. Light, dark and follow system.
11. No rarity on screen until its data is reliable.
12. Capture and sync stay as they are: photos are shared with the official iNaturalist app, and Wildlife only reads.

## Open decisions

| Question | Recommendation |
|---|---|
| The XP rules still give up to 300 XP for rarity, which is now hidden. Keep it? | Switch it off until the data is reliable. Totals will drop, because XP is recalculated |
| Four new awards and the single goal were shown as proposals. Accept their rules? | Accept the goal. Choose the awards after trying them on real accounts |
| What separates two outings, and how is "home" found? | Test a simple rule of distance and days on real accounts, then show the result |
| How do album numbers stay the same when a catalogue changes? | Store a number per species and give new species the next free one |

Details are in `ui_architecture.md`, section 6.

## Problems to know about

- **Catalan names:** the catalogue has 15 for 3,639 species. The prototype got more from iNaturalist: 592 of 800 in the Mediterranean, 185 of 931 in East Africa and 159 of 813 in the Caribbean.
- **Silhouettes:** two giraffes have a piece of coat pattern instead of an animal in PhyloPic. The prototype replaces them. Nobody has checked whether the app shows them. Some whales and dolphins fall back to a very general shape.
- **Notes and place names** are not in the app's data yet.
- **Reference photos in Nearby** must show author and licence with each photo. The prototype does not.
- **Possible missing work:** on 24 December 2026 the owner's phone had a build newer than anything on GitHub. Its code was not found on the first PC. If this PC has unpushed Wildlife commits or branches, report them before doing anything else.

## The prototype

`wildlife-album-matur.html` is one file and needs internet for photos, silhouettes and fonts. To change it, edit the files in `source/`:

| File | Contents |
|---|---|
| `art.js` | Posters, rank emblems, award badges |
| `model.js` | Sample collection, XP rules, awards, goal, album numbers |
| `near.js` | Nearby species shown in the sample |
| `ui.js`, `ui2.js` | Screens |
| `ui.css` | Look. The Softer rules are at the end, after `/* softer` |
| `shell2.js`, `shell2.css` | The page around the phones |
| `series.py` | The 36 series and which orders and families belong to each |
| `d.json`, `hero.json` | Sample data with photo and silhouette credits |

```powershell
python docs/design-exploration/source/build.py
```

```powershell
node docs/design-exploration/source/check.mjs
```

The check takes under a minute and needs Google Chrome; set `CHROME` if it is not in the usual folder. The only expected warning is `cel tile have` at 32 and 27 pixels, which are decorative. To save pictures of a section in the temporary folder, under `wildlife-prototype/shots`:

```powershell
node docs/design-exploration/source/shot.mjs "home|tab=home&th=dark|1500|1100"
```

`tab` can be `home`, `col`, `reg`, `sp`, `mem`, `map`, `me`, `cel`, `kit` or `try`. Other settings: `per=mat` or `spa`, `th=light` or `dark`, `lang=ca` or `en`, `size=pixel` or `small`.

## Building the app, for later

- Use Android Studio's own Java: set `JAVA_HOME` to its `jbr` folder. Then `.\gradlew.bat :app:testDebugUnitTest` and `.\gradlew.bat :app:assembleDebug`.
- Source folders are under `com/ecotracker/feasibility`, but the package is `com.wildlife.feasibility`.
- Screens can be drawn to pictures without a phone: `.\gradlew.bat :app:testDebugUnitTest --tests "*ScreenshotTest*" "-Proborazzi.test.record=true"`. They go to `app/build/screenshots/`.
- Tests that read JSON need Robolectric.

## How the owner likes to work

- Simple solutions and plain, short explanations.
- One step at a time, reviewing after each. No large changes that are hard to review.
- During the build, install the app on the phone after each step when it is connected.
- Nothing is pushed or merged without asking. The repository is public: no private data, and commits use GitHub's private email address.
