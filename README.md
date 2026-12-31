# One Piece TCG Manager

An Android application for managing a personal One Piece Trading Card
Game collection.

## Overview

The app aims to let collectors browse a card catalog, scan physical
cards using the device camera, identify cards and maintain a digital
collection.

The initial version focuses on local collection management. Future
iterations may add Firebase authentication and synchronization across
devices, followed by marketplace price comparison and collection
valuation.

## Features

- Browse a local catalog of English and Japanese One Piece TCG
  printings, including alternate arts, with search, filters, sorting
  and a grid or list view.
- Scan a card with the camera. On-device text recognition reads the
  card number or name and suggests matching printings. You can choose
  between them, search the catalog yourself, or retake the photo.
  Nothing is added until you confirm.
- Add cards to a personal collection and track quantities and
  condition (Near Mint to Damaged). Copies in different conditions
  are kept apart.
- Mark cards as favorites.
- Search, filter and sort the collection, including by favorites and
  condition, with a summary of cards and copies.
- See collection statistics: copies by language, rarity, color and
  condition, and how complete each of your sets is.
- Images of owned cards are saved on the device for offline use.
- The catalog can be updated with newer card data from within the app.
- Works offline; no account needed.

<p>
  <img src="docs/screenshots/catalog.png" width="240" alt="Catalog search results in a grid">
  <img src="docs/screenshots/card-details.png" width="240" alt="Card details with owned copies in two conditions, marked as a favorite">
  <img src="docs/screenshots/collection.png" width="240" alt="Collection with owned counts, condition badges, favorite hearts and a Statistics button">
</p>
<p>
  <img src="docs/screenshots/scanner.png" width="240" alt="Scanner with a card in the frame">
  <img src="docs/screenshots/scan-result.png" width="240" alt="Scan result carousel with quantity and add">
  <img src="docs/screenshots/manual-search.png" width="240" alt="Manual search filled in with the read card number">
</p>
<p>
  <img src="docs/screenshots/statistics.png" width="240" alt="Collection statistics with copies by language, rarity and color">
</p>

## Technology

- Kotlin
- Android
- Jetpack Compose
- Material 3
- Room and Paging
- Hilt
- Kotlin Coroutines and Flow
- CameraX
- ML Kit Text Recognition (Latin and Japanese, bundled models)
- Coil
- WorkManager and DataStore

Future candidates:

- Firebase Authentication
- Cloud Firestore
- Marketplace APIs

## Card Data

Card catalog data comes from
[Punk Records](https://github.com/buhbbl/punk-records), a JSON dataset
generated from the official One Piece TCG card site. A snapshot ships
with the app and newer snapshots can be downloaded. Card images are
downloaded from the official site; images of cards in the collection
are saved on the device for offline use, and other images are cached.
Images are not bundled with the app.

The bundled snapshot is not stored in this repository. The build
downloads it from Punk Records at the commit pinned in
`catalog-snapshot.properties`, so the first build needs network access.

## Building

Open the project in Android Studio, or build from the command line with
JDK 25:

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

The app requires Android 8.0 (API 26) or later. Scanning needs a
camera; the rest of the app works without one.

## Project Status

Early development. Catalog browsing, collection management (including
card condition, favorites and statistics) and card scanning work;
release preparation is next.
Features and technical decisions may change.

## Disclaimer

One Piece and related card artwork and trademarks belong to their
respective rights holders. This is an independent fan/collection project
and is not affiliated with or endorsed by the rights holders. Review
applicable terms and licensing requirements before distributing card
images or catalog data.
