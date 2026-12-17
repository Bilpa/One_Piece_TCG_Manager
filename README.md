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

## Planned Features

- Browse a local One Piece TCG card catalog of English and Japanese
  printings.
- Scan cards using the device camera.
- Identify cards using OCR and catalog matching.
- Confirm or correct scan results.
- Add cards to a personal collection.
- Track quantity, condition and favorites.
- Search, filter and sort the collection.
- View collection statistics.

## Technology

- Kotlin
- Android
- Jetpack Compose
- Material 3
- Room
- CameraX
- ML Kit Text Recognition
- Kotlin Coroutines and Flow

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


## Project Status

Proposed / early development. Features and technical decisions may
change as the card catalog source and scanning approach are validated.

## Disclaimer

One Piece and related card artwork and trademarks belong to their
respective rights holders. This is an independent fan/collection project
and is not affiliated with or endorsed by the rights holders. Review
applicable terms and licensing requirements before distributing card
images or catalog data.
