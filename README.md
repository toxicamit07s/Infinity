<div align="center">

<img src="docs/icon.png" width="140" alt="Infinity icon">

# Infinity

**Run apps in a private, isolated space — with a home screen you can truly make your own.**

`org.infinity.toxicamit7s` · v1.1.0 · Android 7.0+ (API 24)

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
![Platform](https://img.shields.io/badge/platform-Android-3ddc84.svg)
![Downloads](https://img.shields.io/github/downloads/toxicamit07s/Infinity/total?color=2ea44f)

<a href="https://github.com/toxicamit07s/Infinity/releases/latest">
  <img src="https://img.shields.io/badge/⬇_Download_APK-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Download APK">
</a>
<a href="https://github.com/toxicamit07s/Infinity/stargazers">
  <img src="https://img.shields.io/github/stars/toxicamit07s/Infinity?style=for-the-badge&color=f5c542" alt="Stars">
</a>

</div>

### 📸 Screenshot

<p align="center">
  <img src="docs/screenshots/home.png" width="320" alt="Infinity home screen">
</p>

---

## What is Infinity?

Infinity is a **virtual app container (sandbox)** for Android, built on the open-source
[BlackBox](https://github.com/FBlackBox/BlackBox) engine and extended with a full
**Home Up / DIY Home** style customizer.

It lets you run **multiple copies of the same app side by side** (clone apps, dual apps),
keep them isolated from each other, and personalise the whole home screen — icons,
positions, size, names, folders and wallpaper — **separately for every user profile**.

> ⚠️ Infinity is a **modded / forked build**. It is _not_ affiliated with the original
> BlackBox project. See [Credits](#credits).

---

## ✨ Features

### 🧩 App cloning & isolation
- Run **many copies** of the same app (WhatsApp, Instagram, games, …) at the same time.
- Full **per-user isolation** — User 0, User 1, User 2 … each with its own apps and data.
- Launch cloned apps as **shortcuts** or straight from the home screen.

### 📥 Easy installs
- **Install App** — pick any APK from storage and install it into the sandbox.
- **System App** — MT-Manager style list of already-installed apps with
  **USER APP / SYSTEM APP** tabs, search and one-tap install.
- **Open with → Install into Infinity** — install an APK from any file manager or
  browser, just like a normal launcher.

### 🏠 DIY Home (real home screen, every user)
The home screen *is* the customizer — no separate screen, no extra mode to hunt for.
- **Free placement** — drag any icon anywhere; the position is saved.
- **Resize / zoom** — make icons small or large.
- **Rename** — give any app a custom name.
- **Change icon** — built-in editor with crop, zoom and tilt.
- **Folders** — group apps and rename the folder.
- **Grid size**, **hide labels**, **reset** and **uninstall**.
- Everything is stored **per user** — changing your layout never affects another profile.
- Long-press an icon for the action menu; long-press the **+** button to toggle **Edit mode**.

### 🎨 Look & feel
- Personalised home with a divider header, custom title and a full-bleed background photo.
- Translucent menu, white-transparent floating **+** button, dark, edge-to-edge theme.
- In-app **Settings** with a clean profile card.

### 🛠 Tools
- **Device spoofing** (device / build info) and fake location overlays.
- **GMS support** helpers for Google-dependent apps.
- **Permission auto-grant** inside the sandbox (fixes apps stuck on permission pages).
- **App freeze** rules and a dark-mode toggle.

---

## 📦 Download

**[⬇️ Download the latest APK from Releases](https://github.com/toxicamit07s/Infinity/releases/latest)**

Every release is signed and checksummed. The current build is also committed in
[`release/`](release).

| File | Version | Size | SHA-256 |
|---|---|---|---|
| `Infinity-v1.1.0.apk` | v1.1.0 | ~8.1 MB | `57f01cd67eecb621fd71a63efafff57565915b297100f21b65e958dd90dae3c6` |
| `Infinity-v1.0.0.apk` | v1.0.0 | ~8.1 MB | `6a1336501d37f005a2258691db53fc0bb669ae1902f294ae48c228c228ffe866` |

Verify the download:

```bash
sha256sum Infinity-v1.1.0.apk
# 57f01cd67eecb621fd71a63efafff57565915b297100f21b65e958dd90dae3c6  Infinity-v1.1.0.apk
```

---

## 🚀 Install

1. Download `Infinity-v1.1.0.apk`.
2. Allow **Install unknown apps** for your browser / file manager.
3. Open the APK and install.
4. Launch **Infinity** and tap **+** to add apps.

> Needs **Android 7.0 (Nougat)** or newer.

### झटपट शुरुआत (Hindi)
1. `Infinity-v1.1.0.apk` डाउनलोड करें।
2. "अज्ञात स्रोत से इंस्टॉल" चालू करें और APK इंस्टॉल करें।
3. ऐप खोलें → **+** दबाकर ऐप्स जोड़ें।
4. किसी आइकॉन को **long-press** करें → Rename / Change icon / Icon size / Uninstall।
5. नीचे वाले **+** को **long-press** करें → **Edit mode** ON → आइकॉन को कहीं भी drag करें → फिर long-press से Edit mode OFF।

---

## 🧭 Usage

| Action | What happens |
|---|---|
| Tap **+** | Open the **Add apps** screen (USER APP / SYSTEM APP tabs) |
| Long-press **+** | Toggle **Edit mode** (drag icons anywhere) |
| Long-press an icon | Rename · Change icon · Icon size · Reset · Uninstall |
| Open an APK from a file manager | **Install into Infinity** automatically |
| Settings → Install App | Pick an APK and install it into the sandbox |

All customizations are **per user**, so User 0 and User 1 can look completely different.

---

## 🗂 Repository layout

```
.
├── release/            Signed APKs + checksums
├── source/             Mod source (Java) added on top of BlackBox
├── keystore/           Release signing key (see keystore/README.md)
├── docs/               Screenshots and build notes
├── README.md
├── CHANGELOG.md
└── LICENSE             GPL-3.0
```

---

## 🏗 Build from source

Infinity is built by decompiling a BlackBox APK, injecting the `source/` classes and
applying the manifest/string changes, then rebuilding and signing. Full steps and the
exact toolchain are in **[docs/BUILDING.md](docs/BUILDING.md)**.

Short version:

```bash
# 1. inject source (javac against android.jar)
# 2. convert to dex with d8 -> classes3.dex
# 3. rebuild APK (apktool) and append classes3.dex
# 4. sign
apksigner sign --ks keystore/infinity-release.jks \
  --ks-pass pass:Infinity2025 --key-pass pass:Infinity2025 \
  --ks-key-alias infinity --out Infinity-v1.0.0.apk base.apk
```

---

## ❓ FAQ

**Will a new version keep my apps and data?**
Yes — as long as the update is signed with the **same key** (the one in
[`keystore/`](keystore)). Updating over a build signed with a different key fails with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`.

**Install fails with `INSTALL_FAILED_DUPLICATE_PERMISSION`?**
That happens when the package id was renamed but some provider authorities or the
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` still use the old id. Every reference must
match `org.infinity.toxicamit7s` (fixed in v1.0.0).

**Does Infinity need root?**
No. It runs as a normal app using a virtualisation container.

**Some games / banking apps crash inside Infinity?**
Apps with strong native anti-virtualisation protection can detect the container and
crash. Those are best run outside Infinity.

**Building it myself?**
See [docs/BUILDING.md](docs/BUILDING.md).

---

## 🙏 Credits

- **[BlackBox](https://github.com/FBlackBox/BlackBox)** by *niunaijun / 8d7c* — the virtual
  app engine this project is based on (GPL-3.0).
- **AndroidX**, **apktool**, **d8**, **apksigner** and the open-source Android community.

## 📄 License

Released under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).
Because Infinity is a derivative of BlackBox (GPL-3.0), the same license applies.
Source for the modifications is available in [`source/`](source).

## ⚠️ Disclaimer

This app is provided **as-is, for personal use**. Only install apps you own or that you
are legally allowed to use. Cloning or modifying some applications may violate their
terms of service. The author is not responsible for any misuse or for data loss.
