# Tricolour Art & Rangoli Studio

A production-ready Android application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3** for creating, customizing, saving, printing, and sharing unlimited unique Indian National Tricolour artwork and traditional rangoli designs.

## Core Capabilities

- **Unlimited Procedural Design & Rangoli Generator (100% Offline)**: Seeded polar & Bézier vector engine supporting 10 rangoli styles, 6 traditional techniques (dot-grid, continuous-line, petal-based, layered, multi-ring mandala, floral-leaf), 4–32 fold symmetry, 8 decorative border styles, and unique Design IDs.
- **Precision 24-Spoke Ashoka Chakra Lab**: Bureau of Indian Standards (IS:1) tapered-spoke & scalloped inner-rim geometry with customizable scale, spoke count (24 authentic default with authenticity guard), ring thickness, hub size, rotation, framing, and circular symmetry guides.
- **Tricolour Artwork Studio**: Layered interactive canvas with brush/pencil radial symmetry drawing, eraser, vector shapes, background fill, typography labels, flag-inspired composition templates, canvas resizing, zero-permission Photo Picker image import, undo/redo, and independent layer visibility/opacity controls.
- **Competition Mode & 8-Stage Construction Guides**: 10 competition categories with difficulty tiers, scalable physical floor sizing (3–8 ft), colour distribution breakdown, progressive stage-by-stage floor construction tutorials, tracing mode, and printable outline PDFs.
- **Watermark-Free High-Resolution Export & Sharing**: PNG (transparent or white), JPEG (1080 / 2048 / 4096 / custom px), printable A4 & A3 PDFs, outline-only templates, and Competition Submission Sheet PDFs via SAF and Android Share (`FileProvider`).
- **Offline Persistence & Localization**: Room database for local project storage, Jetpack DataStore for preferences, light/dark themes, and instant English, Hindi (हिन्दी), and Bengali (বাংলা) localization.
- **Optional Online AI Studio**: Powered by Firebase AI Logic (`gemini-nano-banana-2.1` for image synthesis/variations/photo inspiration and `gemini-4-hydrogen` / `gemini-3.5-flash-lite` for prompt enhancement and multimodal competition readiness verification).

## Build & Test Instructions

1. **Requirements**: Android Studio Ladybug+ / JDK 17+ / Android SDK 36 (Minimum Android 8.0, API 26).
2. **Build Debug APK**:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. **Run Unit & Robolectric UI Tests**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. **Build Release Android App Bundle (`.aab`)**:
   ```bash
   ./gradlew :app:bundleRelease
   ```
