# Handoff — Àlbum redesign

**Date:** 26 December 2026
**Branch:** `album/step-9-rest`. It has all the work from step 0 to step 9, on top of `main` at `d082ef9`.

## Since 27 December 2026: the flow is being polished

The owner reopened the flow, so "every decision is closed" below is no longer true. Order: the flow, then the general style (colours, art, photo shapes, shared components), then screen by screen. It is a polish, not a redesign.

- **Built, waiting for the owner's review:** the bar with four tabs and the add button in the centre, the landing home, Animals with one switch between species, sightings and map, and one page per region, and a map with the list of all of them to change from one to another (`style.md` §9, §10.1, §10.1b, §10.5 and §10.6).
- **Open:** a real online map, or a more detailed offline one.

## Prompt for the next session

Copy this into a new session opened in the repository:

```text
Continue the Wildlife "Àlbum" redesign, one step at a time. The design and every
decision are closed. Steps 0 to 9 of the plan in docs/ui_architecture.md, section 11,
are built. Step 10, the final check, is under way.

Before changing anything
- Run `git fetch`, `git status` and `git switch album/step-9-rest`. If that
  branch or docs/design-exploration/HANDOFF.md dated 26 December 2026 is missing, you
  do not have the work: stop and tell me. If there are uncommitted changes, tell me
  before touching them.
- Read, in this order: AGENTS.md, docs/design-exploration/HANDOFF.md,
  docs/ui_architecture.md, docs/style.md, and the parts of docs/Wildlife_prd.md that
  you need. The documents win over the prototype.
- Run the checks in HANDOFF.md once, to know that this computer can build the app.

Then tell me briefly what you found, and wait for my OK before starting.

Step 9: the rest
- On the branch `album/step-9-rest`. See docs/style.md sections 10 and 11,
  and docs/ui_architecture.md sections 7, 10 and 11.
- Everything is built and accepted.
- The app explains the XP bonus in Profile and in the celebrations.
- The old look is deleted. My drawings for it (`field_marks`, `nav_marks`,
  `rank_badges`, `region_marks`) are in git: `git show 5d382d1:app/src/main/assets/`.

Step 10: final check
- The checks on an emulator are done, see "Not checked yet" for the rest.
- I still have to use the app normally for a few days. Fix what I find.

Rules
- Wildlife only reads from iNaturalist: no login, no tokens, no write calls. At
  most one request a second, and never send my name, email or the project's name.
- Rarity only by name on the large card of the home and as diamonds on found species. Catalan first, texts never written in the code.
- Do not refresh the whole catalogue from the internet without asking me: it can
  change species, photos and descriptions that are already reviewed.
- Simple solutions and small changes that are easy to review. Explain things
  briefly and in plain words.
- Nothing is pushed or merged without asking me. The repository is public: no
  private data, and commits use GitHub's private email address: check
  `git config user.email` before the first commit. Never push local `backup/*`
  branches or `rebuild/step-1` to `step-4`, `rebuild/merge-github-main` and
  `feat/navigation-architecture`: they contain an old email address.
- After each change, run the checks in HANDOFF.md. If my phone is connected, install
  the app on it, but never uninstall the one that is there without asking me. Say
  plainly what you could not check.
- Stop after each change, show me the result and wait for my OK before the next.
```

## Where things stand

| Step | State | Commit |
|---|---|---|
| 0. Design documents | Done | `57068c8`, `df309d6` |
| 1. Catalogue: removals, numbers and series; rarity levels; Catalan names | Built, no comments from the owner yet | `194ad91`, `917bd47`, `330097d` |
| 2. Pieces | Seen by the owner: "not bad", but the colours feel a bit too vivid | `95ec9a9`, `1c73de2`, `617240d` |
| 3. Collection, regions and search | Built and on the owner's phone. Waiting for the owner's review | `b569189` |
| 4. Species page | Built on `album/step-4-species`. Waiting for the owner's review | `8dbe40b` |
| 5. Outings, without screens | Built. Tried with the owner's own sightings, and the rule without a home changed after that | `4c69c5e` |
| 6. Records, part (a): home, outing and sighting | Built and on the owner's phone. Waiting for the owner's review | `c688a7e` |
| 6. Records, part (b): photos, timeline, places, map, not in the album, not on the map | Built and on the owner's phone. Waiting for the owner's review | `be66887` |
| 7. Nearby and the new bar | Built and on the owner's phone. Waiting for the owner's review | `be66887` |
| 8. Profile, part (a): rank, figures, goal, awards and XP | Built and on the owner's phone. Waiting for the owner's review | `1eff69e` |
| 8. Profile, part (b): choosing the goal, and statistics | Built and on the owner's phone. Waiting for the owner's review | `457e08b` |
| 8. Profile, part (c): settings, account and iNaturalist data | Built and on the owner's phone. Waiting for the owner's review | `b9e8937` |
| 9. The rest, part (a): first launch and linking an account | Accepted by the owner | `8d354f1` |
| 9. The rest, part (b): sharing photos | Accepted by the owner from pictures. On the owner's phone, not tried there yet | `d0f3add` |
| 9. The rest, part (c): celebrations | Accepted by the owner from pictures. On the owner's phone, not tried there yet | `b97fab3` |
| 9. The rest, part (d): deleting the old look | Accepted by the owner | `5d382d1`, `e106090` |
| 9. The rest, part (e): explaining the extra XP | Accepted by the owner. On the owner's phone | `6b0954b` |
| 10. Final check | Fixes accepted by the owner. A few days of normal use are left | |

- Records and all its pages, Collection, the regions, the whole catalogue, the search and the species page have the new look. So do Nearby, the bar, Profile and all its pages, linking an account, sharing photos and the celebrations. The old one is deleted, with its fonts, background and tests. Explore, the old list of observations, the old map and the old profile are gone.
- There is no pull request yet. The owner decides when.
- The owner's tasks are in Node, project WLD. Step 4 is WLD-9.

**Style, decided with the owner and built on 27 December 2026 (WLD-14, WLD-32):** softer page colours, the colours of the region where the phone is, a frame only for species, 4:3 photos, and one set of headings, corners and frames. The map (WLD-33) and the landscapes, emblem and awards (WLD-34) come later. After them, screen by screen, led by the owner.

## Not checked yet

Step 10 was checked on an emulator, with invented sightings and no connection: Memories, Collection, Nearby, Profile, Settings and Share on a small screen with text at double size; the main pages in landscape, light and dark; first launch, and linking without a connection. The release build opens, without an account. What is left:

- TalkBack: every page is tested for names, and on an emulator it starts in the right place on the celebration, an outing and Profile. Nobody has moved through a whole page with it or listened to it.
- On a phone: sharing photos (choosing them, opening iNaturalist, coming back, and the first photo in the panel "On its way"), and the motion of the celebrations, also with reduced motion.
- On a phone: Nearby with a real location, and the "Troba la meva regió" button.
- On a phone: changing the theme and the language in Settings, unlinking and deleting. The last two only have tests of their buttons.
- The release build with an account.
- A sighting with a note: the owner has none. Only seen with invented data.

## Open points

- **Pictures in `README.md`:** `docs/screenshots` still shows the old look. New ones have to come from the finished app.
- **Pictures in `docs/assets` and `docs/reference`:** they show the old look too, and nothing uses them.
- **MapLibre:** the design said that the map would use it. It was replaced by the map that the app already draws for the other pages, which was simpler. The owner has to confirm it.
- **Global distribution map:** decided on 27 December 2026. The map of the species page shows where it is commonly seen in the region.
- **Tasks section of `AGENTS.md`:** on the first computer there is an uncommitted section about Node. The owner has not said whether it is theirs, so it is in no commit.
- **Your home and the credits:** Settings should lead to both, but neither has a drawing, so they are not there. They need one first.
- **Catalan names:** 591 of 798, 179 of 925 and 148 of 800 species have one. The others are in `catalogues/generated/missing-catalan-names.csv`, Essentials and Icons first. Never invent one.
- **`wildlife-content-manager.xlsx`** is older than the catalogue: it does not have the numbers, series, new levels and Catalan names.
- **XP:** the simulation in `progression_rules.md` has not been repeated with the new bonus.

## What the owner decided

1. Phones only, Android. For the owner and some friends, so keep it simple and without servers.
2. Priorities: reliving sightings, then the collection, then nearby.
3. The favourite of the first three directions was Àlbum, made more mature.
4. The stamp version (`wildlife-album.html`) was rejected, both the stamps and its colours.
5. `wildlife-album-matur.html` was liked, "but maybe a bit less aggressive on the playful look (a bit)". The Softer setting is the answer to that, and it was accepted. It was deliberately still yellow. On 27 December 2026 the owner found the yellow too strong, tried olive on the phone and went back to yellow, a softer one, with every page colour softer.
6. The home is the Front page, not the Gallery or Places, and not a timeline.
7. Collection: three columns by default, two as an option.
8. Silhouettes stay, with generic shapes when there is no exact one. The approximation is explained on the species page, not on every card.
9. Outing, sighting and species are three separate things.
10. Catalan first. Light, dark and follow system.
11. No rarity on screen until its data is reliable. The levels were reviewed on 25 December 2026, and on 27 December the owner asked for it on the large card of the home and as diamonds on the species cards.
12. Capture and sync stay as they are: photos are shared with the official iNaturalist app, and Wildlife only reads.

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

## The list of outings

It needs the app with the owner's sightings, on a phone connected by USB, and the app opened for a few minutes so that it finds the place names. It is private: never commit it or the database.

1. Copy `databases/wildlife.db` and `wildlife.db-wal` from the phone with `adb exec-out run-as com.wildlife.feasibility cat databases/<file>`. Without the `-wal` file, the newest data is missing.
2. Set `WILDLIFE_DATABASE` to the path of the copied `wildlife.db` and run the tests with `--tests "*OutingListTest*"`.
3. Read `app/build/outings.txt`.

## Checks and building

Python 3.13, Android Studio and its Java. `local.properties` needs the path of the Android SDK (`sdk.dir`); Android Studio writes it when it opens the project.

```powershell
python -m unittest discover -s tools -p "test_*.py"
```

```powershell
python -m tools.catalogue verify
```

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug "-Proborazzi.test.record=true"
```

On 27 December 2026: 247 Android tests with 2 skipped. On 26 December: 61 tool tests.

- The last command also draws the screens in `app/build/screenshots/`. `collection-*.png` has every state of Collection, regions and search; `species-*.png`, of the species page; `records-*.png`, of Records and all its pages; `nearby-*.png`, of Nearby and the bar; `card-*.png`, of Profile, the awards, the goals, the statistics, Settings, the account and the data page; `account-*.png`, of linking an account; `share-*.png`, of sharing photos; `celebrate-*.png`, of the celebrations; `album-*.png` has every piece. Add `--tests "*CollectionScreenshotTest*"` for only some.
- Source folders are under `com/ecotracker/feasibility`, but the package is `com.wildlife.feasibility`.
- **Another computer signs the app with another key.** The phone then refuses to update the installed app. Do not uninstall it without asking: that deletes its data. The owner can copy `%USERPROFILE%\.android\debug.keystore` from the first computer by hand; it never goes in the repository.
- Tests that read JSON need Robolectric. In a test, create `Catalogue(context)`; `Catalogue.get(context)` keeps a database that another test may have closed.
- A map in a test is one colour with the app's own marks on it, because MapLibre cannot run there: look at real maps on an emulator. Use the `SampleImages` rule for photos and silhouettes. An animation without end makes a picture test wait forever.
- `app/build.gradle` stops Java from optimising `Catalogue.rows`, because it crashed the tests. If tests stop with a crash of Java itself, look there first and do not commit `app/hs_err_*.log`.
- Some old files have Windows line endings. Keep them, or the whole file shows as changed.

## How the owner likes to work

- Simple solutions and plain, short explanations.
- One step at a time, reviewing after each. No large changes that are hard to review.
- During the build, install the app on the phone after each step when it is connected, and say where to find what is new.
- Before taking a picture of the phone, check that Wildlife is in front, and ask first if the owner may be using it.
- Nothing is pushed or merged without asking. The repository is public: no private data, and commits use GitHub's private email address.
