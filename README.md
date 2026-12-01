# Swifta Transport

Shuttle booking system for Ashesi (CS 213 final project), built with JavaFX.

- `src/` – the classes (`ShuttleScheduler`, `Shuttle`, `Booking`, `Student`, `Stop`, `Route`, `CampusLoop`, `TownRoute`, `EventRoute`), `SampleData` and the window, `SwiftaApp`
- `test/` – JUnit 5 tests
- `COLLECTION_RATIONALE.md` – why we picked each collection

## Run the app

1. Download the JavaFX SDK (from gluonhq.com/products/javafx) and unzip it.
2. Replace `/path/to/javafx-sdk/lib` below with the SDK's `lib` folder, then from this folder run:

        javac --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls -d out src/*.java
        java --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls -cp out SwiftaApp

Bookings are saved to `bookings.csv` when the window closes and loaded again next time. Delete that file to start fresh.

## Run the tests

Needs the JUnit 5 jars. In VS Code, open the Testing panel and run the tests from `test/`.
