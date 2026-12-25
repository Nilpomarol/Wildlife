# Handoff — Àlbum design

**Date:** 25 December 2026
**Branch:** `design/album-matur`, made from `main` at `d082ef9`

## Prompt for the next session

Copy this into a new session opened in the repository:

```text
Implement the Wildlife "Àlbum" redesign, one step at a time. The design and every
decision are closed. The build plan is in docs/ui_architecture.md, section 11,
and I want you to start it: step 0, then step 1.

Before changing anything
- Run `git fetch` and `git status`. The branch is `design/album-matur`. The design
  work of 25 December 2026 may still be uncommitted in the main project folder. Work
  there, not in a new worktree or clone, until it is committed. If section 11 has no
  table of steps 0 to 10, you do not have the work: stop and tell me.
- Read, in this order: AGENTS.md, docs/design-exploration/HANDOFF.md,
  docs/ui_architecture.md sections 1 to 13, docs/style.md, and the parts of
  docs/Wildlife_prd.md, docs/progression_rules.md and docs/regional_catalogues.md
  that you need. The documents win over the prototype.

Step 0. Save the design
- Show me the list of files, then make one commit on `design/album-matur`: the
  documents, docs/design-exploration/ and catalogues/review/*_rarity_*.
- Leave out `.serena/`. Also leave out the new "Tasks" section in AGENTS.md until I
  tell you that it is mine. Check that no private data goes in.
- Ask me before pushing or opening the pull request to `main`.

Step 1. Catalogue, in three small changes that I review one by one
a) The 21 removals (list in 6.7, through catalogues/candidate_exclusions.yaml);
   one stored number per species, never changed or reused (6.2); the series, from
   docs/design-exploration/source/series.py; and a tool that never drops a species
   by itself. The species order in docs/design-exploration/source/d.json is the
   agreed first numbering, 1 to 798, 925 and 800. Compare your result with it.
b) The agreed rarity levels, from the `suggested` column of
   catalogues/review/<region>_rarity_review.csv, together with the bonus of 25, 75
   and 150. Today tools/catalogue/pipeline.py (`rarity_for`) calculates the levels
   again at each refresh, so it must stop overwriting the agreed ones. The amounts
   are in catalogues/progression.yaml and the app reads the generated
   GeneratedProgressionConfig.kt. Update progression_rules.md, its Catalan copy
   and the PRD.
c) Catalan names with their source, in the catalogue and the app: Catalan, then
   English, then scientific. The prototype has 590 of 798, 179 of 925 and 148 of
   800. Never invent a name. Give me the list of those still missing.

Rules
- Wildlife only reads from iNaturalist: no login, no tokens, no write calls. At
  most one request a second, and never send my name, email or the project's name.
- No rarity on any screen. Catalan first, texts never written in the code.
- Do not refresh the whole catalogue from the internet without asking me: it can
  change species, photos and descriptions that are already reviewed.
- Simple solutions and small changes that are easy to review. Explain things
  briefly and in plain words.
- Nothing is pushed or merged without asking me. The repository is public: no
  private data, and commits use GitHub's private email address. Never push the
  local `backup/*` branches or `rebuild/step-1` to `step-4`, `rebuild/merge-github-main`
  and `feat/navigation-architecture`: they contain an old email address.
- After each change: `python -m unittest discover -s tools -p "test_*.py"`, the
  Android unit tests and the debug APK (commands in HANDOFF.md). If my phone is
  connected, install the app on it. Say plainly what you could not check.
- Stop after each change, show me the result and wait for my OK before the next.

Start by telling me what you found in the repository and the file list for step 0.
```

## Where things stand

- **Done:** three rounds of prototypes, the direction, and the design documents.
- **Agreed on 25 December 2026:** every remaining screen and state. The rules are in `docs/style.md`, 10.10 to 10.18 and section 14.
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

## Decisions closed on 25 December 2026

| Question | Decision |
|---|---|
| Rarity XP: the bonus stays while the data is made reliable (decided 25 December 2026). How to fix the data? | The rule is agreed (`ui_architecture.md`, section 6.7). Decided: the levels of the three regions, the amounts (25, 75, 150) and the 21 entries that leave the catalogue. None of it is in the catalogue or the app yet; it belongs in the build plan |
| Four new awards and the single goal | Decided on 25 December 2026 after trying them on 22 public accounts: `ui_architecture.md`, section 6.6 |
| What separates two outings, and how is "home" found? | Decided on 25 December 2026: `ui_architecture.md`, section 6.1 |
| How do album numbers stay the same when a catalogue changes? | Decided on 25 December 2026: one stored number per species, never reused: `ui_architecture.md`, section 6.2 |

Details are in `ui_architecture.md`, section 6.

## Problems to know about

- **Catalan names:** the catalogue has 15 for 3,639 species. The prototype got more from iNaturalist: 592 of 800 in the Mediterranean, 185 of 931 in East Africa and 159 of 813 in the Caribbean.
- **Silhouettes:** two giraffes have a piece of coat pattern instead of an animal in PhyloPic. The prototype replaces them. Nobody has checked whether the app shows them. Some whales and dolphins fall back to a very general shape.
- **Notes and place names** are not in the app's data yet.
- **Reference photos in Nearby** must show author and licence with each photo. The prototype does not.
- **Possible missing work:** on 24 December 2026 the owner's phone had a build newer than anything on GitHub. Its code was not found on the first PC. On 25 December 2026 the local branches of the second PC were compared with GitHub: all their code is there. Its `backup/` and older `rebuild/` branches are earlier copies from before the change of commit email, so never push them.

## The prototype

`wildlife-album-matur.html` is one file and needs internet for photos, silhouettes and fonts. To change it, edit the files in `source/`:

| File | Contents |
|---|---|
| `art.js` | Posters, rank emblems, award badges |
| `model.js` | Sample collection, XP rules, awards, goal, album numbers |
| `near.js` | Nearby species shown in the sample |
| `ui.js`, `ui2.js` | Screens |
| `ui3.js`, `ui3.css` | Search, first launch, empty, offline, data status, other celebrations |
| `ui4.js`, `ui4.css` | Sharing, special cases, locations, settings, large text, landscape |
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

The check takes under a minute and needs Google Chrome; set `CHROME` if it is not in the usual folder. The only expected warnings are the small `tile have` cards in the celebrations (`cel`, `big` and `lan`), which are decorative. To save pictures of a section in the temporary folder, under `wildlife-prototype/shots`:

```powershell
node docs/design-exploration/source/shot.mjs "home|tab=home&th=dark|1500|1100"
```

`tab` can be `home`, `col`, `reg`, `sp`, `mem`, `map`, `me`, `cel`, `sea`, `first`, `emp`, `off`, `sha`, `odd`, `loc`, `set`, `big`, `lan`, `kit` or `try`. Other settings: `per=mat` or `spa`, `th=light` or `dark`, `lang=ca` or `en`, `size=pixel` or `small`.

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
