# GameNav Auto

A Google Maps-style Android & **Android Auto** turn-by-turn navigation app with video game-inspired vector map themes — built 100% on open-source map & routing APIs (**MapLibre + OpenFreeMap + OSRM + Photon/Nominatim**) with **zero API keys or subscriptions required**.

## Features

- **3 Handcrafted Game-Inspired Map Themes** (synced live between phone & Android Auto):
  - **Vice Neon** (*GTA 6 Style*): Sunset neon-pink highways, electric-cyan avenues, glowing turquoise shorelines, and 3D synthwave buildings.
  - **Tactical Ops** (*Warzone Style*): Dark charcoal-olive military terrain, amber supply routes, wireframe sector boundaries, and tactical cyan waypoints.
  - **Los Santos Classic** (*GTA V Style*): Iconic flat-slate radar minimap, crisp high-contrast white roads with dark casings, and purple GPS route path.
- **In-Game Business & Location Blips** (rendered live from OpenFreeMap `poi` & `aerodrome_label` vector tiles on both Phone & Android Auto):
  - Real businesses & landmarks appear with custom theme-specific blips — **GTA-style** Gas Pumps, Pay 'n' Spray wrenches, Bank `$` icons, Hospital crosses, Police shields, Burger Shot food, Nightclub cocktails, Clothing shirts, Gyms, Safehouses, Airports, and **Warzone-style** Buy Station shopping carts, Loadout crosshairs, Stronghold shields, and Exfil jets!
  - Tap any business icon on the map to immediately preview directions and start turn-by-turn navigation.
- **Google Maps-Style Experience**:
  - Floating search bar with live autocomplete, recent destinations, and quick category chips (**Gas**, **Food**, **Coffee**, **Parking**, **Groceries**).
  - **Long-press anywhere on the map** to drop a pin and get directions.
  - **Primary & Alternate Routes** with ETA, distance, and expandable turn-by-turn steps.
  - **Turn-by-Turn Navigation** with 3D tilted chase camera, directional vehicle puck, "Then..." next-turn preview, live speedometer + compass, **TTS voice guidance** (with car audio ducking), and **automatic off-route rerouting**.
  - **Built-in Drive Simulator** (`1x` / `2x` / `4x` speed) + curated demo drives so you can test turn-by-turn navigation and Android Auto right away.
- **Native Android Auto Support (`androidx.car.app`)**:
  - High-FPS MapLibre rendering on the car screen via `VirtualDisplay` + `Presentation`.
  - Full `NavigationTemplate` with turn cards, `TravelEstimate` ETA, instrument cluster updates via `NavigationManager`, `SearchTemplate`, `MapWithContentTemplate` route preview, and an in-car **Game Map Themes** switcher.

## Building

```bash
gradle assembleDebug testDebugUnitTest
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Installing & Testing on Android Auto

1. Install `app-debug.apk` on your Android phone (Android 8.0+ / Android 11+ recommended for wireless Android Auto).
2. Because Android Auto hides sideloaded (non-Play-Store) apps by default, enable **Unknown sources** once on your phone:
   - Open **Settings → Connected devices → Connection preferences → Android Auto** (or search **Android Auto** in Settings).
   - Scroll to the bottom and tap **Version** 10 times to enable **Developer settings**.
   - Tap the top-right **⋮ menu → Developer settings → Unknown sources** (turn ON).
3. Plug into your car (or connect wireless Android Auto) — **GameNav Auto** will appear in your Android Auto app launcher!
4. You can also test on desktop using Google's **Android Auto Desktop Head Unit (DHU)**.

*Disclaimer: GameNav Auto is an independent, unofficial navigation app. Map styles are original artistic themes inspired by video game aesthetics and are not affiliated with or endorsed by any game developer or publisher.*
