# Gramophone — Local Music Player (Design & Android Handoff)

A minimal, tactile local-file music player built around an **orbital wheel navigation** pattern and **Google Chromium Blue** Material 3 theming with full Light and Dark mode support.

This repository keeps the Android app project at the root while storing the exported Stitch design files under `design/`, ready to be turned into a native Android app (Jetpack Compose + Material 3 + Media3) using Google AI Studio or Android Studio.

---

## 1. Repository Structure

| Path | Purpose |
| :--- | :--- |
| `README.md` | Project overview and Android implementation guide (repo root). |
| `design/DESIGN.md` | Canonical design system: color roles (Light & Dark), typography, spacing, shapes, and elevation rules. |
| `design/<Screen Name>/` | One folder per screen containing `code.html` (interactive HTML with inline Tailwind config), `screen.png` (visual reference), and `images/` (assets used by that screen). |
| `design/ic_launcher_foreground.svg` & `design/ic_launcher_background.svg` | Android adaptive launcher icon vector assets (also previewed in `design/Android Adaptive Icon Preview/`). |

> **Note for AI Studio:** Each screen's `code.html` is self-contained (its Tailwind theme config is embedded directly in `<head>`), and `screen.png` provides the exact rendered visual reference.

---

## 2. Canonical Screens & Navigation Flow

All screens share a `390×884` mobile layout, a consistent header (back button + title on the left, Settings gear on the right), and a persistent bottom **Mini-Player** (except Start Screen).

1. **Start Screen** — `design/Start Screen/code.html` (`screen.png`)
   - Brand splash screen with the adaptive icon foreground over a circular disc backdrop (adapts to Light & Dark modes).
   - Routes to **Home Screen**.
2. **Home Screen** — `design/Home Screen/code.html` (`screen.png`)
   - 5-item orbital wheel menu: **Albums**, **Artists**, **Recently Played**, **Recently Added**, and **Search**.
   - Includes an inline search overlay and Settings gear button.
3. **Albums Screen** — `design/Albums Screen/code.html` (`screen.png`)
   - 7-pill orbital wheel of albums with quick Play action.
   - Tapping an album opens **Album Detail**.
4. **Album Detail** — `design/Album Detail/code.html` (`screen.png`, `images/`)
   - Arc-faded album cover backdrop, album title, and tappable artist link in header (`-> Artist Detail`).
   - 7-track orbital wheel (`01`–`07`). Tapping a track starts playback and updates the progress timer (no per-track overflow menu).
5. **Artists Screen** — `design/Artists Screen/code.html` (`screen.png`)
   - 7-pill orbital wheel of artists.
   - Tapping an artist opens **Artist Detail**.
6. **Artist Detail** — `design/Artist Detail/code.html` (`screen.png`, `images/`)
   - Orbital wheel mixing the artist's albums and single tracks.
   - Album pills show a Play/Pause action button and navigate to **Album Detail** on tap; single tracks play directly with no secondary action button.
7. **Recently Added Screen** — `design/Recently Added Screen/code.html` (`screen.png`, `images/`)
   - 7-pill orbital wheel of recently added albums/tracks with album and artist routing.
8. **Recently Played Screen** — `design/Recently Played Screen/code.html` (`screen.png`, `images/`)
   - 7-pill orbital wheel of recently played items with album and artist routing.
9. **Now Playing** — `design/Now Playing/code.html` (`screen.png`, `images/`)
   - Serves as both the full player and the **play queue** (no separate Queue or Playlists screens—users manage their own local files).
   - Arc-faded album cover backdrop, `keyboard_arrow_down` dismiss/back button, and 7-item orbital queue wheel (`01`–`07`).
   - Pill secondary actions menu: **Go to album**, **Go to artist**, **Remove from queue**.
10. **Settings** — `design/Settings/code.html` (`screen.png`)
    - 5-item orbital wheel: **Google Drive**, **Notifications**, **Theme** (`Light` / `Dark` / `System`), **File access**, and **About Gramophone**.

---

## 3. Design Tokens Summary (`design/DESIGN.md`)

- **Style**: Tactile Minimalism + Editorial Craft
- **Typography**:
  - UI & Display: `Ubuntu` (`400`, `500`, `700`)
  - Track numbers & timestamps: `Source Code Pro` (`500`)
- **Color Palette (Chromium Blue)**:
  - **Brand Accent**: `#1A73E8` (`success`: `#2D6A4F`)
  - **Light Mode**:
    - `primary`: `#005BBF` (`on-primary`: `#FFFFFF`)
    - `surface`: `#F9F9FF`, `surface-container-low`: `#F2F3FD`, `surface-container`: `#ECEDF7`, `surface-container-high`: `#E6E8F2`, `surface-container-highest`: `#E0E2EC`
    - `on-surface`: `#191C23`, `on-surface-variant`: `#414754`, `outline`: `#727785`, `outline-variant`: `#C1C6D6`
  - **Dark Mode**:
    - `primary`: `#ADC7FF` (`on-primary`: `#002E68`)
    - `surface`: `#10131A`, `surface-container-low`: `#191C23`, `surface-container`: `#1D2027`
    - `on-surface`: `#E0E2EC`, `on-surface-variant`: `#C1C6D6`, `outline-variant`: `#414754`
- **Shapes & Spacing**:
  - Radii: `12px` (`rounded-sm`), `24px` (`rounded`), `9999px` (`rounded-full` for pills/controls)
  - Spacing scale: `4px`, `8px`, `12px`, `16px`, `24px`, `32px`

---

## 4. Key Interaction & State Specs

- **Orbital Wheel**:
  - Displays up to 7 visible pill items arranged along a curved arc; the centered active pill is elevated and highlighted with a subtle accent backdrop.
  - Supports vertical drag/scroll snapping and tap-to-focus/open.
- **Persistent Mini-Player**:
  - Positioned in the bottom footer across browsing and detail screens.
  - Top row: clickable track title (opens **Now Playing**).
  - Bottom row: Play/Pause button, slim `2px` progress bar with a glowing blue indicator dot, Repeat (`off` -> `all` -> `one`), and Shuffle toggle.
- **Theme Persistence**:
  - Light / Dark / System preference is persisted and synced across all screens (prototyped via `localStorage` key `gramophone_theme`; map to Android `DataStore` + `isSystemInDarkTheme()`).
- **Adaptive App Icon**:
  - `ic_launcher_foreground.svg` + `ic_launcher_background.svg` map directly to Android's `mipmap-anydpi-v26/ic_launcher.xml`.

---

## 5. Prompting Google AI Studio for Android Implementation

When importing this repository into Google AI Studio (or Gemini Code Assist), use a prompt like:

> "Build a native Android music player app in **Kotlin + Jetpack Compose + Material 3** following `design/DESIGN.md`, the 10 screen `code.html` + `screen.png` pairs listed in `README.md`.
> - Implement the **Chromium Blue** light and dark `ColorScheme` and `Ubuntu` + `Source Code Pro` `Typography` from `design/DESIGN.md`.
> - Build a reusable **OrbitalWheel** composable that reproduces the curved 7-pill arc, scroll/drag snapping, and active-pill elevation seen in the `code.html` prototypes and `screen.png` previews.
> - Use **Navigation Compose** for the 10 screens, **Media3 (ExoPlayer + MediaSessionService)** for local audio playback, **MediaStore** (`READ_MEDIA_AUDIO`) for scanning user-managed audio files, and **Preferences DataStore** for theme (`Light`/`Dark`/`System`) and playback state.
> - Import `ic_launcher_foreground.svg` and `ic_launcher_background.svg` from `design/` as Android Vector Drawables for the adaptive launcher icon."
