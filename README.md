# NovaGPS

Android GPS test utility by Novacraft Technology. Android 8+ with an updated Android System WebView. No ads, account, analytics or purchases.

## Setup

1. Enable device Location. In Android settings open About phone and tap Build number seven times if Developer options are hidden. Some manufacturers use a different menu.
2. Open Setup in NovaGPS. Grant location while using the app. Allow notifications for the Stop shortcut on Android 13+. If denied, use App settings.
3. In Developer options choose Select mock location app → NovaGPS. Return to the app.
4. Tap a point, search a place or enter latitude, longitude. Single pin supports a joystick while running. In Route mode add more points or import GPX using Settings. Choose speed, altitude, accuracy, loop or a stop timer.
5. Start GPS while the app is visible. Stop in the app or from its foreground notification. After testing you can clear the mock app selection in Developer options.

## Scope and privacy

For authorized tests. Android marks test locations as mock. Other apps may receive these coordinates, ignore them or use a different provider. Version 1.1 adds Google Play services fused mock mode, enabled by default in Settings. All apps using this provider can be affected. Stop the simulation before using navigation or sharing real locations. This does not change IP location.

- **Accepted** means Google acknowledged a mock update.
- **Mock verified** means the last check returned a mock point with a matching timestamp or newer and within the configured accuracy (minimum tolerance 5 m). This is checked about every three seconds, not a guarantee of what any particular app receives.
- **Readback unconfirmed** can occur with approximate location access or a stale reading. Check precise location permission and Google Play services. Avoid sharing your location if you are unsure which position is being sent.
- **Unavailable** indicates Google mock mode was not enabled. The GPS test provider runs independently. Stop GPS and retry setup. If a reset fails, remove NovaGPS as the selected mock app in Developer options. Verify on your device before relying on results. Android may suspend updates during sleep.

Routes interpolate between waypoints without road snapping. At the destination the last position is held until stopped. Loop connects the last point to the first. GPX import merges track segments, supports 10,000 points up to 3 MB, and replaces the draft. Save existing work first.

Map tiles use [OpenStreetMap](https://www.openstreetmap.org/copyright) and share the viewed area with the tile server. Follow the [tile usage policy](https://operations.osmfoundation.org/policies/tiles/) and arrange a suitable tile provider before scaling up. Android Geocoder handles searches, which may go to a network service. Saved items, drafts, last session and recent history are local. Clearing app storage removes them. GPX uses the system file picker. No broad storage or always-on background location permission.

## Build a test APK

Linux with JDK 17+, Android SDK platform 36, build tools 35.0.0, zip, unzip, curl, tar and ANDROID_HOME set. Run `bash build.sh`. Dependencies are fetched from Google Maven and Maven Central and verified against dependencies.sha256. The script checks the Leaflet 1.9.4 archive hash, bundles its BSD license and creates a development key under out/. Keep the key private. For distribution use a separate protected signing key. Output is out/NovaGPS.apk. Different keys require uninstalling the old version first, which deletes app data.

Run route tests with `javac -d out src/Track.java tests/TrackTest.java && java -ea -cp out TrackTest`.

## 1.2 • Share a selected point

Tap Share pin, check the coordinates and choose WhatsApp or WhatsApp Business. This hands off a static Google Maps URL to the app. Confirm the recipient and send there. GPS simulation is optional. The share sheet freezes the point at the time it opens, even on a running route. Preview sends the selected coordinates to Maps. No contacts permission is used.

For a device check, start a stationary single pin, grant precise location and tap Test GPS. It requests a fresh Google fused reading, rejects non-mock readings and compares distance against a 5 m threshold. This cannot determine which location another app will use. Avoid sharing your actual current or live location if you want to share only the selected map point.

Run the pin test with `javac -d out src/Pin.java tests/PinTest.java && java -ea -cp out PinTest`. After building, run `python tests/ui.py` with Playwright and Chromium installed. Set CHROME to a custom Chromium executable if needed. The UI test simulates the native bridge and does not contact WhatsApp.

## 1.3 • Android provider checks

Android Network + Fused is enabled by default alongside GPS. The Google Play services option is independent. Only enable simulation on a device where you want other apps to see mock coordinates. Each Android test channel uses the same point and timestamps. Stop removes installed test providers and requests that Google mock mode end. Check real navigation after stopping.

The status line compares each last known Android reading every 1.5 seconds. Match requires a mock reading within 5 m and 2.5 seconds of the submitted point. Moving quickly or using approximate location can produce mismatches. Stale, Different, Non-mock and Unavailable mean that channel could not confirm the latest point. If in doubt, do not share a current or live location. A match does not guarantee what an independent app receives.

For an on-device check use a single stationary pin, wait for status and tap Test GPS. Compare the result with a separate map preview without sending a message. Stop and verify the phone returns to real location. No messaging app is controlled by NovaGPS.

Local test doubles exercise Android provider lifecycle, matching, stale and non-mock readings, partial failure and cleanup. Run from the project root with a JDK.

```sh
javac -d out/testclasses src/Providers.java tests/sim/*.java
java -ea -cp out/testclasses in.novacraft.novagps.ProviderTest
```

## 1.4 • Battery & service

Open Battery & service on the map. Allow notifications and complete Setup. Select a pin or route, configure a timer and tap Save current setup to notification. The Start action runs this saved snapshot even after editing the map. Save it again to replace it. Remove Start shortcut clears the snapshot. While running, expand the foreground notification to pause, resume or stop. Pausing holds the point, keeps sending mock readings and does not pause the timer. Stop restores the saved shortcut if configured. There is no automatic start after reboot.

The auto-stop timer accepts 1–1440 minutes or 0 for off. Setting it while running starts a new countdown from now for the current run. The service checks elapsed time each cycle and schedules a backup inexact idle alarm. Device sleep and Android power management can delay the stop. Screen-off support uses a renewed, time-limited partial CPU wake lock and can increase power use. Turn it off before starting if unnecessary. Battery optimization settings opens the Android system list. NovaGPS never changes this preference automatically.

The panel shows device battery level, charging connection, net change in percentage points, elapsed time, wake lock, update count and gaps over five seconds. Battery change includes all apps and charging. Health tracks the service loop independently of mock provider acceptance. Android may suspend or terminate services. An unclean shutdown is flagged when the app next opens.

Run the timer and battery checks with `javac -d out src/SessionStats.java tests/SessionStatsTest.java && java -ea -cp out in.novacraft.novagps.SessionStatsTest`. For a physical test, save a two-minute session, start it from the notification, pause and resume, lock the screen for one minute and check elapsed time and gaps. Check the timer summary after expiry, then start again and use Stop. Confirm real location returns before relying on it.

## 1.5 • Real Location

End any active WhatsApp live share first if recipients should not see your real position. Tap Real Location → Stop simulation & check location. This ends the device-wide test, removes Android test providers when authorized, turns off Google mock mode and requests a fresh reading from Google Play services. Keep NovaGPS open during the check. It reports accuracy without displaying or saving your real coordinates. The map still shows the test pin.

Check the preview inside WhatsApp before starting a new share. NovaGPS cannot change a previously sent static pin, end a WhatsApp share or guarantee which reading another app will use. If reset is unconfirmed, set Select mock location app to None in Developer options, turn on device location, grant precise access and retry.

Run freshness checks with `javac -d out src/RealFix.java tests/RealFixTest.java && java -ea -cp out in.novacraft.novagps.RealFixTest`.
