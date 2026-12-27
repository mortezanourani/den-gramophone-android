---
name: "Gramophone"
description: "Tactile, archival Android music player design system inspired by classic gramophones, uniting local device audio and Google Drive libraries."
---

## Overview

**Gramophone** is an Android music player built for listeners and collectors who treat music playback as an intentional ritual. Drawing directly from the physical mechanics of a classic gramophone—a velvet-lined platter, a weighted brass tonearm, and crisp vinyl sleeves—the interface pairs warm, editorial craft with fast, reliable browsing across both **local device storage** (FLAC, WAV, MP3) and **Google Drive** audio folders.

The aesthetic blends **Tactile Minimalism** with **Editorial Craft**: cool porcelain surfaces (`#F9F9FF`), deep Google Chromium Blue (`#005BBF`), and vivid Chromium Blue (`#1A73E8`) create a calm, studio-grade listening room without heavy skeuomorphic clutter.

## Colors

The palette anchors on **Google Chromium Blue** (`#005BBF` light / `#ADC7FF` dark) for primary playback actions and active states, **Cool Porcelain** (`#F9F9FF` light / `#10131A` dark) for breathable listening surfaces, and **Chromium Blue** (`#1A73E8`) as a mode-agnostic accent for tonearm highlights, active progress indicators, and lossless/hi-res badges.

- **Primary:** Deep Chromium Blue, representing precision studio hardware. Used for primary play/pause actions, active navigation states, and key CTAs.
- **Secondary:** Slate steel-blue, used for source filter chips (Local vs. Google Drive), secondary controls, and subtle metadata containers.
- **Tertiary / Accent:** Chromium Blue (`#1A73E8`) and warm copper (`#9E4300`) accents, used sparingly for tonearm highlights, hi-res audio badges, and active scrubbers.
- **Surfaces:** Layered tonal containers (`surface-container-lowest` through `surface-container-highest`) separate the persistent mini-player, album sleeves, and track rows without drop-shadow clutter.

```yaml
colors:
  accent: "#1A73E8"
  brand-chromium: "#1A73E8"
  success: "#2D6A4F"
  light:
    primary: "#005BBF"
    on-primary: "#FFFFFF"
    primary-container: "#1A73E8"
    on-primary-container: "#FFFFFF"
    secondary: "#475E8C"
    on-secondary: "#FFFFFF"
    secondary-container: "#B2C9FE"
    on-secondary-container: "#3D5481"
    tertiary: "#9E4300"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#C55500"
    on-tertiary-container: "#0E0200"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F9F9FF"
    on-background: "#191C23"
    surface: "#F9F9FF"
    surface-dim: "#D8D9E3"
    surface-bright: "#F9F9FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F2F3FD"
    surface-container: "#ECEDF7"
    surface-container-high: "#E6E8F2"
    surface-container-highest: "#E0E2EC"
    on-surface: "#191C23"
    surface-variant: "#DEE2F2"
    on-surface-variant: "#414754"
    outline: "#727785"
    outline-variant: "#C1C6D6"
    inverse-surface: "#2D3038"
    inverse-on-surface: "#EFF0FA"
    inverse-primary: "#ADC7FF"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#ADC7FF"
    on-primary: "#002E68"
    primary-container: "#1A73E8"
    on-primary-container: "#FFFFFF"
    secondary: "#AFC7FB"
    on-secondary: "#15305B"
    secondary-container: "#2E4673"
    on-secondary-container: "#9EB5E8"
    tertiary: "#FFB691"
    on-tertiary: "#552100"
    tertiary-container: "#C55500"
    on-tertiary-container: "#0E0200"
    error: "#FFB4AB"
    on-error: "#690004"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#10131A"
    on-background: "#E0E2EC"
    surface: "#10131A"
    surface-dim: "#10131A"
    surface-bright: "#363941"
    surface-container-lowest: "#0B0E15"
    surface-container-low: "#191C23"
    surface-container: "#1D2027"
    surface-container-high: "#272A31"
    surface-container-highest: "#32353C"
    on-surface: "#E0E2EC"
    surface-variant: "#414754"
    on-surface-variant: "#C1C6D6"
    outline: "#8B909F"
    outline-variant: "#414754"
    inverse-surface: "#E0E2EC"
    inverse-on-surface: "#2D3038"
    inverse-primary: "#005BC0"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

Typography uses **Ubuntu** across display, headline, title, body, and label roles for a unified, approachable humanist sans-serif voice across album titles, view headers, track lists, and navigation controls. **Source Code Pro** is reserved for timecodes, audio codecs (`FLAC 24-bit`), sample rates, and Google Drive sync timestamps so tabular numbers never jitter during playback.

```yaml
typography:
  display-lg:
    fontFamily: "Ubuntu"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Ubuntu"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Ubuntu"
    fontSize: 36px
    fontWeight: 500
    lineHeight: 42px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Ubuntu"
    fontSize: 28px
    fontWeight: 500
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Ubuntu"
    fontSize: 24px
    fontWeight: 500
    lineHeight: 30px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Ubuntu"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Ubuntu"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0.1px
  body-lg:
    fontFamily: "Ubuntu"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0.15px
  body-md:
    fontFamily: "Ubuntu"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.15px
  body-sm:
    fontFamily: "Ubuntu"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.25px
  label-lg:
    fontFamily: "Ubuntu"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Ubuntu"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.4px
  label-sm:
    fontFamily: "Ubuntu"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 14px
    letterSpacing: 0.5px
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
```

## Layout & Spacing

Designed for **Android mobile** (`390px`–`412px` standard viewport) using a **4-column fluid grid** with `16px` outer page margins and `12px`–`16px` column gutters. On tablet or landscape views (`>= 768px`), the grid expands to 8 columns with a split-pane Library + Now Playing layout.

Interactive touch targets—including track rows, source filter chips, and transport buttons—maintain a minimum **48px** hit area (`cozy tactile` density) so one-handed thumb operation remains effortless.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Gramophone relies on **flat tonal layering** and **1px hairline borders** (`outline-variant`) rather than heavy drop shadows, echoing the crisp edges of stacked vinyl sleeves.

- **Base Canvas (`surface`):** Holds scrollable album grids and folder lists.
- **Sleeves & Cards (`surface-container-low`):** Elevated through subtle tonal contrast and a `1px` `outline-variant` border.
- **Docked Mini-Player & Bottom Bar (`surface-container-high`):** Anchored above the system navigation bar with a crisp top hairline border and a subtle warm ambient shadow (`0 -4px 16px rgba(36, 24, 28, 0.08)`) to separate active playback from scrolling content.
- **Turntable Platter:** Uses concentric tonal rings (`surface-container-highest` and `brand-crimson`) to create physical depth without blurry box shadows.

## Shapes

The shape language follows a **Circular Gramophone** geometry: every interactive control, chip, button, slider track, and record platter uses pure circular or full-pill (`9999px`) curves, while multi-line cards use generous `24px` rounded frames with circular vinyl artwork inside.

- **Buttons, Chips, Sliders & Interactive Rows (`9999px` / `full`):** Pure circles for rotary transport dials and record platters; full-pill capsules for labeled buttons, source filter chips, mini-player bars, and single-row track items.
- **Multi-line Cards & Containers (`24px` / `DEFAULT`):** Softly rounded frames that protect multi-line text legibility while echoing the curved wooden plinth of a tabletop gramophone.

```yaml
rounded:
  sm: 12px
  DEFAULT: 24px
  md: 9999px
  lg: 24px
  xl: 9999px
  full: 9999px
```

## Motion & Micro-interaction

Motion mimics physical analog hardware: **immediate mechanical clicks** for transport buttons, and **smooth, weighted deceleration** for the tonearm and Now Playing sheet. Honor `prefers-reduced-motion` by disabling continuous platter rotation and reducing transitions to instant opacity fades.

- **What moves:** Play/pause state transitions, tonearm engagement (`15°` pivot onto the record), Now Playing bottom-sheet expansion, and Google Drive sync spinners.
- **What stays still:** Track rows, album grids, and navigation labels never bounce or loop decoratively.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  tonearm-engage:
    duration: 320ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

Gramophone speaks like a knowledgeable record-shop curator—warm, concise, and free of algorithmic hype.

- **Capitalisation:** Sentence case for all buttons, tabs, empty states, and settings labels (`"Play next"`, `"Sync Drive folder"`). Title case only for proper album, artist, and track names.
- **Source Terminology:** Always distinguish **"On device"** (local storage) from **"Google Drive"** (cloud folders). Never use generic terms like "Cloud" or "My Files" without naming the source.
- **Action Labels:** Use direct verb-object phrases (`"Add to queue"`, `"Cache offline"`, `"Connect Google Drive"`).
- **Empty & Offline States:** State clearly what is missing and offer one next action—for example: *"No audio files found in this Drive folder. Choose another folder or switch to On device."*
- **Numbers & Timecodes:** Use `MM:SS` (`04:18`) in `Source Code Pro` with tabular figures; show codec and sample rate cleanly (`FLAC · 24-bit / 96 kHz`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Slider** → `@components/slider.html` — `slider-continuous`, `slider-discrete`, `slider-range`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
