# 🔳 Matrice

**Offline, privacy-first custom QR code & barcode designer & scanner for Android.** 🛡️

*Matrice* (French for *"Matrix"*) is a pure FOSS QR toolkit built with Kotlin, Jetpack Compose, and Material 3. Designed with strict privacy in mind, it declares **zero internet permissions**—so every Wi-Fi credential, vCard, link, and scanned code stays 100% on your device. 🔒

## ✨ Features

### Generate & Customize QR Codes
- **10 QR types:** URL, Text, Wi-Fi, Email, Phone, SMS, Contact, Location, Event, OTP Auth
- **21 pixel styles:** Sharp, Soft, Round, Dots, Liquid, Glued, Smooth, Blob, Diamond, Cross, Star, Tri, Hex, Plus, Heart, Spark, Chevron, Wave, Pinch, V-Line, H-Line
- **8 eye styles:** Sharp, Soft, Round, Pill, Dot, Shield, Hex, Oct
- **18 pupil styles:** Dot, Square, Diamond, Cross, Hex, Oct, Shield, Star, Heart, Blob, Dome, Oval, Penta, Scallop, Cloud, Drop, Grid, None
- **7 frame styles:** None, Thin, Round, Thick, Dash, Dot, Double
- **28 color presets** + custom foreground, background, eye, and pupil colors
- **Linear and radial gradients** for the code color
- **Barcodes:** Data Matrix, Aztec, EAN-13, EAN-8, UPC-A, UPC-E and Code 128, with custom colors and gradients
- **Center logo support** with adjustable scale
- **Error correction levels:** Low, Medium, Quartile, High (always High with a logo)
- **Automatic scan check** that warns you when a design can't be read
- **Live preview** of your design as you customize

### Scan & Decode
- **Instant QR and barcode scanning** with the camera
- **Gallery image scanning** to decode codes from stored photos
- **Barcode formats:** QR, Data Matrix, Aztec, EAN-13, EAN-8, UPC-A, UPC-E, Code 128
- **Multiple format support** for all 10 QR types
- **Result actions:** copy to clipboard, open links, save Wi-Fi credentials, and more

### Themes & Personalization
- **4 theme options:** Dark, Light, System default, Dynamic color
- **True black mode** for AMOLED displays
- **Sound & haptics** feedback (optional)
- **Keep screen on** while scanning or designing

### Storage & Backup
- **Scan history** automatically saved with timestamps and styles
- **Custom templates** to quickly recreate your favorite designs
- **JSON backup & restore** to export/import your data
- **Clear history** when needed

## Building

APKs are built by GitHub Actions: `check.yaml` tests each pull request, and `build.yaml` publishes a signed release when a release branch is merged into `main`.

## License

[GPLv3](LICENSE)

---

*Disclaimer: AI-assisted tools were used during the development and documentation of this project.*


## Building

APKs are built by GitHub Actions: `check.yaml` tests each pull request, and `build.yaml` publishes a signed release when a release branch is merged into `main`.

## License

[GPLv3](LICENSE)

---

*Disclaimer: AI-assisted tools were used during the development and documentation of this project.*
