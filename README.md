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
- Settings: only the controls for the selected mode are shown, every change updates a live preview, and quantity controls have a numeric field next to the slider (type a value or drag — both stay in sync). The live preview stays pinned to the top third of the screen while the settings scroll below it.
- Map style mode: **Manual** (always use the selected style) or **Auto system** (separate **Light style** / **Dark style**, automatically follows Android system light/dark mode; widget re-renders on configuration changes).
- Map widget theme: **Match style / Light / Dark** overlay for map mode.
- Earth angles: adjust **tilt (up/down)** and **rotate (left/right)** while keeping your location centred.
- Widget interaction: tap to refresh, double-tap to open settings (see [Widget interaction](#widget-interaction)).
- API keys: CARTO and MapTiler styles show a key input with provider-specific instructions and a link to get a key. Each provider's key is stored locally and kept separate.
- Size classes: 1x1 pin only, zoomed out; 2x2 + place name; 3x3 + coordinates; 4x4 + last-updated and style.
- Battery: WorkManager (15 min to 6 h, default 1 h), network required, skipped when battery low, balanced-power location, aggressive disk caching of tiles/imagery, no polling on resize.
- CI: `.github/workflows/build.yml` builds on every push/PR, uploads the APK as an artifact, and publishes a GitHub Release on `main`.

## Get started

Open the repo's **Actions** tab; the APK appears under **Releases** (and as a run artifact) a few minutes later.

On your phone: install the APK (allow "install unknown apps"), open the app, tap **Grant location access** (allow "all the time" for background refresh), pick settings, **Apply**, then add the widget from the home-screen widget picker.

Local build (optional): Android Studio > Open the folder > Run.

## API keys

CARTO's raster basemaps now require a key (since 25 September 2026), and the MapTiler styles need one too. Keys are entered in the app settings, stored only on the device, and never committed to the repo.

| Provider | Get a key | Notes |
| --- | --- | --- |
| CARTO | <https://carto.com/basemaps/apikey/> | Free tier; used as `?key=…` on CARTO basemap URLs. |
| MapTiler | <https://cloud.maptiler.com/account/keys/> | Free tier. Guide: <https://docs.maptiler.com/guides/developer/credentials/api-key/> |

Select a style that needs a key, paste the key into the **API key** field, then tap **Apply**. The preview shows `key needed` until a key is present.

## Widget interaction

- **Tap once** on the widget to refresh it (fresh location + imagery).
- **Tap twice quickly** to open settings.
- Long-press is handled by the launcher itself (usually widget move/resize/remove), so the app cannot reliably use it for its own action; double-tap is the supported “open settings” gesture.

## Versioning

The version is `1.0.<patch>`, where the major/minor parts are hard-coded in `app/build.gradle.kts` and the patch is filled automatically:

- In CI: `GITHUB_RUN_NUMBER` (so every run gets a higher version).
- Locally: `0`, or pass `-PbuildNumber=<n>` to Gradle.

`versionCode` is derived as `major * 10_000_000 + minor * 100_000 + patch`, and both values are embedded in the APK. The current version is shown at the bottom of the app's settings screen.

## Signing releases (optional)

GitHub Actions does **not** sign with a stable key by default. Debug APKs built on ephemeral runners use a throwaway debug keystore, so a new build can fail to install over an older one (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). To ship updates that install cleanly, add your own release keystore.

1. Create a keystore (keep it and its passwords backed up — losing it means you can no longer update installed apps):

   ```sh
   keytool -genkeypair -v -keystore release.jks -alias location-widget \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Base64-encode it:

   ```sh
   # Linux
   base64 -w0 release.jks > release.jks.b64
   # macOS
   base64 -i release.jks -o release.jks.b64
   ```

3. In the GitHub repo, open **Settings → Secrets and variables → Actions** and add these repository secrets (see the [GitHub secrets guide](https://docs.github.com/en/actions/security-for-github-actions/security-guides/using-secrets-in-github-actions)):

   | Secret | Value |
   | --- | --- |
   | `SIGNING_KEY_BASE64` | Contents of `release.jks.b64` |
   | `SIGNING_STORE_PASSWORD` | Keystore password |
   | `SIGNING_KEY_ALIAS` | Key alias (`location-widget` above) |
   | `SIGNING_KEY_PASSWORD` | Key password |

4. The workflow checks for all four secrets on every run. If they are present it builds and publishes a signed `assembleRelease` APK; otherwise it falls back to `assembleDebug`. No workflow changes are needed after adding the secrets.

For local release builds, set `SIGNING_KEY_FILE` (path to the `.jks`), `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD` in the environment, then run `gradle assembleRelease`. Set either all four or none — Gradle rejects a partial configuration. Alternatively, create a gitignored `keys/keystore.properties` with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`; environment variables take precedence. See the [Android app-signing guide](https://developer.android.com/studio/publish/app-signing) for background.

## Notes

- Map tiles come from CARTO, OpenTopoMap, Esri and MapTiler; check their usage terms before publishing the app.
- Keystores and their passwords are gitignored (`keys/`, `*.jks`, `*.keystore`, `*.b64`, `keystore.properties`). Never commit them.

## License

Copyright (C) 2026 pirasalbe.

This program is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version**. (`GPL-3.0-or-later`.)

This program is distributed in the hope that it will be useful, but **WITHOUT ANY WARRANTY**; without even the implied warranty of **MERCHANTABILITY** or **FITNESS FOR A PARTICULAR PURPOSE**. See the `LICENSE` file for details.
