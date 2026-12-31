# Handoff — Wildlife after the Àlbum redesign

**Date:** 30 December 2026
**Branch:** `album/rank-emblems`, at version 0.1.6 (`versionCode` 7). It includes `album/invertebrates`. `main` is at 0.1.2.

## Where things stand

- The Àlbum redesign is finished: every step of the plan in `docs/ui_architecture.md`, section 11, is built and accepted, and the old look is deleted. Every screen was then polished with the owner.
- Maps work offline, badges have three stars, and thirteen regions have a catalogue: Mediterranean Europe, Temperate Europe, Boreal Europe, Eastern Europe / Steppe, Siberia and Boreal Asia, Maghreb and Sahara, Sahel, West / Central Tropical Africa, East Africa, Southern Africa, Temperate East Asia, Temperate / Boreal North America and the Caribbean.
- There are two apps, which can be on the same phone: "Wildlife dev" (`com.wildlife.feasibility`, the debug build) and "Wildlife" (`com.wildlife.app`, the release build, for testers).
- What is pending is in Node, project WLD. Most of it is the regions that are left.
- The documents to follow are `AGENTS.md`, `docs/style.md` and `docs/ui_architecture.md`. They win over this page and over the prototype.

## Rules to keep in mind

- Wildlife only reads from iNaturalist: no login, no tokens, no write calls. At most one request a second, and never send the owner's name, email or the project's name.
- Do not refresh the whole catalogue from the internet without asking: it can change species, photos and descriptions that are already reviewed. Use `build` and `verify`, never `run`.
- The repository is public: no private data, and commits use GitHub's private email address. Check `git config user.email` before the first commit.
- Never push local `backup/*` branches, `rebuild/step-1` to `step-4`, `rebuild/merge-github-main` or `feat/navigation-architecture`: they contain an old email address.
- The owner works on more than one computer: `git fetch` before starting.

## Not checked yet

On 26 December 2026 the app was checked on an emulator, with invented sightings and no connection: Memories, Collection, Nearby, Profile, Settings and Share on a small screen with text at double size; the main pages in landscape, light and dark; first launch, and linking without a connection. The release build opens, without an account. This was left, and nobody has written down since then that it was checked:

- TalkBack: every page is tested for names, and on an emulator it starts in the right place on the celebration, an outing and Profile. Nobody has moved through a whole page with it or listened to it.
- On a phone: sharing photos (choosing them, opening iNaturalist, coming back, and the first photo in the panel "On its way"), and the motion of the celebrations, also with reduced motion.
- On a phone: Nearby with a real location, and the "Troba la meva regió" button.
- On a phone: changing the theme and the language in Settings, unlinking and deleting. The last two only have tests of their buttons.
- The release build with an account.
- A sighting with a note: the owner has none. Only seen with invented data.

## Open points

- **Pictures in `README.md`:** `docs/screenshots` still shows the old look (WLD-15).
- **Pictures in `docs/assets` and `docs/reference`:** they show the old look too, and nothing uses them (WLD-16).
- **`wildlife-content-manager.xlsx`** is older than the catalogue (WLD-24).
- **XP:** the simulation in `progression_rules.md` has not been repeated with the new bonus (WLD-25).
- **Catalan names:** 1,891 of 2,762 species have one. The others are in `catalogues/generated/missing-catalan-names.csv`. Never invent one.

Closed since the last handoff: the maps use MapLibre, the worldwide distribution map does not come back, and a page for the user's home will not be built.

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

Python 3.12 or newer, Android Studio and its Java, and SDK 35. `local.properties` needs the path of the Android SDK (`sdk.dir`); Android Studio writes it when it opens the project.

```powershell
python -m unittest discover -s tools -p "test_*.py"
```

```powershell
python -m tools.catalogue verify
```

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug "-Proborazzi.test.record=true"
```

On 30 December 2026: 317 Android tests with 2 skipped, and 67 tool tests.

The app for testers is `.\gradlew.bat assembleRelease`. A new version needs higher numbers in `app/build.gradle`.

- The Gradle command above also draws the screens in `app/build/screenshots/`. `collection-*.png` has every state of Collection, regions and search; `species-*.png`, of the species page; `records-*.png`, of Records and all its pages; `nearby-*.png`, of Nearby and the bar; `card-*.png`, of Profile, the awards, the goals, the statistics, Settings, the account and the data page; `account-*.png`, of linking an account; `share-*.png`, of sharing photos; `celebrate-*.png`, of the celebrations; `album-*.png` has every piece. Add `--tests "*CollectionScreenshotTest*"` for only some.
- Source folders are under `com/ecotracker/feasibility`, but the package is `com.wildlife.feasibility`.
- **The keys are not in the repository.** A computer needs the owner's `debug.keystore` in `%USERPROFILE%\.android\` to update "Wildlife dev", and `wildlife-release.jks` and `keystore.properties` in the root of the project to update "Wildlife". Without `keystore.properties`, the release build is signed with the debug key and must not be given to testers. If the phone refuses an update because of the signature, the key is wrong: stop, and never uninstall the app or clear its data.
- Tests that read JSON need Robolectric. In a test, create `Catalogue(context)`; `Catalogue.get(context)` keeps a database that another test may have closed.
- A map in a test is one colour with the app's own marks on it, because MapLibre cannot run there: look at real maps on an emulator. Use the `SampleImages` rule for photos and silhouettes. An animation without end makes a picture test wait forever.
- `app/build.gradle` stops Java from optimising `Catalogue.rows`, because it crashed the tests. If tests stop with a crash of Java itself, look there first and do not commit `app/hs_err_*.log`.
- Some old files have Windows line endings. Keep them, or the whole file shows as changed.

## How the owner likes to work

- Simple solutions and plain, short explanations.
- For the UI, list everything on the screen and propose first; build after the owner decides. It is a polish, not a redesign.
- Run only the affected tests after a change, and the whole suite before a commit.
- Built, tests pass and the phone is connected: install with `adb install -r` without asking, and say where to find what is new.
- Before taking a picture of the phone, check that Wildlife is in front, and ask first if the owner may be using it.
- Commit, push and merge only when the owner asks. What is on `origin/main` counts as accepted. The repository is public: no private data, and commits use GitHub's private email address.
