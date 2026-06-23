<div align="center">

# ✦ Transmute

**Transform your documents. Effortlessly.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![API](https://img.shields.io/badge/API-24%2B-brightgreen)](https://developer.android.com/about/versions/nougat)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A fully offline Android app for document conversion and image processing — built with Jetpack Compose and Material 3. Convert between PDF, EPUB, DOCX, and TXT formats, crop and compress images, and do it all with a stunning glassmorphic UI. No servers, no uploads, no tracking.

</div>

---

## ✨ Features

### 📄 Document Conversion

| From → To | Details |
|-----------|---------|
| **PDF → EPUB** | Parses layout and text page-by-page into reflowable EPUB chapters |
| **PDF → DOCX** | Constructs minimal compliant DOCX packages from PDF content |
| **DOCX → EPUB** | Parses Word XML structures natively and bundles into chapters |
| **DOCX → PDF** | Draws wrapped text onto A4 `PdfDocument` canvases |
| **TXT → EPUB** | Structures plain text files into clean, readable chapters |

All conversions run **100% on-device** — no internet required, no data leaves your phone.

### 🖼 Image Suite

- **Aspect Ratio Cropping** — Visual cropper with presets: Original, 1:1, 4:3, 16:9, and freeform
- **Target KB Compression** — Binary-search quality algorithm that hits exact file-size targets (e.g. 12 KB, 200 KB), with automatic dimension scaling as a fallback
- **Format Conversion** — Export to **JPEG**, **PNG**, or **WEBP**
- **Auto-Save** — Processed images saved to `Download/Transmute/images/`

### 🎨 Glassmorphic UI & Themes

Four hand-tuned accent themes, each with frosted-glass surfaces and smooth gradients:

| Theme | Palette |
|-------|---------|
| 💜 **Neon Violet** | Electric purples and magentas |
| 🩵 **Oceanic Cyan** | Cool teals and deep blues |
| 🌅 **Sunset Gold** | Warm ambers and burnt oranges |
| 🌿 **Forest Emerald** | Rich greens and earthy tones |

Supports **Light**, **Dark**, and **System** modes — all switching instantly via Compose theming.

### ⚙️ Settings & Customization

- **Dynamic Launcher Icon** — Toggle between a custom Cockatiel photo icon and a premium folder vector icon at runtime
- **Custom Output Folder** — Pick any directory via the Storage Access Framework (SAF)
- **Auto-Open** — Automatically open converted files after processing
- **First-Launch Guide** — Instruction manual overlay with "Okay" / "Don't show again" options

### 🔗 System Integration

- **Share Sheets** — Share or open PDF, DOCX, TXT, or image files from any app directly into Transmute
- **Intent Filters** — Images shared via intents automatically open in the Image Suite tab
- **Concurrent Processing** — Convert multiple files in parallel without freezing the UI
- **Active Cancellation** — Cancel long-running conversions instantly mid-process
- **Search & Metadata** — Filter conversions with a built-in search bar; view file size, page counts, and word counts
- **Rename** — Rename source and output files together, in-app

---

## 📸 Screenshots

<!-- Add screenshots here -->

---

## 🛠 Tech Stack

| Layer | Technology |
|-------|------------|
| Language | **Kotlin 2.0** |
| UI Framework | **Jetpack Compose** with **Material 3** |
| Architecture | **MVVM** — ViewModel + Compose state |
| Navigation | **Navigation3** (Compose) |
| Async | **Kotlin Coroutines** |
| PDF Engine | **PDFBox-Android** |
| EPUB Engine | **epublib** |
| Storage | **Storage Access Framework (SAF)** + **DocumentFile** |
| Min SDK | **API 24** (Android 7.0 Nougat) |

---

## 🏗 Project Structure

```
Transmute/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml          # Intent filters & storage config
│       ├── java/com/example/transmute/
│       │   ├── MainActivity.kt          # Intent routing & Activity setup
│       │   ├── Navigation.kt            # Compose navigation graph
│       │   ├── converter/
│       │   │   ├── PdfToEpubConverter.kt       # Core PDFBox conversion
│       │   │   └── DocumentToEpubConverter.kt  # TXT & DOCX parsers
│       │   └── ui/main/
│       │       ├── MainScreen.kt               # Compose layouts & dialogs
│       │       └── MainScreenViewModel.kt      # Conversion jobs & state
│       └── res/                         # Themes, icons & configurations
├── release-apk/
│   └── Transmute.apk                     # Latest release build
├── build.gradle.kts                     # Root build config
├── settings.gradle.kts                  # Project settings
└── gradle/                              # Gradle wrapper & version catalog
```

---

## 🚀 Build & Install

### Prerequisites

- **Android SDK** (API 24+)
- **JDK 17+**
- **Gradle** (wrapper included)

### Build

```bash
./gradlew assembleDebug
```

### Deploy to Device

```bash
# Copy the APK
cp app/build/outputs/apk/debug/app-debug.apk release-apk/Transmute.apk

# Install via ADB
adb install -r release-apk/Transmute.apk

# Launch
adb shell am start -n com.example.transmute/.MainActivity
```

---

## 🤝 Contributing

Contributions are welcome! Here's how to get started:

1. **Fork** the repository
2. **Create a branch** for your feature or fix:
   ```bash
   git checkout -b feature/your-feature-name
   ```
3. **Commit** your changes with clear, descriptive messages
4. **Push** to your fork and open a **Pull Request**

Please ensure your code follows the existing style and passes the Gradle build before submitting.

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
