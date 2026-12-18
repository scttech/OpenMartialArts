# Open Martial Arts

A technique video library that a school can make its own. The first target is Brazilian Jiu-Jitsu,
but nothing in the app is BJJ-specific: categories and their values come from a config file.

## Set up your school

1. Copy the `school-example` folder and name the copy `school`.
2. Replace `school/logo.png` with your logo (a square PNG, about 512 x 512; a transparent background
   looks best, and is needed for Android's themed icons).
3. Put your videos in `school/videos/`. MP4 (H.264) plays most reliably.
4. Edit `school/school.json`.
5. Open the project in Android Studio and press **Run**. Rebuild after any change to `school/`.

Without a `school` folder, the app is built from `school-example`.

## school.json

| Setting | Meaning |
|---|---|
| `schoolName` | Shown in the app and under its icon (required) |
| `primaryColor` | The app's accent color, as `#RRGGBB` |
| `iconBackgroundColor` | Color behind your logo on the home-screen icon |
| `applicationId` | Optional, e.g. `com.myschool.techniques`, so two schools' apps can be installed side by side |
| `categories` | The ways to filter. Each has a `name`, a list of `values`, and optional `colors` and `images` |
| `browseBy` | Optional: the category shown as cards on the Browse tab. Defaults to `Position`, else the first |
| `tests` | Optional: rank tests, see [Tests](#tests) |
| `classes` | Optional: class plans, see [Classes](#classes) |
| `locations` | Optional: addresses and class schedules, see [Locations](#locations) |
| `techniques` | Each has a `title`, a `video` file name, an optional `description` and `tags` |

A technique's tags must use category names and values exactly as listed:

```json
{
  "title": "Scissor Sweep",
  "video": "scissor-sweep.mp4",
  "tags": { "Belt": ["White"], "Position": ["Closed Guard"], "Type": ["Sweep"] }
}
```

Each video belongs to one technique. Optional fields: `date` (`2026-03-31`), `instructor`, `partner`
and `keywords` (a list of free-form tags). A video that isn't listed still appears, named after its file, so you can
add videos first and tag them later. If something in `school.json` is wrong, the app says what to fix.

## Keeping your videos off GitHub

`.gitignore` excludes the whole `school/` folder and all common video files.

**Upload with `git` or Android Studio's Git menu, not by dragging files onto github.com.**
The website upload ignores `.gitignore` and would publish your videos.

Videos are also packaged inside the built app, so don't share an APK you don't want them in.

## Editing in the app

Open a technique and tap the pencil to change its name, notes, date, instructor, partner,
free-form tags, belt, gi/no-gi and other categories. Edits are saved on the
device and take priority over `school.json`. They follow the video's **file name**, so finish
renaming files before you tag them.

The menu on the main screen **exports** every technique's details, your favorites, repeat
sections and test progress to a JSON file and **imports** it again. Videos aren't included. The file has the same format as `school.json`, so you can also copy
its contents there to build them into the app. Favorites, repeat sections and progress in that file are only
used when you import it.

Uninstalling the app or clearing its data deletes your edits, so export now and then.

To work through new videos, open one from the **Uncategorized** card, tap the pencil, and use
**Save and next uncategorized**.

## Finding techniques

The **Browse** tab has a card for each Position that has techniques, plus **Uncategorized** for those
with none. A card shows a frame from one of its videos, or your own picture: put it in
`school/images/` and name it in the category, then rebuild.

```json
{ "name": "Position", "values": ["Mount", "Back"], "images": { "Mount": "mount.jpg" } }
```

On the **Search** tab, the search box matches names, notes, tags, dates, instructors and partners. The chips below it
filter by instructor and by each category.

## Tests

Define what each rank has to know, and the app adds a **Tests** tab. Without `tests` there is no tab.

```json
"tests": [
  {
    "name": "White to Blue Belt",
    "description": "Core techniques from closed guard and mount.",
    "videos": ["armbar-closed-guard.mp4", "scissor-sweep.mp4"]
  }
]
```

Each test has a `name`, the `videos` it covers (by file name, shown in that order) and an optional
`description`. Tests show in the order listed. A technique can be in more than one. Tests are edited in
`school.json`, so rebuild after changing them.

Check off each technique as you learn it; the Tests tab shows how many you have. A technique checked in
one test counts in every test that includes it. Progress is saved on the device and is part of the export.

## Classes

Plan a class or a week, and the app adds a **Classes** tab. Without `classes` there is no tab.

```json
"classes": [
  {
    "name": "Closed guard week",
    "date": "2026-03-02",
    "videos": ["scissor-sweep.mp4", "armbar-closed-guard.mp4"]
  }
]
```

Each has a `name`, `videos`, and optionally a `date` and `description`. The newest date shows first.

## Locations

List where you teach, and the app adds a **Locations** tab. Without `locations` there is no tab.

```json
"locations": [
  {
    "name": "Downtown",
    "address": "100 Example Street, Springfield",
    "phone": "(555) 010-0100",
    "schedule": [
      { "day": "Monday", "start": "17:00", "end": "17:45", "program": "Kids" },
      { "day": "Monday", "start": "18:00", "end": "19:30", "program": "Adults", "name": "Fundamentals" }
    ]
  }
]
```

Only the location's `name` is required. Days are written in English and times in 24-hour form. Use
`program` for who a class is for; with more than one, students can filter by it. Tapping the address
opens a map, and tapping the phone number opens the dialer. Tapping a class opens the phone's calendar
with the next one filled in.

Schedules start with today. With more than one location, a student can mark theirs as **My school**,
and the tab then opens straight to it.

## Related techniques

Give a technique `followUps`, the videos of what can come next:

```json
{ "title": "Scissor Sweep", "video": "scissor-sweep.mp4", "followUps": ["armbar-closed-guard.mp4"] }
```

The sweep then links to the armbar under **Follow-ups**, and the armbar links back under **Leads here from**.
Classes and follow-ups are edited in `school.json`, so rebuild after changing them.

## Favorites

Tap the star on a technique. Starred ones get a **Favorites** card on the Browse tab and a filter on
Search.

## Playback

Each video has a **Loop** toggle and speeds from 0.25x to 1x. The choice is remembered for every
technique.

**Repeat section** shows a two-handle slider for replaying just part of a video. The section is saved for each
technique on the device, and is kept while switched off. In full screen, use the player's loop button and the gear icon.

## Training notes and study tools

Open a technique and tap **Add a note** to keep your own notes, separate from the school's description.
Notes are saved on the device and included in the export.

**Mirror** flips the video to show the other side, and the two arrow buttons step one frame at a time.
The **Recently watched** card on Browse lists the last 20 techniques you opened.

## Current limits

- Videos are bundled into the app, so keep the test set small. Cloud hosting would be a second
  implementation of `SchoolRepository`.
- Categories and their values are changed in `school.json`, not inside the app.
- Edits stay on one device until you export and import them.

## Checks

    ./gradlew lint testDebugUnitTest

## License

MIT, see [LICENSE](LICENSE). The logo in `school-example` is a placeholder; replace it with your own.
