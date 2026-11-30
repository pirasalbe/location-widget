# Location Widget (Android)

A resizable Material You home-screen widget that shows your current location, as a map or as the Earth.

## Requirements (as specified)

1. Android widget following the latest Material Design guidelines (Material 3 / Material You, dynamic color, rounded corners).
2. Shows the current location only; simple.
3. **Map mode**: Cartogram-like, multiple themes/styles, some Google-Maps-like, some more aesthetic.
4. **Earth mode**: Google-Earth-like globe showing your location (see https://itoolab.com/location/ios-16-earth-wallpaper/). Adjustable zoom and angle. Optional (toggleable) weather/clouds.
5. Settings: configurable refresh rate; never so aggressive that it drains the battery.
6. Fully resizable and adaptive: 1x1 small but understandable; 2x2, 3x3, 4x4 progressively larger, clearer and more detailed.
7. Lives in a GitHub repo; every change builds a new APK automatically.

## What's implemented

- Launcher icon (adaptive + themed/monochrome) and a widget-picker preview.
- Map: Voyager (Google-like), Light, Dark, Dusk + Sand (duotone, "aesthetic"), Terrain, Satellite, plus MapTiler Streets / Outdoor / Watercolor (API key).
- Earth: software-rendered orthographic globe from NASA GIBS imagery, atmosphere glow, zoom + angle sliders, real daily satellite cloud imagery (toggle).
- Settings: only the controls for the selected mode are shown, every change updates a live preview, and quantity controls have a numeric field next to the slider (type a value or drag — both stay in sync).
- API keys: CARTO and MapTiler styles show a key input with provider-specific instructions and a link to get a key. Each provider's key is stored locally and kept separate.
- Size classes: 1x1 pin only, zoomed out; 2x2 + place name; 3x3 + coordinates; 4x4 + last-updated and style.
- Battery: WorkManager (15 min to 6 h, default 1 h), network required, skipped when battery low, balanced-power location, aggressive disk caching of tiles/imagery, no polling on resize.
- CI: `.github/workflows/build.yml` builds on every push/PR, uploads the APK as an artifact, and publishes a GitHub Release on `main`.

## Get started

Open the repo's **Actions** tab; the APK appears under **Releases** (and as a run artifact) a few minutes later.

On your phone: install the APK (allow "install unknown apps"), open the app, tap **Grant location access** (allow "all the time" for background refresh), pick settings, **Apply**, then add the widget from the home-screen widget picker.

Local build (optional): Android Studio > Open the folder > Run.

## Notes

- Map tiles come from CARTO, OpenTopoMap, Esri and MapTiler; check their usage terms before publishing the app. CARTO and MapTiler styles need a free API key, which you can paste directly in the app settings.
- The APK is debug-signed. Add a release keystore as GitHub secrets if you want a signed release build.
