<p align="center">
  <strong>English</strong> |
  <a href="docs/i18n/README.vi.md">Tiếng Việt</a>
</p>

<p align="center">
  <img src="assets/logo.svg" alt="Dynamite : Revival Logo" width="144" />
</p>

<h1 align="center">Dynamite : Revival</h1>

<p align="center">
  <strong>Native 64-Bit (<code>arm64-v8a</code>) 3-Sided Rhythm Game Rebuild for Modern Android • Offline Potential • Custom Modes</strong>
</p>

<p align="center">
  <a href="https://github.com/KiLiSAMEYT/Dynamite-Revival/releases/tag/v0.1"><img src="https://img.shields.io/badge/Release-Dynamite--Revival%200.1-f5f5fa?style=flat-square&amp;labelColor=111116" alt="Release 0.1" /></a>
  <img src="https://img.shields.io/badge/Android-5.0--16%2B%20%7C%20arm64--v8a-3ddc84?style=flat-square&amp;labelColor=111116" alt="Android arm64-v8a" />
  <a href="#install-chart"><img src="https://img.shields.io/badge/Guide-Install%20Chart%20(.txt)-38bdf8?style=flat-square&amp;labelColor=111116" alt="Install Chart Guide" /></a>
</p>

---

> **Original Game:** *Dynamite* — Original Developer: **Tuner Games (TunerGames Ltd.)**  
> **Original Offline Rating Foundation:** **[Jelly-RayTian/dynamite-offline-rating](https://github.com/Jelly-RayTian/dynamite-offline-rating)** — Modified by **KiLiSAME**

*Dynamite* is a 3-sided rhythm game (bottom bar + left and right side rails) featuring Tap, Chain (slide), and Hold notes. **Dynamite : Revival** is a non-commercial, fan-made native **64-bit (`arm64-v8a`)** rebuild engineered for modern Android devices (including Android 15/16 **16 KB page-size** alignment), pairing low-latency audio synchronization with a monochrome interface, offline Potential (`PTT`) tracking, and customizable gameplay modes.

---

## Preview

| Single Play — Diagonal Song Wheel & Practice Mode | Offline Potential (`PTT`) & Ranked / Unranked / Total 50 Board |
| :---: | :---: |
| ![Song Select](assets/preview_song_select.jpg) | ![Potential Score Board](assets/preview_score_board.jpg) |

| 3-Sided Gameplay — Hold & Side Rails + Arcaea Hit FX | 3-Sided Gameplay — Monochrome Stage & Perfect Burst |
| :---: | :---: |
| ![Gameplay Hold & Side Rails](assets/preview_gameplay_hold.jpg) | ![Gameplay Perfect Burst](assets/preview_gameplay_burst.jpg) |

---

## Key Features & Technical Highlights

| Subsystem / Feature | Details |
| :--- | :--- |
| **Native 64-Bit Runtime** | Pure `arm64-v8a` build (`targetSdk 35`), 16 KB `LOAD` & `zipalign -P 16 4` compliant, built-in `DocumentsProvider` (`Dynamite R`) for Scoped Storage access on Android 11–16+ |
| **Audio & Timing Engine** | Linear sample-0 PCM decoding (eliminates VBR MP3 seek drift), unified `CLOCK_MONOTONIC` (`System.nanoTime()`) clock with `AudioTimestamp` + HAL output latency compensation, per-song Offset (`±800 ms`), and interactive 4-trial **Offset Wizard** |
| **Practice Mode** | Draggable **`S` / `E`** timeline markers (scrubbing **`S`** updates stage notes live; **`E`** does not move notes), synchronized Music + Note speed (`0.50x–1.50x`, pitch-preserving), **3-second lead-in**, and continuous looping until paused |
| **Combinable Gameplay Modes** | **DJMAX Mode** (square progress gauge, judgment-weighted charge, `x2–x5` combo multiplier with translucent center Type-Trail animation) & **SDVX Mode** (chart-aware Left **Blue** / Right **Red** Flick notes, animated streaming chevrons, full-length SDVX flick SFX, rapid horizontal shoot-off FX) — both can run simultaneously |
| **Visuals & Feedback** | Minimalist **Monochrome Black & White** UI chrome (difficulty pills & RGB sliders stay colored), **`Silver-Blue` (`Bạc Xanh`)** default note skin + selectable themes, 120 FPS smooth rolling score, 28-band outer-margin Music Equalizer, and **Normal / Arcaea** 30-frame customizable RGB Perfect hit FX |
| **Offline Potential & Partner Hub** | Ranked-only **Potential (`PTT 0.00`)** system with **Ranked / Unranked / Total 50** views, `2160px` PNG poster export, diagonal cascading song wheel, multi-level filter (`Lv. 1–18, 18+`), and custom `.PNG` **Partner** roster with EXP/level progression |

---

## Quick Start — Download & Play

1. Download **`Dynamite-Revival-0.1.apk`** *(and optionally `INSTALL_CHART.txt`)* from [**Releases → Dynamite-Revival 0.1**](https://github.com/KiLiSAMEYT/Dynamite-Revival/releases/tag/v0.1).
2. Install the APK on a 64-bit (`arm64-v8a`) Android device (allow *"Install unknown apps"* if prompted).
3. Launch **Dynamite : Revival**, tap **Quick Play** (or create an offline username), and calibrate once via **`Option → Gameplay → Offset Wizard`** if needed.
4. Import your own chart packs following the [**Install Chart**](#install-chart) guide below.

---

## Install Chart

> **Full standalone reference:** Download or read [`INSTALL_CHART.txt`](INSTALL_CHART.txt) (bilingual **English + Tiếng Việt** guide included in both this repository and the `0.1` release assets).

### Method 1 — In-App `.zip` Pack Import *(Recommended)*

1. Open **Dynamite : Revival** → **`Option`** → **`Others`** → **`Import Charts (.zip)`**.
2. Select your `.zip` chart archive using the system picker.
3. The built-in `ChartDataImporter` automatically:
   - Strips common archive wrapper prefixes (`Charts/`, `files/`, `Documents/`, `tech.dynami.dynamite/files/`, `Android/data/tech.dynami.dynamite/files/`, `dynamite-charts-repository*/`, `Dynamite-Charts-Archive*/`).
   - Blocks zip-slip (`..`) paths and skips `__MACOSX/` and `.DS_Store`.
   - Safely merges `__rena_index_2` blocks **by UUID** (preserving existing songs and backing up the previous index as `__rena_index_2.bak`).
   - Immediately reloads the catalog and OfflineRating index.

### Method 2 — Direct Folder Copy *(Android Files App / PC / ADB)*

Copy song folders directly into the app's external files directory:

```text
/storage/emulated/0/Android/data/tech.dynami.dynamite/files/
```

- **Without root on Android 11–16+:** Open the system **Files** app → open the left side menu → select **`Dynamite R`** (*Charts & OfflineRating*).
- **Via PC (ADB):**
  ```bash
  adb push "My Song(Artist)" "/sdcard/Android/data/tech.dynami.dynamite/files/"
  ```

---

### Supported File & Folder Structures

#### Format A — Auto-Discovered Custom Song Folder *(No `__rena_index_2` required)*

Put one folder per song directly inside `files/` (or inside a `.zip`):

```text
files/
└── My Song Title(Composer or Charter)/
    ├── music.mp3          # [Required] Main audio (.mp3, .ogg, .wav, .mp3.rnx)
    ├── preview.mp3        # [Optional] Any audio filename containing "preview"
    ├── cover.png          # [Optional] .png / .jpg / .jpeg / .webp / .bmp (or .rnx)
    ├── MySong_CASUAL.xml  # [Optional] Chart file (.xml or .xml.rnx)
    ├── MySong_NORMAL.xml  # [Optional]
    ├── MySong_HARD.xml    # [Optional]
    ├── MySong_MEGA.xml    # [Optional]
    ├── MySong_GIGA.xml    # [Optional]
    └── MySong_TERA.xml    # [Optional]
```

| Rule | Behavior |
| :--- | :--- |
| **Folder naming** | `Title(Author)` splits into **Song Title** + **Author**; without parentheses, folder name becomes the title. *(Do not name a song folder `OfflineRating`.)* |
| **Minimum files** | At least **1 main audio file** AND **1 chart file** (`.xml` / `.xml.rnx`). |
| **Cover art priority** | Prefers filenames containing `cover`, `base`, `bg`, or `jacket`. |
| **Difficulty auto-detect** | Detected from XML filename: `CASUAL` (Lv.5), `NORMAL` (Lv.8), `HARD` (Lv.11), `MEGA` (Lv.13), `GIGA` (Lv.15), `TERA` (Lv.16); fallback `TERA` (Lv.12). |
| **Persistence** | High scores persist via a deterministic UUID hashed from the folder name. |

#### Format B — Indexed Multi-Song Pack *(With `__rena_index_2`)*

```text
pack.zip  (extracts into files/)
├── __rena_index_2
├── Quaint Echo(arcuit, Player)/
│   ├── Quaint Echo.mp3.rnx
│   ├── Quaint Echo_preview.mp3.rnx
│   ├── Quaint Echo_cover.jpg.rnx
│   ├── Quaint Echo_HARD.xml.rnx
│   ├── Quaint Echo_MEGA.xml.rnx
│   └── Quaint Echo_GIGA.xml.rnx
└── Another Song(Artist)/
    ├── music.mp3
    ├── preview.mp3
    ├── cover.png
    └── hard.xml
```

Each song block inside `__rena_index_2` (UTF-8) starts with `B.<uuid>` and ends with `E.`:

```text
B.a1b2c3d4e5f60718293a4b5c
N?Quaint Echo
W?Renascent Sound Team
U?arcuit
D?arcuit;Player;ExtraCharter
C?Quaint Echo(arcuit, Player)/Quaint Echo_cover.jpg.rnx
S?Quaint Echo(arcuit, Player)/Quaint Echo.mp3.rnx
P?Quaint Echo(arcuit, Player)/Quaint Echo_preview.mp3.rnx
R?1
H?HARD,11;MEGA,13;GIGA,15
M?Quaint Echo(arcuit, Player)/Quaint Echo_HARD.xml.rnx;Quaint Echo(arcuit, Player)/Quaint Echo_MEGA.xml.rnx;Quaint Echo(arcuit, Player)/Quaint Echo_GIGA.xml.rnx
E.
```

| Tag | Meaning |
| :--- | :--- |
| `B.<uuid>` / `E.` | Start / end of a song record (UUID must be unique per song) |
| `N?` / `W?` / `U?` | Song title / composer / default charter |
| `D?` | Optional per-difficulty charters separated by `;` |
| `C?` / `S?` / `P?` | Cover / main audio / preview audio paths relative to `files/` |
| `R?` | `1` = Ranked, `0` = Unranked *(auto-ranked if matched in OfflineRating constant table)* |
| `H?` | Difficulties separated by `;`: `CLASS,LEVEL` or `CLASS,LEVEL,NOTER` |
| `M?` | Chart XML paths relative to `files/` separated by `;` *(matching `H?` order)* |

#### Chart `.xml` (`<CMap>`) Structure

Plain UTF-8 `<CMap>` XML files (and `.xml.rnx` files) are supported. Note that **bottom-rail notes use a double `<m_notes>` wrapper**:

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<CMap>
  <m_path>MySong</m_path>
  <m_barPerMin>35.25</m_barPerMin>      <!-- BPM / 4.0 (e.g. 141 / 4 = 35.25) -->
  <m_timeOffset>0.0</m_timeOffset>     <!-- bars if |val| < 25, else milliseconds -->
  <m_leftRegion>MIXER</m_leftRegion>   <!-- PAD | MIXER | MULTI | NONE -->
  <m_rightRegion>PAD</m_rightRegion>   <!-- PAD | MIXER | MULTI | NONE -->
  <m_mapID>_map_MySong_H</m_mapID>

  <m_notes>
    <m_notes>                          <!-- Double <m_notes> for bottom rail -->
      <CMapNoteAsset>
        <m_id>0</m_id>
        <m_type>NORMAL</m_type>        <!-- NORMAL | CHAIN | HOLD | SUB -->
        <m_time>4.0</m_time>           <!-- Position in bars -->
        <m_position>0.75</m_position>  <!-- Left edge in [0.0 .. 5.0] -->
        <m_width>1.5</m_width>         <!-- Width in [0.25 .. 5.0] -->
        <m_subId>-1</m_subId>          <!-- Paired SUB m_id for HOLD; else -1 -->
      </CMapNoteAsset>
    </m_notes>
  </m_notes>

  <m_notesLeft>
    <m_notes><!-- Left-rail CMapNoteAsset entries (m_id scoped per rail) --></m_notes>
  </m_notesLeft>

  <m_notesRight>
    <m_notes><!-- Right-rail CMapNoteAsset entries (m_id scoped per rail) --></m_notes>
  </m_notesRight>
</CMap>
```

> See [`INSTALL_CHART.txt`](INSTALL_CHART.txt) for complete `HOLD`/`SUB` examples, timing formulas, and troubleshooting tips.

---

## Architecture & Partial Source Notice

To prevent unauthorized cloning or repackaging, this public repository publishes a **selected subset** of UI, configuration, partner management, poster export, and SAF storage modules. Core gameplay loop, audio engine, chart decryption, native C++ library, and build tooling are intentionally omitted from the public tree.

```text
+------------------------------------------------------------------------+
| Public UI & Visual Modules (java/tech/dynami/game/)                    |
|  - AppFont.java             -> Global Eurostile Regular font loader    |
|  - ArcaeaHitRenderer.java   -> 30-frame RGB Perfect FX + preview view  |
|  - CharacterRosterManager   -> Partner roster, custom PNG & EXP levels |
|  - CustomCharacterManager   -> Legacy slot validation & management     |
|  - GameSettings.java        -> Preferences, themes, modes & i18n       |
|  - OffsetWizardView.java    -> 4-trial audio/touch calibration wizard  |
|  - Ui1Components.java       -> Diagonal banners, pills & HUD widgets   |
+------------------------------------------------------------------------+
| Public Offline Rating & SAF Modules (java/tech/dynami/offlinerating/)  |
|  - Best20CardView.java      -> Ranked / Unranked / Total 50 card view  |
|  - ChartDataImporter.java   -> .zip import, UUID merge & backup export |
|  - DynamiteDocumentsProvider-> Android 11-16+ "Dynamite R" SAF root    |
|  - OfflineRatingApp.java    -> Application bootstrap                   |
|  - PotentialPosterExporter  -> 2160px PNG Potential poster generator   |
+------------------------------------------------------------------------+
| Private / Omitted Components                                           |
|  - Core gameplay engine, linear PCM audio player, .rnx crypto, C++     |
|    native library, signing keys & Tuner Games proprietary assets       |
+------------------------------------------------------------------------+
```

---

## Copyright

- **Original game, title, characters, and original assets:** © **Tuner Games**. This project is not affiliated with or endorsed by Tuner Games.
- **Original Offline Rating:** [Jelly-RayTian/dynamite-offline-rating](https://github.com/Jelly-RayTian/dynamite-offline-rating), modified by **KiLiSAME**.
- **Removal requests:** If you represent Tuner Games and wish to request content removal, please open a GitHub issue for immediate action.
