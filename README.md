# Maratona

Unofficial Android client for [maratona.app](https://maratona.app), a Brazilian social network for readers: log reading progress, organize shelves, follow group reads and marathons, and see what friends are reading, in a native Compose interface. This repository holds the Android app. It has no backend of its own: it talks to the same API as the website, with your own account, and everything you change here shows up there.

This is a personal project, not affiliated with or endorsed by Maratona. The API is not public or documented, so it can change or stop working at any time.

<p>
  <img src="docs/screens/home.png" width="24%" alt="Home: current book, reading week and ongoing events">
  <img src="docs/screens/book.png" width="24%" alt="Book: progress and the people reading along">
  <img src="docs/screens/shelf.png" width="24%" alt="Shelf: grid of covers with progress">
  <img src="docs/screens/history.png" width="24%" alt="History: entries per month and timeline">
</p>

The people and activity in the screenshots are fictional and the covers were drawn for the demo.

| Tab | What it does |
| --- | --- |
| Início | Current book, reading week, ongoing events and friends' activity |
| Estantes | Shelves, collections, catalog search, filters and moving books around |
| Social | Feed, likes, comments, whispers, following and followers |
| Maratonas | Marathons and group reads: challenges, participants and progress |
| Perfil | Reading history, statistics, diary, pets and settings |

## Requirements

- JDK 17 or newer to run Gradle
- Android SDK with `compileSdk` 37.1; the app runs on Android 9+ (`minSdk` 28)
- Android Gradle Plugin 9.3.1 and Kotlin 2.2.10, from [`gradle/libs.versions.toml`](gradle/libs.versions.toml)
- A maratona.app account

## Building

```bash
./gradlew installDebug
```

## Signing in

The app signs in with the session of the website. In a desktop browser logged in to maratona.app, copy the value of the `__Secure-authjs.session-token` cookie (DevTools → Application → Cookies) and paste it on the first screen.

That cookie gives full access to the account: do not share it. The app keeps it in its private storage, excludes it from backups, and sends it only to maratona.app. When the session expires, the app asks for a new one.

## Project layout

| Part | What it is |
| --- | --- |
| [`core/net`](app/src/main/java/com/archieapps/maratona/core/net) | tRPC client with the superjson envelope and error mapping |
| [`core/data`](app/src/main/java/com/archieapps/maratona/core/data) | Repositories, one per area |
| [`core/model`](app/src/main/java/com/archieapps/maratona/core/model) | Serializable models of the API responses |
| [`core/logic`](app/src/main/java/com/archieapps/maratona/core/logic) | Pure rules: reading week, progress and dates |
| [`ui/design`](app/src/main/java/com/archieapps/maratona/ui/design), [`ui/component`](app/src/main/java/com/archieapps/maratona/ui/component) | Theme and shared components |
| [`ui/feature`](app/src/main/java/com/archieapps/maratona/ui/feature) | Screens, each with a skeleton that matches its layout |

## API contract

Every call goes to `https://maratona.app/api/trpc/<procedure>`. Queries are `GET` with the input in the query string and mutations are `POST`.

| Area | Procedures |
| --- | --- |
| Reading | `desafio.*`, `edicao.*`, `catalogo.*` |
| Shelves and collections | `estante.*`, `colecao.*` |
| Social | `social.*` |
| Marathons and group reads | `maratona.*`, `leituraColetiva.*`, `periodo.*` |
| Diary and missions | `diario.*`, `foca.*` |
| Profile | `profile.*`, `bichinho.*`, `userIntegracao.*` |

The response models are in [`core/model`](app/src/main/java/com/archieapps/maratona/core/model), and sample responses, with fictional data, are in [`app/src/test/resources/fixtures`](app/src/test/resources/fixtures).

## Tests

```bash
./gradlew testDebugUnitTest
```

The unit tests cover the response models against the fixtures, the tRPC client errors, and the date, week and progress rules. Two Robolectric suites render the app to images and only run on request; neither needs an account or touches the network:

```bash
MARATONA_TOUR=1 ./gradlew testDebugUnitTest --tests '*ScreenTour*'
MARATONA_SKELETONS=1 ./gradlew testDebugUnitTest --tests '*SkeletonGallery*'
```

They write to `app/build/screens` and `app/build/skeletons`.

## Notices

The Maratona name, logo and mascot belong to their owners and appear here only to identify the service the app connects to. Font licenses are listed in [`NOTICE`](NOTICE).
