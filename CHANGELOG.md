# Changelog

All notable changes to **Infinity** are documented here.
Format loosely follows [Keep a Changelog](https://keepachangelog.com/) and
[Semantic Versioning](https://semver.org/).

## [1.1.0] — 2026-12-17

Updated signed APK build. 🚀

### Packaging
- New `Infinity-v1.1.0.apk` build (`versionCode` 6) added to `release/` and to the
  GitHub release, together with a fresh SHA-256 checksum in `release/SHA256SUMS`.

## [1.0.0] — 2026-12-12

First public release. 🎉

### Added
- **DIH Home (DIY)** applied to the real home screen for **every user** — free
  placement (drag anywhere), resize/zoom, rename, change icon, folders, grid size,
  hide labels, reset and uninstall. All stored **per user**.
- Long-press the **+** button to toggle **Edit mode**; long-press an icon for actions.
- **Install App** card in Settings — pick an APK from storage and install it into the sandbox.
- **System App** screen — MT-Manager style list with **USER APP / SYSTEM APP** tabs,
  search and one-tap install.
- **Open with → Install into Infinity** — install an APK from any file manager or browser
  (works like a normal launcher).
- In-app **Settings** with a redesigned profile card.
- **Device spoofing**, fake location overlays and a BlackBox gallery.
- **Permission auto-grant** inside the sandbox (fixes apps stuck on their permission page).
- **App freeze** rules and a dark-mode toggle.
- Rebranded app: **Infinity** name, package `org.infinity.toxicamit7s`, new launcher icon.

### Changed
- Home screen redesigned: divider header, custom title, full-bleed background photo,
  translucent overflow menu and a white-transparent **+** button.
- Play Store (`vending`) hook made null-safe (signatures and signing info always take
  from the host).

### Fixed
- Complete package rename — every provider authority, the dynamic-receiver permission
  and the stub-receiver action now match `org.infinity.toxicamit7s`, so the app installs
  cleanly (previously failed with `INSTALL_FAILED_DUPLICATE_PERMISSION`).
- Removed the separate "DIY Home" entry; customization now lives on the real home screen.
