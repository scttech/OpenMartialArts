# Open Martial Arts

<p align="center">
  <img src="branding/placeholder-logo.png" alt="Open Martial Arts logo" width="200">
</p>

A technique video library that a school can make its own. 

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
| `primaryColor` | The app's accent color, as `#RRGGBB`. See [Colors](#colors) for the rest |
| `iconBackgroundColor` | Color behind your logo on the home-screen icon |
| `applicationId` | Your app's permanent ID, e.g. `com.myschool.techniques`. Required for release builds, see [Publishing](#publishing) |
| `versionCode`, `versionName` | Optional: see [Publishing](#publishing) |
| `syncedAngles` | Optional: `true` if techniques' angles were filmed at once, see [Angles](#angles) |
| `categories` | The ways to filter. Each has a `name`, a list of `values`, and optional `colors` and `images` |
| `browseBy` | Optional: the category shown as cards on the Browse tab. Defaults to `Position`, else the first |
| `tests` | Optional: rank tests, see [Tests](#tests) |
| `classes` | Optional: class plans, see [Classes](#classes) |
| `locations` | Optional: addresses and class schedules, see [Locations](#locations) |
| `about` | Optional: a blurb and contact links, see [About](#about) |
| `instructors` | Optional: who teaches, see [Instructors](#instructors) |
| `techniques` | Each has a `title`, a `video` file name, an optional `description` and `tags` |

### Colors

All optional apart from what you want to change. Each is `#RRGGBB`.

```json
"primaryColor": "#0A4FB3",
"secondaryColor": "#C62828",
"backgroundColor": "#FAF7F0",
"darkColors": { "primaryColor": "#8AB4F8", "backgroundColor": "#101418" },
"appearance": "system"
```

| Setting | Colors |
|---|---|
| `primaryColor` | Buttons, links and the favorite star |
| `secondaryColor` | Selected chips and tabs; without it they're tinted with the primary color |
| `backgroundColor` | The page. Bars, cards and dialogs are shaded from it, and text turns black or white to suit |
| `darkColors` | The same three for dark mode. A missing accent is a paler version of the light one; a missing background is the standard dark one |
| `appearance` | `system` (the default) follows the phone. `light` or `dark` keeps the app that way |

### Top bar, logo and font

```json
"barColor": "#0A4FB3",
"logoBackground": "#FFFFFF",
"logoShape": "rounded"
```

| Setting | Meaning |
|---|---|
| `barColor` | A solid top bar, with black or white text to suit. It's used in dark mode too, unless `darkColors` has its own `barColor` |
| `logoBackground` | The color behind the logo in the top bar. Defaults to white |
| `logoShape` | `circle` (default), `rounded`, `square`, or `none` for no backing |

These files in your `school` folder are also optional:

| File | Use |
|---|---|
| `logo-header.png` | A different logo for the top bar. It can be wide, unless `logoShape` is `circle` |
| `logo-mono.png` | For Android's themed icons, which use only the shape: draw it in one color on a transparent background, square like `logo.png` |
| `font.ttf`, `font-bold.ttf` | Your own font for the whole app. Check that its license lets you put it in an app |

A very pale `primaryColor` is hard to read as text on a light background.

A technique's tags must use category names and values exactly as listed:

```json
{
  "title": "Scissor Sweep",
  "video": "scissor-sweep.mp4",
  "tags": { "Belt": ["White"], "Position": ["Closed Guard"], "Type": ["Sweep"] }
}
```

Each video belongs to one technique, as its main video or as one of its [angles](#angles). Optional fields: `date` (`2026-03-31`), `instructor`, `partner`
and `keywords` (a list of free-form tags). A video that isn't listed still appears, named after its file, so you can
add videos first and tag them later. If something in `school.json` is wrong, the app says what to fix.

## Publishing

Set these in `school.json` before your first release:

```json
"applicationId": "com.myschool.techniques",
"versionCode": 1,
"versionName": "1.0"
```

- **`applicationId`** tells your app apart from every other app, including other schools' builds of this one.
  Release builds stop without it. Use a domain you control, reversed, and **don't change it** after
  publishing: the new ID would be a different app, without anyone's saved data.
- **`versionCode`** is a whole number. Raise it for every update you hand out.
- **`versionName`** is the version people see, such as `1.2`.

The launch screen uses your `backgroundColor`, `darkColors` and `appearance`.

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

## Angles

If you filmed a technique from more than one side, list the extra videos as its `angles`:

```json
{
  "title": "Scissor Sweep",
  "video": "scissor-sweep.mp4",
  "angles": [{ "video": "scissor-sweep-top.mp4", "name": "Overhead" }]
}
```

The technique then has a button under the video for each view. An angle's video doesn't appear anywhere
as a technique of its own. `name` is optional.

If you film all the angles **at the same time** and trim them to start together, set `"syncedAngles": true`
at the top of `school.json`. Switching angle then keeps your place, and one repeat section covers every angle.
Leave it out if you film each angle separately; each then starts from the beginning and keeps its own
repeat section.

A technique can have its own `syncedAngles`, which wins over the school's. For example, after filming one
technique with several cameras at once:

```json
{ "title": "Scissor Sweep", "video": "scissor-sweep.mp4", "syncedAngles": true,
  "angles": [{ "video": "scissor-sweep-top.mp4" }] }
```

Both settings are changed in `school.json` only, so rebuild after changing them.

You can also do this in the app: tap the pencil, then **Add angle**. If the video you add already had its
own details, favorite or notes, they're hidden until you remove the angle, and its details are left out
of exports.

## About

The menu at the top has an **About** screen showing your logo, name and version, with what you put in `about`:

```json
"about": {
  "description": "A family-run academy in Springfield since 2009.",
  "website": "https://myschool.example",
  "email": "info@myschool.example",
  "phone": "(555) 010-0100",
  "social": [
    { "name": "Instagram", "url": "https://instagram.com/myschool" },
    { "name": "YouTube", "url": "https://youtube.com/@myschool" }
  ]
}
```

All of it is optional. Web addresses must start with `https://` or `http://`. The screen also lists the
open-source licenses the app is built on, which you shouldn't remove. The version is `versionName` from
[Publishing](#publishing).

## Instructors

The person icon at the top opens **Instructors**, where you can add each one's name, rank and a few lines
about them, and record an introduction of up to a minute (optional). You can also list them in `school.json`:

```json
"instructors": [
  { "name": "Sam Lee", "rank": "Black belt", "bio": "Teaching since 2012.", "video": "intro-sam.mp4" }
]
```

`video` is a file in `school/videos/`; it isn't listed as a technique.

A profile or video made in the app is **only on that device**. To give it to your students, tap
**Share video** and put the file in `school/videos/`, export your data and copy `instructors` into
`school.json`, then rebuild. Videos recorded in the app aren't in Android's backup.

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

## Compare with your own video

On a technique, tap **Compare with your video**, then record yourself or choose a video from your phone.
The two show one above the other, or side by side with the phone turned.

To line them up, pause each at the same moment of the movement and tap its **Start** button. **Play both**
then starts the two from those points, with shared speed and loop. Each can also be mirrored and stepped
a frame at a time.

One video is kept per technique. It stays on the phone: it isn't exported or backed up.

## Current limits

- Videos are bundled into the app, so keep the test set small. Cloud hosting would be a second
  implementation of `SchoolRepository`.
- Categories and their values are changed in `school.json`, not inside the app.
- Edits stay on one device until you export and import them.

## Checks

    ./gradlew lint testDebugUnitTest

## License

MIT, see [LICENSE](LICENSE). The logo in `school-example` is a placeholder; replace it with your own.
