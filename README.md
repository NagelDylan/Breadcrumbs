# Breadcrumbs

A travel-journal Android app that turns your trip photos into an interactive timeline — a world map with your route, stops, and photos plotted along the way.

<img src="images/appScreenshot.png" width="300" alt="Breadcrumbs app screenshot">

### Video Walkthrough
[Watch on YouTube](https://www.youtube.com/watch?v=u_c2kvMxSnY)

## Features

- **Journeys** — create trips, add stops, and attach photos to build a timeline of a trip
- **Interactive map** — trip routes and stops rendered on a Mapbox map, built from photo geolocation and Postgres-backed trip data
- **Friends** — add friends, view their trips, and see friends' journeys plotted on a shared map
- **Auth** — email/password signup and login with verification
- **Profile & settings** — profile photo, password changes, and sharing/export of journeys

## Tech Stack

- Kotlin + Jetpack Compose
- [Mapbox Maps SDK](https://docs.mapbox.com/android/maps/guides/) (Compose extension) for the map screens
- [Supabase](https://supabase.com/) (Postgres, Auth, Storage, Realtime) for the backend
- [Ktor](https://ktor.io/) as the HTTP client
- [Coil](https://coil-kt.github.io/coil/) for image loading
- AndroidX ExifInterface for reading photo geolocation metadata

## Project Structure

```
app/src/main/java/com/example/breadcrumbs/
├── domain/      # Models and repository interfaces
├── data/        # Supabase-backed repository implementations
├── ui/          # Compose screens and components
├── viewmodels/  # Screen state and business logic
└── utils/       # Image loading and photo/EXIF helpers
```

## Getting Started

1. Clone the repo and open it in Android Studio.
2. Copy `local.properties.example` to `local.properties` and add your own [Mapbox access token](https://account.mapbox.com/access-tokens/).
3. Let Gradle sync (minSdk 24, targetSdk 36, JDK 21).
4. Run on an emulator or device.

The app is wired up to its own Supabase project (Postgres, Auth, Storage) out of the box — only the Mapbox token needs to be supplied locally.

## My Contributions

Breadcrumbs was built by a 4-person team as a university project. My focus areas:

- **Backend (Supabase)** — designed the Postgres schema (`trips`, `trip_members`, `trip_stops`, `trip_photos`, `friends`), with PostGIS geography columns for stop/photo locations. Wrote the security-definer Postgres functions backing RLS (`is_trip_creator`, `is_trip_member`, `can_read_trip`, `are_friends`), the zoom-aware map query functions (`get_visible_map_nodes`/`get_visible_map_edges`, viewport clustering via `cluster_radius_m`/`map_detail_mode`), and maintenance functions (`sync_user_countries_visited`, `update_trip_photo_metadata`).
- **Map screen** — the Mapbox Compose integration end-to-end: debounced viewport-change handling that re-queries Postgres for the nodes/edges visible in the current map bounds, decoding the RPC responses into UI models, signing time-limited Storage URLs for photo thumbnails, rendering trip routes as polylines with clustered photo-stack pins, and a country-boundary fill layer that highlights countries visited across a user's trips.

## Team

- Dylan Nagel
- Timo Michaelis
- Gabriel Vangilst
- Doyoon Kim

## Acknowledgements

**Third-party libraries**
- [Android Jetpack & Jetpack Compose](https://developer.android.com/jetpack)
- [Mapbox Maps SDK for Android](https://docs.mapbox.com/android/maps/guides/)
- [Supabase Kotlin (jan-tennert/supabase-kt)](https://github.com/supabase-community/supabase-kt)
- [Coil (Coroutine Image Loader)](https://coil-kt.github.io/coil/)
- [Ktor](https://ktor.io/)
- [AndroidX ExifInterface](https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface)
- [JUnit](https://junit.org/)
- [Robolectric](https://robolectric.org/)
- [Kotlinx Coroutines Test](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-test/)
