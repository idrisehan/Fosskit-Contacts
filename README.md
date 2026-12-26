<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" alt="Fosskit Contacts Logo" width="110" />

# Fosskit Contacts

**A minimalist, pure-black OLED offline open-source contacts manager for Android.**

[![License](https://img.shields.io/badge/License-GPL--3.0-black.svg?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/github/v/release/idrisehan/Fosskit-Contacts?color=black&style=flat-square)](https://github.com/idrisehan/Fosskit-Contacts/releases)
[![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-black.svg?style=flat-square)](https://github.com/idrisehan/Fosskit-Contacts/releases)

</div>

---

## Overview

**Fosskit Contacts** is an ad-free, open-source Android contacts manager crafted for speed, clarity, and privacy on AMOLED/OLED displays. Built with **Kotlin**, **Jetpack Compose**, and **Material 3**, it pairs a zero-clutter monochrome interface with an A–Z fast scroller, smart account deduplication, full profile editing, and local `.vcf` (vCard) backup—operating completely offline without telemetry or internet permissions.

---

## Features

- **Pure-Black OLED Interface:** True `#000000` OLED default, Dark (`#1E1E1E`), and Light themes with 6 custom accent color palettes.
- **Fast Navigation & Search:** Slim A–Z index scroller, Favorites tab, live contact counter, and instant search that clears focus when the keyboard closes.
- **Smart Deduplication:** Automatically merges duplicate entries across synced accounts and cleans up duplicate phone numbers inside contact profiles.
- **Full Contact Management:** View rich contact profiles with quick Call, SMS, Email, Copy, Share, and Star actions, plus full Create/Edit/Delete support with a built-in Birthday date picker and Notes.
- **Seamless Fosskit Phone Integration:** Registers `ACTION_VIEW`, `ACTION_EDIT`, and `ACTION_INSERT` intent filters so tapping a contact or adding a number in **Fosskit Phone** opens directly inside **Fosskit Contacts**.
- **Local Backup & Restore:** Export and import your contacts locally as standard `.vcf` (vCard 3.0) files via Android's Storage Access Framework.
- **Offline & Private:** Zero ads, zero analytics, and zero internet permissions—your contacts stay strictly on your device.

---

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="100%" alt="Fosskit Contacts Showcase" />
</p>

---

## Download & Installation

### GitHub Releases (Direct APK)
Download the latest release APK (`v1.0.0`) directly from the [**Releases**](https://github.com/idrisehan/Fosskit-Contacts/releases/latest) page.

### F-Droid
Official F-Droid inclusion is currently in review ([`rfp#5137`](https://gitlab.com/fdroid/rfp/-/work_items/5137)).

---

## Tech Stack

- **Language:** Kotlin
- **UI Toolkit:** Jetpack Compose (Material 3)
- **Contacts Engine:** Android `ContactsContract` (`ContentProvider`, `ContentObserver`, System Intents)
- **Data & Storage:** Jetpack DataStore, Storage Access Framework (`.vcf` vCard 3.0)

---

## Building from Source

```bash
git clone [https://github.com/idrisehan/Fosskit-Contacts.git](https://github.com/idrisehan/Fosskit-Contacts.git)
cd Fosskit-Contacts
./gradlew assembleRelease
```

---

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for details.