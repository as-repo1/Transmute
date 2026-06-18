# PDF to EPUB Converter (Android)

An offline, high-performance Android application built with Jetpack Compose that converts PDF, plain text (TXT), and Microsoft Word (DOCX) documents into reflowable EPUB ebooks.

---

## Features

- 📴 **100% Offline Conversions**: All document parsing and EPUB generation happen locally on-device for maximum privacy and speed.
- 🗂 **Multi-Format Support**:
  - **PDF**: Uses PDFBox-Android to parse document layouts and extract page text.
  - **TXT**: Reads plain text files line-by-line and groups them into clean, reflowable chapters.
  - **DOCX**: Parses Word document XML structures natively using a lightweight, built-in XML pull parser.
- 🔄 **Concurrent Processing**: Converts multiple files in parallel using Kotlin Coroutines without freezing the UI.
- 🗑 **Active Cancellation**: Allows users to cancel long-running document conversions instantly mid-process.
- 📖 **Instruction Manual Dialog**: On first launch, a premium user instruction manual overlay pops up, detailing select/convert steps, complete with standard "Okay" and "Never show further" options.
- ⚙️ **Settings & Customization**:
  - **Dynamic Theme Selection**: Switch dynamically between **Light**, **Dark**, and **System** themes, updating Compose schemes instantly.
  - **Dynamic Launcher Icon switching**: Toggle programmatically between the default custom **Cockatiel Photo icon** and a premium **Folder Vector icon** at runtime.
  - **Custom Output Folder (SAF)**: Choose any custom output directory on your device via the Storage Access Framework (SAF).
- 📁 **Structured Storage & Cleanup**:
  - Automatically creates a `pdf2epub` directory in your device's public **Download** folder, containing clean `pdf` (source files) and `epub` (output ebooks) subdirectories.
  - Cleaned up all legacy folder layouts to avoid clutter.
- 🔍 **Search & Metadata**:
  - Extracts and displays metadata like file size and page/word counts (estimates 1 page per 300 words for text documents).
  - Built-in search bar to filter conversions dynamically.
- ✏️ **File Management**: In-app option to rename both the source document and the converted EPUB concurrently.
- 📨 **System Intent Integration**: Handles sharing sheet requests; you can share or open any PDF, TXT, or DOCX document from other apps directly into `pdf2epub`.

---

## Project Structure

```
pdf2epub/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml (Intent filters & Storage setup)
│   │   ├── java/com/example/pdftoepub/
│   │   │   ├── MainActivity.kt (Intent routing & Activity setup)
│   │   │   ├── Navigation.kt (Jetpack Compose entry navigation)
│   │   │   ├── converter/
│   │   │   │   ├── PdfToEpubConverter.kt (Core PDFBox conversion logic)
│   │   │   │   └── DocumentToEpubConverter.kt (TXT & DOCX native parsers)
│   │   │   └── ui/main/
│   │   │       ├── MainScreen.kt (Compose layouts, action cards & dialogs)
│   │   │       └── MainScreenViewModel.kt (Conversion jobs, metadata & storage manager)
│   │   └── res/ (Theme resources, file provider configurations & launcher icons)
├── release-apk/
│   └── pdf2epub.apk (Final compiled installer package)
└── pdf2epub-debug.apk (Root level compiled debug package)
```

---

## Build & Installation

### Requirements
- Android SDK (API 24+)
- JDK 17+
- Gradle

### Commands

1. **Compile & Assemble Debug Build**:
   ```bash
   ./gradlew assembleDebug
   ```

2. **Deploy and Run via ADB**:
   Ensure your Android device is connected and visible under `adb devices`, then execute:
   ```bash
   # Copy built APK to target locations
   cp app/build/outputs/apk/debug/app-debug.apk release-apk/pdf2epub.apk
   cp app/build/outputs/apk/debug/app-debug.apk ./pdf2epub-debug.apk

   # Install on connected device
   adb install -r release-apk/pdf2epub.apk

   # Start the application
   adb shell am start -n com.example.pdftoepub/.MainActivity
   ```

---

## License
Created as an open-source utility for local offline reading.
