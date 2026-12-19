# Task: JavaFX Radar View and Passport Menu (Airline Reservation System)

You are working in an existing Java 17 + JavaFX team project, an airline reservation system. Five modules are being built by five people on separate branches. Two features are not assigned to anyone yet, and both are mine to prototype: an animated radar view of the project's own flights, and a passport-shaped menu that shows the logged-in passenger's details, travel stamps and settings.

Your job is to build both features as new, self-contained classes in my working area, then prove they run with stub data. Read this whole document before you write anything.

---

## 1. Read the project first

Before any code:

1. Read the build file (`pom.xml` or `build.gradle`) and confirm JavaFX is present and which version.
2. Read `src/airline/flights/` (`Flight`, `Airline`, `Aircraft`, `FlightManager`), `src/airline/users/` (`Person`, `Passenger`, `UserManager`), `src/airline/util/` and the `src/airline/ui/` files that already exist.
3. Confirm that every signature listed in section 4 exists with the exact name and return type. The shared contract says every class has a getter for every field, so these should all be there.
4. Output a short plan before writing code:
   - the list of files you will create, with full paths,
   - the list of files you will modify (the answer should be "none"; see section 3),
   - the exact list of project signatures you will call, taken from section 4.
5. If a signature you need is missing, or returns a type that does not match, stop and report it: name the class, the method, what you expected and what you found. Do not add the missing getter to another member's class, do not use reflection, and do not guess a field name. Ask me and wait.
6. If the build file has no JavaFX dependency, stop and report it. Do not edit the build file; M5 owns it.

Once the plan is clean, build both features in one pass, then run the preview app described in section 7 and report what you saw.

---

## 2. Project facts you must obey

These come from the Shared Contract v2.1 and the team plan v3. They are not suggestions.

- **Java 17, JavaFX only.** No third-party libraries. No new dependencies. No WebView loading tiles. No network calls of any kind: the app must run with Wi-Fi off.
- **Base package `airline`.** Source root is `src/`, so a class in package `airline.preview` lives at `src/airline/preview/Name.java`.
- **One class per file.** PascalCase classes, camelCase methods, a getter for every field. No FXML required; build the scene graph in Java.
- **No nulls from your public API.** Return an empty list or throw. Never return a null node or a null list.
- **Money is `double`, rounded to 2 decimals** before display. **Dates are `LocalDateTime`.**
- **Managers are created once in `ReservationSystem` and passed around.** A view receives a manager through its constructor; it never builds its own copy of another module's manager. The only exception is the standalone preview harness in section 7, which is a test rig and is not wired into the app.
- **Read-only use of other modules.** You call their public getters. You never call a setter, never mutate a `Flight`, and never touch `Seat.available`, `Passenger.walletBalance` or any booking state.
- **Nobody edits another member's package.** If you need a change there, you ask the owner. That rule applies to you in this task.

---

## 3. Ownership: files you may create, files you must not touch

### Files you may create

All of these are new. Create the `airline.preview` package and the resources folder as needed.

```
src/airline/preview/Airport.java
src/airline/preview/AirportTable.java
src/airline/preview/RadarView.java
src/airline/preview/PlaneMarker.java
src/airline/preview/RadarDetailsPanel.java
src/airline/preview/PassportCover.java
src/airline/preview/PassportOverlay.java
src/airline/preview/PassportPage.java
src/airline/preview/StampRecord.java
src/airline/preview/StampSource.java
src/airline/preview/StubStampSource.java
src/airline/preview/StampView.java
src/airline/preview/PreviewApp.java
src/airline/preview/resources/worldmap.png   (asset; see section 5.2)
```

You may split a class into more files only if one class per file forces it. Do not create more classes than the job needs.

### Files you must not create, modify or delete

| Area | Files | Owner |
| --- | --- | --- |
| App shell and UI framework | `airline/ui/Navigator`, `MainFrame`, `AdminPanel`, `RadarView`, `UiErrors`, `airline/Main`, `airline/ReservationSystem` | M5 |
| Flights | everything in `airline/flights/`, `airline/util/SortUtils` | M1 |
| Users and storage | `airline/users/`, `airline/storage/` (read them, do not edit them) | M2 (mine, already finished) |
| Bookings | everything in `airline/booking/` | M3 |
| Payments and exceptions | `airline/payment/`, `airline/exceptions/` | M4 |
| Build and styles | `pom.xml` / `build.gradle`, `src/airline/ui/resources/style.css` | M5, M3 |

Two hard rules that follow from this:

- **Do not create placeholder classes for unfinished modules.** No `Booking` stub, no `BookingManager` stub, no `SeatMap` stub. Those classes exist or will exist under `airline.booking`, and a second copy in my package would collide and confuse the merge. If a feature needs bookings, it goes through the `StampSource` interface in section 6.5 and a stub implementation that lives entirely in `airline.preview`.
- **The radar is M5's `RadarView` and the flight list panel is M1's.** You are prototyping, not claiming their files. Build the radar as `airline.preview.RadarView` with no dependencies on `airline.ui`, so it can be moved into `airline/ui/` later by changing the package line and nothing else.

---

## 4. Signatures you may call

Only these, and only as read-only calls.

```java
// airline.flights.FlightManager  (M1)
List<Flight> getAllFlights();                      // the radar's only data source
Flight findById(String flightId) throws FlightNotFoundException;   // optional, for stamp lookup later

// airline.flights.Flight  (M1) - getters for every field, per contract
String getFlightId();
String getOrigin();
String getDestination();
LocalDateTime getDepartureTime();
LocalDateTime getArrivalTime();
double getBasePrice();
double calculatePrice();          // polymorphic per subclass
String getFlightType();           // DOMESTIC / INTERNATIONAL / CHARTER
Airline getAirline();
Aircraft getAircraft();
String displayInfo();

// airline.flights.Airline
String getName();

// airline.flights.Aircraft
String getModel();
int getSeatCapacity();
int getSeatsPerRow();

// airline.users.Person  (M2)
String getId();
String getName();
String getEmail();
String getPhone();
String getRole();                 // REGULAR / FREQUENT / VIP / ADMIN

// airline.users.Passenger  (M2)
String getPassport();
String getNationality();
List<String> getBookingIds();     // returns a copy
double getWalletBalance();
```

If the actual getter names differ in casing or spelling, use the real ones and note the difference in your report. Do not invent getters that are not in the code.

Do not call `BookingManager`, `SeatMap`, `PaymentManager`, `PricingService`, `UserManager.login` or any manager method that mutates state from inside these two features.

---

## 5. Feature 1: Radar view

A Flightradar24-style map drawn entirely from the project's own flight data. No tiles, no API, no network.

### 5.1 Class shape

```java
public class RadarView extends StackPane {
    public RadarView(FlightManager flightManager) { ... }
    public void refreshFlights() { ... }   // re-read getAllFlights(), rebuild markers
    public void stopAnimation() { ... }    // stop the Timeline; call on close
    public List<String> getUnresolvedFlightIds() { ... }  // flights with an endpoint missing from the table
}
```

`RadarView` owns three layers, all in the same coordinate space:

- `Pane mapLayer` holds the map image.
- `Pane markerLayer` holds one `PlaneMarker` per flight.
- `RadarDetailsPanel` (hidden until a marker is clicked) sits on top, aligned to the right edge with a small margin.

### 5.2 The map layer

- `mapLayer` is a fixed 2:1 rectangle centred in the `RadarView`: width = `min(getWidth(), getHeight() * 2)`, height = width / 2, recomputed in a layout listener when the view resizes. Keeping 2:1 means the map keeps its proportions and the projection stays exact.
- `ImageView` fills `mapLayer` exactly: `fitWidth` and `fitHeight` bound to the pane's width and height, `preserveRatio(false)`. The source image is already 2:1 and equirectangular, so no distortion appears.
- The image is loaded once: `getClass().getResource("/airline/preview/resources/worldmap.png")`. It is a plain equirectangular world map, longitude -180 to 180 across the width and latitude 90 to -90 down the height.
- **If the image is missing or fails to load, do not crash and do not fetch anything.** Draw a fallback: a light background with a graticule (a line every 30 degrees of longitude and latitude), the equator and prime meridian slightly darker, and nothing else. The projection must still work, so the demo still proves the maths. Log one console line saying the map image was not found.
- Clip `markerLayer` to the map rectangle so a plane never draws outside the map.

### 5.3 Projection

Implement as two public static helpers so the maths is testable on its own:

```java
public static double xFor(double longitude, double width);   // (lon + 180) / 360 * width
public static double yFor(double latitude, double height);   // (90 - lat) / 180 * height
```

Use them for every marker position. Use `mapLayer.getWidth()` and `mapLayer.getHeight()` as the width and height, not the outer pane's size.

### 5.4 Positioning each plane

For each flight, resolve both endpoints to an `Airport` (section 5.5), then:

1. Compute the elapsed fraction:

   ```java
   long total = Duration.between(departure, arrival).toMillis();
   double f = total <= 0 ? 1.0
            : (double) Duration.between(departure, LocalDateTime.now()).toMillis() / total;
   f = Math.max(0.0, Math.min(1.0, f));
   ```

2. Interpolate linearly in latitude and longitude. Linear is the chosen rule here; do not implement great-circle maths.

   ```java
   double lat = originLat + (destLat - originLat) * f;
   double lon = originLon + (destLon - originLon) * f;
   ```

3. Handle the date line: if `abs(destLon - originLon) > 180`, add 360 to whichever longitude is negative before interpolating, then wrap the result back into -180..180 with `((lon + 180) % 360 + 360) % 360 - 180`. This stops a Tokyo to Los Angeles flight from sliding the wrong way across the whole map.

4. Place the marker at `xFor(lon, w)`, `yFor(lat, h)`.

Flights outside their window are still drawn, at the clamped endpoint, with marker opacity 0.35. Flights in the air use full opacity. That way the radar shows the whole schedule without hiding anything.

### 5.5 Airport table

Two small classes, both reusable, neither nested inside the radar:

```java
// src/airline/preview/Airport.java
public class Airport {
    private final String code;        // IATA, e.g. "CAI"
    private final String city;        // "Cairo"
    private final String country;     // "Egypt"
    private final String countryCode; // ISO 3166-1 alpha-2, e.g. "EG"
    private final double latitude;
    private final double longitude;
    public Airport(String code, String city, String country, String countryCode,
                   double latitude, double longitude) { ... }
    // getters for every field, plus toString() as "CAI - Cairo, Egypt"
}

// src/airline/preview/AirportTable.java
public final class AirportTable {
    public static List<Airport> all();                       // immutable copy
    public static Airport findByCode(String code);           // null when absent
    public static Airport findByCity(String city);           // case-insensitive, null when absent
    public static Airport resolve(String text);              // code first, then city, null when absent
}
```

- Exactly these 22 rows, in this order. Use these coordinates as given, do not look them up or round them further:

```java
new Airport("CAI", "Cairo",       "Egypt",         "EG",  30.1219,  31.4056),
new Airport("DXB", "Dubai",       "UAE",           "AE",  25.2532,  55.3657),
new Airport("DOH", "Doha",        "Qatar",         "QA",  25.2731,  51.6081),
new Airport("RUH", "Riyadh",      "Saudi Arabia",  "SA",  24.9576,  46.6988),
new Airport("JED", "Jeddah",      "Saudi Arabia",  "SA",  21.6796,  39.1565),
new Airport("IST", "Istanbul",    "Turkey",        "TR",  41.2753,  28.7519),
new Airport("LHR", "London",      "United Kingdom","GB",  51.4700,  -0.4543),
new Airport("CDG", "Paris",       "France",        "FR",  49.0097,   2.5479),
new Airport("FRA", "Frankfurt",   "Germany",       "DE",  50.0379,   8.5622),
new Airport("MAD", "Madrid",      "Spain",         "ES",  40.4936,  -3.5668),
new Airport("FCO", "Rome",        "Italy",         "IT",  41.8003,  12.2389),
new Airport("AMS", "Amsterdam",   "Netherlands",   "NL",  52.3105,   4.7683),
new Airport("JFK", "New York",    "United States", "US",  40.6413, -73.7781),
new Airport("LAX", "Los Angeles", "United States", "US",  33.9416,-118.4085),
new Airport("YYZ", "Toronto",     "Canada",        "CA",  43.6777, -79.6248),
new Airport("GRU", "Sao Paulo",   "Brazil",        "BR", -23.4356, -46.4731),
new Airport("JNB", "Johannesburg","South Africa",  "ZA", -26.1367,  28.2411),
new Airport("NBO", "Nairobi",     "Kenya",         "KE",  -1.3192,  36.9278),
new Airport("DEL", "Delhi",       "India",         "IN",  28.5562,  77.1000),
new Airport("SIN", "Singapore",   "Singapore",     "SG",   1.3644, 103.9915),
new Airport("NRT", "Tokyo",       "Japan",         "JP",  35.7720, 140.3929),
new Airport("SYD", "Sydney",      "Australia",     "AU", -33.9399, 151.1753),
```
- `AirportTable` holds the only static state in the feature: one immutable list. No lazy loading, no files, no network.
- The passport stamps reuse this table, so keep `Airport` and `AirportTable` free of any import from `RadarView`, `PassportOverlay` or JavaFX animation code. JavaFX is fine for nothing here; these two classes should be plain Java.
- `resolve()` is how the radar maps a flight's `getOrigin()` and `getDestination()` onto coordinates: try the code first, then the city name, case-insensitive and trimmed. If either endpoint does not resolve, skip that flight, add its ID to the unresolved list, and print one console line: `Radar: no airport for flight FL-1003 (origin "XYZ")`. Never throw, never draw a plane at 0,0.

### 5.6 Plane markers

```java
public class PlaneMarker extends Group {
    public PlaneMarker(Flight flight, double x, double y) { ... }
    public void moveTo(double x, double y) { ... }   // set layout or translate, do not rebuild the node
    public Flight getFlight() { ... }
    public void setOnPlaneClick(Consumer<Flight> handler) { ... }
}
```

- Body: a small filled `Circle` (radius 4) or a triangle `Polygon` pointing along the route. Either is fine. Colour it by `getFlightType()`: DOMESTIC, INTERNATIONAL, CHARTER each get one distinct colour, defined as constants.
- Hit target: a transparent `Circle` of radius 12 behind the body with `setPickOnBounds(true)` so clicking near the plane works.
- `moveTo` must reuse the node. Rebuilding markers every frame would be slow and would break hover and click.
- Rebuild the marker set only in `refreshFlights()`, not on the animation tick.

### 5.7 The animation

```java
Timeline timeline = new Timeline(new KeyFrame(Duration.millis(1000.0 / 60.0), e -> tick()));
timeline.setCycleCount(Animation.INDEFINITE);
timeline.play();
```

- Start it when the view is created. `stopAnimation()` stops it and is safe to call twice.
- `tick()` recomputes every plane's position from the current time and calls `moveTo`. It reads no manager and allocates no nodes.
- A `Timeline` at ~16.7 ms gives about 60 fps in practice. Do not use `AnimationTimer` unless the `Timeline` visibly stutters, and say so in your report if you switch.

### 5.8 Details panel

```java
public class RadarDetailsPanel extends VBox {
    public void show(Flight flight);
    public void hide();
}
```

- Shown on marker click, anchored to the right edge of the map area with a 16 px margin, about 260 px wide.
- Contents, all read from the `Flight` instance already in hand: flight ID, flight type, airline name, aircraft model and seat capacity, `origin -> destination`, departure, arrival, duration in hours and minutes, base price, computed price from `calculatePrice()`, both formatted to 2 decimals.
- A close button. Clicking empty map space hides it too. Pressing Esc hides it.
- Style it as a card: rounded corners, white background, soft drop shadow, 14 px padding. Do not edit the shared stylesheet; inline styles or a small `setStyle` string are fine here because this is a prototype.
- Empty or null text fields display `-`. Never `null` on screen.

### 5.9 What the radar must never do

- Never call `addFlight`, `removeFlight` or any setter on a flight.
- Never call into `airline.booking` or `airline.payment`.
- Never read a file or a URL.
- Never print every frame. Console output only for unresolved flights and the missing-map note.

---

## 6. Feature 2: Passport menu

A passport-shaped menu. A small passport cover sits in a corner of the app; clicking it opens a full-size open passport in the middle of the screen, and the passport's pages are the menu: passenger details, stamps, settings.

### 6.1 Two nodes, not one

The cover and the open passport are separate scene nodes with separate font sizes. Do not build the cover by scaling down the open passport: scaled text turns blurry, and the passport is the one place where text must stay crisp.

```java
// the small cover, placed by whoever hosts it
public class PassportCover extends StackPane {
    public PassportCover(Passenger passenger);   // passenger may be null: cover still renders
    public void setOnCoverClick(Runnable handler);
}

// the full-size passport in an overlay
public class PassportOverlay extends StackPane {
    public PassportOverlay(Passenger passenger, StampSource stampSource);
    public void setCoverNode(Node cover);   // the small cover, so the overlay can fade it out
    public void open();     // plays the open sequence
    public void close();    // plays the close sequence
    public boolean isOpen();
}
```

`PassportCover` is roughly 72 x 96 px: a rounded rectangle in a deep cover colour (deep blue or oxblood), a 2 px gold inner border, the word `PASSPORT` in small gold letterspaced caps, and a small gold circle as the emblem. Cursor becomes a hand on hover, plus a small lift on hover (scale 1.03).

`PassportOverlay` is added as the last child of a `StackPane` host so it draws above everything. It starts invisible (`visible=false`, `opacity=0`). It contains, bottom to top:

1. `Rectangle backdrop`, filling the overlay, black at 0.55 opacity when open, 0 when closed. Clicking it closes the passport. Do not let clicks on the passport body reach it.
2. `StackPane passport`, the open booklet, about 720 x 480, centred. Two pages side by side in an `HBox`, each with a light cream background, a thin border and a faint centre gutter shadow.

### 6.2 The open sequence

Total about 550 ms, in this order, and only one run at a time (ignore a second click while it plays):

1. `passport.setVisible(true)`, then `backdrop` `FadeTransition` 0 to 0.55 over 180 ms.
2. `PassportCover` fades out over 120 ms, then `setVisible(false)`. The overlay does not own the cover, so expose it through a setter: `setCoverNode(Node cover)` on `PassportOverlay`, called by the host, so the overlay can fade the exact cover that was clicked.
3. `passport` becomes visible and plays a `ParallelTransition`:
   - `ScaleTransition` from 0.15 to 1.0 over 250 ms, `Interpolator.EASE_OUT`,
   - `TranslateTransition` from 40 px below to 0 over 250 ms, same interpolator.
4. The passport takes focus so Esc works.

Cover opening flourish: `ScaleTransition` on the cover's `scaleX` from 1 to 0 over 150 ms with `EASE_IN`, run at step 2. A `RotateTransition` on `rotateY` from 0 to -90 with a `PerspectiveCamera` on the cover's parent is an acceptable alternative, but pick one, keep it at step 2, and do not add a camera if you use the scale version.

### 6.3 Layout of the open passport

- **Left page, fixed:** the identity page. A placeholder portrait (a rounded rectangle with the passenger's initials), then name, passport number, nationality, email, phone, and role. Large name, small labels, a thin gold rule between blocks. This page never changes.
- **Right page, the menu:** swaps between `PassportPage.DETAILS`, `STAMPS` and `SETTINGS`.
- **Tab strip:** three small labels along the bottom edge of the right page (`Details`, `Stamps`, `Settings`). The active one is underlined in gold. They are `Label`s with a hand cursor, not `Button`s, so they look like passport tabs.
- **Close affordance:** a small `x` in the top-right corner of the booklet, plus Esc and the backdrop.

### 6.4 Page changes

`PassportPage` is an enum: `DETAILS`, `STAMPS`, `SETTINGS`.

Switching pages:

```java
ScaleTransition out = new ScaleTransition(Duration.millis(200), currentPageNode);
out.setFromX(1); out.setToX(0);
ScaleTransition in = new ScaleTransition(Duration.millis(200), nextPageNode);
in.setFromX(0); in.setToX(1);
ParallelTransition turn = new ParallelTransition(out, in);
turn.setInterpolator(Interpolator.EASE_IN_OUT);
```

- The next page node is visible before the turn starts, so the two pages cross over rather than the right page blinking empty.
- On finish: hide the old page node, set the current page, enable the tabs again.
- Ignore tab clicks while a turn is running.
- Page nodes are built once and reused; do not rebuild a page on every switch. Rebuild only the stamps when the stamp source changes.

### 6.5 Stamps page

The stamps come from bookings, but M3's `BookingManager` is not finished. So the stamps page depends on a small interface, not on `Booking`:

```java
// one journey, in the smallest shape the stamp needs
public class StampRecord {
    private final String bookingId;     // the seed for position and the dedupe key order
    private final String flightId;
    private final String originCode;    // IATA
    private final String destCode;      // IATA
    private final String country;       // resolved country name of the destination
    private final String countryCode;   // ISO alpha-2
    private final LocalDateTime date;   // travel date, normally the arrival date
    public StampRecord(String bookingId, String flightId, String originCode, String destCode,
                       String country, String countryCode, LocalDateTime date) { ... }
    // getters for every field
}

public interface StampSource {
    List<StampRecord> stampsFor(Passenger passenger);
}

// hardcoded test data, used until M3 lands
public class StubStampSource implements StampSource { ... }
```

Rules for the stamps page:

- **One stamp per country, not per flight.** Keep a `Set<String>` keyed by `countryCode` (fall back to `country` when the code is blank). Sort the records by `bookingId` first, then take the first record per country. That makes the choice deterministic, so a passenger with two trips to the same country gets one stamp and always the same one.
- **Stamp node:** a `Group` built by `StampView` (`public class StampView extends Group` with a constructor `StampView(StampRecord record)`):
  - an `Ellipse` or `RoundedRectangle` outline, 2 px stroke, no fill, about 150 x 84,
  - the country name in bold at 13 px,
  - the airport code in 11 px, letter-spaced,
  - the date at 10 px, formatted `dd MMM yyyy`,
  - rotated between 3 and 8 degrees,
  - `opacity` 0.85,
  - ink colour picked from a small palette of four (deep blue, dark red, dark green, dark purple) so the page looks like real stamp ink.
- **Position:** the stamps area is a grid of 3 columns by 3 rows of cells inside the right page, below the page title, which keeps the top 60 px free so no stamp ever sits over text. Assign each stamp a cell by shuffling the cell index list with the stamp's seeded `Random` and taking the next unused cell, then jitter the position by up to 10% of the cell size so the grid does not look mechanical. Each stamp stays fully inside its cell, which is why stamps never overlap each other or the title.
- **Seed:** `new Random(record.getBookingId().hashCode())`. `String.hashCode` is specified by the Java language and stable across runs, so the same booking always lands in the same place, with the same angle and the same ink.
- **More than 9 countries:** the stamps page paginates internally into sub-pages of 9. Turning a sub-page uses the same scaleX 1 to 0 / 0 to 1 `ParallelTransition` as section 6.4, with a small `1 / 3` page counter under the grid. Do not let stamps overflow the page.
- **Appear animation:** when the stamps page becomes visible, each stamp plays `ScaleTransition` 1.4 to 1 over 180 ms plus `FadeTransition` 0 to 0.85 over 180 ms in a `ParallelTransition`, staggered by 40 ms per stamp. Play it on first visit only; later visits show the stamps already in place, so the page does not flicker every time the user switches back.
- **Empty state:** no records means one centred label, `No journeys yet`, and no exception.
- **Stub content:** `StubStampSource` returns 6 records across 5 countries, including one country twice, so the dedupe is visible in the demo. Use real codes from `AirportTable` and resolve the country and country code from the table rather than typing them twice. Dates spread over the last year. Booking IDs shaped like the contract: `BK-4001` upward.
- **When M3 lands:** replacing the stub is one line in `PreviewApp`, a `BookingStampSource` that calls `BookingManager.getBookingsByPassenger(passengerId)` and `FlightManager.findById(booking.getFlightId())`, and resolves the destination country through `AirportTable`. Do not write that class now. Do leave a short comment in `StubStampSource` naming what it will be replaced with.

### 6.6 Details page

The right-hand `DETAILS` page reads only the logged-in `Passenger` (M2, finished, so this works today):

- wallet balance, formatted to 2 decimals with a currency label,
- role, from `getRole()`,
- number of bookings, from `getBookingIds().size()`,
- the last up to five booking IDs, in a monospace list, with a note that the full list lives in My Bookings,
- email, phone, passport number and nationality repeated compactly.

Any blank or null field shows `-`. If the passenger is null, the page shows `Not signed in` and the rest of the passport still opens, so the layout can be tested without a login.

### 6.7 Settings page

Local view preferences only, stored as fields on `PassportOverlay`. No file I/O, no other module, nothing persisted:

- `Reduce motion` checkbox: when checked, page turns and stamp entry play at zero duration and the open sequence shortens to a single fade.
- `Animation speed` slider, 0.5x to 1.5x: multiplies every `Duration` in the passport by `1 / speed`, so a demo can be slowed down for the presentation.
- A `Reset` label that returns both to default.

Keep this page small. It is a demo surface, not a settings system.

### 6.8 Closing

- Esc, the small `x`, and a click on the dim area all call `close()`.
- Close sequence, about 250 ms: `backdrop` fades 0.55 to 0, the passport scales 1 to 0.15 and drops 40 px in a `ParallelTransition`, then `passport.setVisible(false)`, `setVisible(false)` on the overlay, and the cover fades back in and becomes clickable again.
- Esc handling: attach `scene.addEventFilter(KeyEvent.KEY_PRESSED, ...)` in `open()` and remove the same filter in `close()`. Never leave a filter attached after closing, and never add it twice.

---

## 7. Preview harness, so both features run today

`PreviewApp` is a `javafx.application.Application` that runs without M5's `MainFrame`, so nothing depends on unfinished modules.

```java
public class PreviewApp extends Application {
    @Override public void start(Stage stage) {
        FlightManager flightManager = new FlightManager();   // preview rig only
        // add 8-10 flights through addFlight(...) with times relative to LocalDateTime.now()
        Passenger passenger = /* one RegularPassenger or VIPPassenger built from M2's constructor */;
        ...
    }
}
```

Requirements for the harness:

- **Flights:** 8 to 10, all three flight types, covering at least four routes, with times spread around the current moment: two flights that departed 1 to 4 hours ago and are still in the air, two departing in the next few hours, one that arrived an hour ago, one long haul still in the air. Build the times from `LocalDateTime.now()` so the demo always shows moving planes no matter when it runs. Use real aircraft and airline objects from M1's constructors, and use IDs shaped like `FL-1001`.
- **Passenger:** one passenger with a passport number, a nationality, a wallet balance and a few booking IDs. Do not log in through `UserManager`; construct the object directly for the rig.
- **Layout:** a root `StackPane` holding `RadarView` filling the area, the `PassportCover` aligned top-right with a 20 px margin, and the `PassportOverlay` added last with `setCoverNode(cover)`. Window 1280 x 800, title `Preview - radar and passport`.
- **Stop on close:** `stage.setOnCloseRequest` and `stop()` call `radarView.stopAnimation()`, so no timeline keeps running after the window closes.
- Do not touch `Main.java`, `ReservationSystem`, or `Navigator`. Run `PreviewApp` from your IDE run configuration, or from the build tool if its JavaFX plugin lets you point at a different main class without editing the build file.

---

## 8. Coding rules for this task

- Plain JavaFX, no FXML files, no CSS file. Inline styles and constants are fine; this code is a prototype that will be merged by hand.
- Every animation duration and every colour you use more than once becomes a `private static final` constant at the top of its class.
- No `Thread.sleep`, no `Platform.runLater` loops, no manual frame loops. JavaFX transitions and one `Timeline` only.
- No static mutable state anywhere except `AirportTable`'s immutable list.
- Public methods get a one-line Javadoc saying what they do. No comment blocks explaining the obvious.
- Keep `Airport` and `AirportTable` free of JavaFX imports and free of any reference to `RadarView` or `PassportOverlay`. The stamps page depends on the table; the table must not depend on anything.
- Nothing in this package may import `airline.booking`, `airline.payment`, `airline.storage`, `airline.ui` or `airline.exceptions`.
- Catch nothing silently. A missing map image or an unresolved airport prints one clear console line and degrades; it does not throw.

---

## 9. Acceptance criteria

Run `PreviewApp` and check each item. Report the result of each as pass or fail, with what you saw.

### Radar

1. The map fills a 2:1 area and stays 2:1 when the window is resized; markers stay aligned to their positions while resizing.
2. At least 5 plane markers are visible at once.
3. Planes move smoothly and continuously. No stutter, no jumping backwards, no plane teleporting across the map.
4. A flight that departed about 3 hours ago and lands in an hour sits roughly three quarters of the way along its route. A flight that already arrived sits exactly on its destination. A flight departing in 3 hours sits exactly on its origin at 35% opacity.
5. A long haul that crosses the date line travels the short way, not across the whole map.
6. Clicking a marker opens the details panel with that flight's ID, route, times, aircraft and price, all formatted, no `null` on screen.
7. Clicking empty map space and pressing Esc both hide the details panel.
8. The console shows only unresolved-airport lines, if any, and nothing per frame.
9. With the network disconnected, everything still works.
10. After closing the window, CPU for the process drops back to idle (the timeline stopped).

### Passport

1. The cover is visible in the top-right corner and readable at that size, with crisp text.
2. Clicking it plays the open sequence in about half a second: backdrop dims, cover fades, passport rises and scales in from 0.15.
3. The open passport is centred, about 720 x 480, with a fixed identity page on the left and a menu page on the right.
4. The left page shows the passenger's name, passport number, nationality, email, phone and role, with `-` for anything missing.
5. The three tabs switch pages with the scaleX cross-over, and only one page is visible when the turn finishes.
6. Esc closes the passport; a click on the dim area closes it; a click inside the passport body does not.
7. After closing, the cover is back and clicking it again opens the passport cleanly, with no doubled key filter and no doubled animation.
8. Text at full size is sharp, and the cover is not a scaled copy of the passport.
9. The stamps page shows 5 stamps for the 6 stub records, because one country repeats.
10. Every stamp shows country name, airport code and date, rotated a few degrees, in one of the ink colours.
11. Stamps appear with the pop and fade, staggered, the first time the page opens.
12. Leaving the stamps page and coming back shows the same stamps in the same places at the same angles. Restarting the app and coming back again also shows the same places, because the seed is the booking ID.
13. No stamp overlaps another stamp, and no stamp overlaps the page title or the page counter.
14. A stamp source returning an empty list shows `No journeys yet` and no exception.
15. `Reduce motion` turns the animations off and the passport still opens, closes and changes pages.
16. A `null` passenger shows `Not signed in` on the details page and the passport still opens.

### Build

1. The project compiles with no new warnings in your files.
2. No file outside `src/airline/preview/` was created, modified or deleted. Confirm this explicitly in your report, for example with `git status --short`.
3. No new dependency appears in the build file.

---

## 10. Report back

When you are done, report:

- the files created, with full paths,
- any project signature that differed from section 4, and how you handled it,
- which acceptance items passed and which did not, with what you saw,
- anything you had to decide that this document did not settle,
- the one-line package change needed later to move `RadarView` into `airline.ui` for M5, and the two classes (`Airport`, `AirportTable`) that the stamps page and later features share.

Stop and ask instead of guessing in these cases: a required getter is missing or named differently, the JavaFX dependency is absent, a flight's origin or destination matches no airport for most seeded flights, or anything in the task would require editing another member's package.
