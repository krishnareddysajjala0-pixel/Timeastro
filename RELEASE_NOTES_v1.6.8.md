# Astro Dwadasa - Release Notes (v1.6.8)
**Version Code:** 16  
**Version Name:** 1.6.8  
**Release Date:** December 3, 2026  

---

## About Astro Dwadasa

**Astro Dwadasa** is a comprehensive **Thraitha Siddhantha** Vedic astrology application built around the complete **12-Planet (Dwadasa Graha)** system — Surya, Chandra, Kuja, Budha, Guru, Shukra, Shani, Rahu, Ketu, Bhoomi, Chitra, and Mitra. Powered by a precision Swiss Ephemeris astronomical engine (Lahiri Ayanamsa), it calculates accurate birth charts, Nakshatra Padas, Dasacharamu timelines, marriage compatibility, and daily Panchangam in 7 Indian and international languages, both online and offline.

---

## Key Highlights of the App

- **12-Planet Janma Kundali & Live Transit (Gochara):** Generates lagna, rashi, and planetary degree charts with Guru/Shani party classification, Tithi, Nakshatra Padam, Pada span details (`Parimanam`, `Bhukti`, `Bhogyam`), and interactive Planetary Aspects (`Chupulu`).
- **Nakshatra Pada Kundali:** Detailed 27-Nakshatra / 108-Pada chart view marking planetary occupants, Lagnam, retrograde indicators, and auspicious/inauspicious house classification (`Punyam` / `Papam`).
- **120-Year Dwadasa Dasacharamu:** Complete Mahadasha, Antardasha, and Pratyantardasha schedules across all 12 planets with favorable and unfavorable indicators.
- **Significations of 12 Planets (Dvadasha Graha Karakas):** Complete 12-planet significations table (color, gemstone, grain, taste, direction, weekday, health indications, gender, significations, caste/varna) along with personalized Swakshetram, friendly, and enemy planet cards.
- **Kundali Matching (Ponthana) & Dasha Comparison:** Side-by-side birth chart matching and comparative Dasha alignment for two profiles.
- **Thraitha Shakam Daily Panchangam & Monthly Calendar:** Accurate location-based sunrise/sunset, moonrise/moonset, Telugu Masa, Samvatsaram, Tithi, and Nakshatra timings.
- **8-Page Full Report PDF & Instant A4 Printing:** Export or print individual single/multi-page charts or the combined 8-page Full Report PDF (Kundali + Nakshatra + Dasacharam + 12 Planets Significations) cleanly formatted for A4.
- **Multi-Language & Dual-Theme Experience:** Available in **Telugu, English, Hindi, Kannada, Tamil, Malayalam, and Odia** with **Light (Solar)** and **Dark (Cosmic)** themes, fast worldwide city/village search, and offline-saved birth profiles with Select All & multi-delete.

---

## Google Play Console / Store Listing Release Notes

#### English - Play Console (What's New - < 500 characters):
```text
• Renamed to Astro Dwadasa with a new 12-Planet Cosmic App Icon.
• Thraitha Siddhantha Bhagavad Gita Link: Added cover preview & scrolling banner on Home.
• Faster Global Location Search: Accurate city, town & village autocomplete while typing.
• 16 KB Native Alignment & Edge-to-Edge Display Fixes for Android 15/16.
• 8-Page Full Report PDF, multi-language fixes & saved profile Select All delete.
```

#### English - Full App Description (Play Store Listing Summary):
```text
Astro Dwadasa is an authentic Thraitha Siddhantha Vedic Astrology app featuring complete 12-Planet (Dwadasa Graha) calculations: Surya, Chandra, Kuja, Budha, Guru, Shukra, Shani, Rahu, Ketu, Bhoomi, Chitra, and Mitra.

Highlights:
• 12-Planet Birth Chart (Janma Kundali) & Live Gochara Transit Charts
• 108-Pada Nakshatra Kundali & Interactive Planetary Aspects (Chupulu)
• 120-Year Dwadasa Dasacharamu (Mahadasha, Antardasha & Pratyantardasha)
• Dvadasha Graha Karakas (12 Planets Significations, Gemstones, Directions & Cards)
• Kundali Matching (Ponthana) & Side-by-Side Dasha Comparison
• Thraitha Shakam Daily Panchangam & Monthly Calendar
• One-Tap A4 PDF Print & Combined 8-Page Full Report PDF Export
• 7 Languages: Telugu, English, Hindi, Kannada, Tamil, Malayalam & Odia
• Offline Python Ephemeris Engine, Saved Profiles & Light/Dark Themes
```

---

## What's New & Technical Change Log (v1.6.8 / Version Code 16)

1. **Rebranding & Updated Play Store App Icon**:
   - Renamed app display name across Android (`strings.xml`, `MainActivity.kt`), Web PWA (`manifest.json`), Privacy Policy (`privacy.html`), GitHub Releases workflow, and iOS (`capacitor.config.json`, `www/index.html`) to **Astro Dwadasa** (preserving `applicationId = "com.ravanastro.app"` for seamless Play Store updates).
   - Replaced all Web (`512x512`, `192x192`, `64x64`), Android (`mipmap-mdpi` through `mipmap-xxxhdpi`), and iOS (`AppIcon.appiconset`) launcher icons with the updated 12-Planet Cosmic icon.
2. **Thraitha Siddhantha Bhagavad Gita Banner & External Links**:
   - Added clickable `#thraitha-gita-banner` scrolling marquee directly below Prabodha Tarangalu on Home linking to `https://www.thraithashakam.org/` with localized text in all 7 languages and crisp cover thumbnail (`head`-inlined styles + explicit dimensions prevent initial-load image flash).
   - Updated `MainActivity.kt` (`shouldOverrideUrlLoading`) so external HTTP/HTTPS links open in Android's default browser cleanly.
3. **Smart Prefix Location Autocomplete (`app.py`)**:
   - Combined Open-Meteo (GeoNames prefix search) and Komoot Photon (OSM place/boundary autocomplete) concurrently via `ThreadPoolExecutor`, plus settlement-only Nominatim fallback, ASCII diacritic folding, strict match scoring, and expanded `LOCAL_CITIES` offline coverage.
4. **16 KB Alignment & Edge-to-Edge Compliance (`Android 15/16`)**:
   - Replaced `timezonefinderL`/`numpy` dependency with a 28.8 KB pure-Python compressed global timezone lookup (`static/data/tz_grid.json.gz`), upgraded AGP to `8.7.3` with `useLegacyPackaging = false` so 100% of 64-bit native `.so` libraries pass 16 KB ELF & ZIP alignment.
   - Removed deprecated `android:statusBarColor` from `themes.xml` and wrapped `WebView` inside a `FrameLayout` using `enableEdgeToEdge()` and `ViewCompat.setOnApplyWindowInsetsListener` so content stays strictly clear of top status bar icons and bottom gesture/navigation bars.
5. **Previous v1.6.8 UI & Translation Rollup**:
   - Combined 8-page Full Report PDF (`full_report_bundle.html`), compact 2-line Kundali print header, Select All / multi-delete saved profiles with visible custom checkboxes, and complete 6-language fixes for Dvadasha Graha Karakas (`chart3`).
6. **Build & Release**:
   - `versionCode`: 14 -> 16
   - `versionName`: 1.6.7 -> 1.6.8
