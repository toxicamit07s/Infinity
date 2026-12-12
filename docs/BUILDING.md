# Building Infinity

Infinity is produced by taking a **BlackBox** APK, injecting the classes in
[`../source`](../source), applying a small set of smali/manifest hooks, then
re-packing and signing. You need the Android SDK build-tools (`d8`, `apksigner`,
`aapt2`, `android.jar`), `apktool` and a JDK.

## Prerequisites

| Tool | Notes |
|---|---|
| `apktool` | 2.x |
| JDK | 8+ (`javac`, `keytool`) |
| Android build-tools | for `d8`, `apksigner`, `aapt2` |
| `android.jar` | e.g. `platforms/android-34/android.jar` |
| BlackBox APK | base build (this fork targets BlackBox **2.0-r1beta**) |

## Layout used while building

```
bb_port/
├── android.jar              # platform android.jar
├── javastubs/               # compile-only stubs (androidx RecyclerView)
├── java/                    # this repo's source/
├── dec/                     # apktool-decoded BlackBox (smali + resources + manifest)
├── classes/  dexout/        # javac / d8 output
└── ks.jks                   # signing key
```

## 1. Decode the base APK

```bash
apktool d -f BlackBox-2.0-r1beta.apk -o dec
```

## 2. Compile the mod sources

The mod code targets Android classes only; compile against `android.jar` plus the
compile-only stubs in `javastubs/`.

```bash
mkdir -p classes dexout
javac -source 8 -target 8 -encoding UTF-8 \
      -classpath "android.jar:androidx_stubs.jar" \
      -d classes $(find java -name '*.java')

d8 --release --min-api 24 --lib android.jar \
   --output dexout $(find classes -name '*.class')
# -> dexout/classes.dex   (this becomes classes3.dex in the APK)
```

## 3. Smali hooks

A few hooks are needed inside the BlackBox classes (they are small and stay stable
between builds):

| File | Hook |
|---|---|
| `view/apps/AppsFragment.smali` | use `ModHomeLayoutManager.create(context)` for the grid |
| `view/apps/AppsAdapter$AppsVH.smali` | call `ModAppCustomizer.apply(...)` and `ModHomeTouch.attach(row, pkg)` |
| `IPackageManagerProxy` / `IActivityManagerProxy$checkPermission` / `IPermissionManagerProxy` | return `GRANTED` from permission checks |
| `BlackBoxCore.smali` | `launchApk`, list/uninstall helpers, vending null-safety |

## 4. Manifest, strings and resources

- `package="org.infinity.toxicamit7s"` and **every** `<provider>` authority,
  the `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` and the `*.stub_receiver` action
  must all use the same package id — a mismatch makes the install fail with
  `INSTALL_FAILED_DUPLICATE_PERMISSION` / `INSTALL_FAILED_CONFLICTING_PROVIDER`.
- `res/values/strings.xml`: `app_name = Infinity`.
- Launcher icons: `res/mipmap-*/ic_launcher.png` and `ic_launcher_round.png`
  (+ `_beta` variants) and `res/drawable/ic_launcher.png`.
- Activities: `ModSettingsActivity`, `SystemAppsActivity`, `CustomizeActivity`,
  `IconEditorActivity`, `ModHomeActivity`, `InstallApkActivity`, and the spoof
  activities. `InstallApkActivity` is exported with `VIEW`/`SEND` filters for
  `application/vnd.android.package-archive`.
- Home theme: `Theme.BlackBox.Home`.

## 5. Rebuild, inject dex, sign

```bash
apktool b dec -o base.apk

# IMPORTANT: ours is classes3.dex (dec/smali = classes.dex, dec/smali_classes2 = classes2.dex)
cp dexout/classes.dex classes3.dex
zip -q base.apk classes3.dex && rm classes3.dex

apksigner sign \
  --ks keystore/infinity-release.jks \
  --ks-pass pass:Infinity2025 --key-pass pass:Infinity2025 \
  --ks-key-alias infinity \
  --out Infinity-v1.0.0.apk base.apk

apksigner verify --print-certs Infinity-v1.0.0.apk
```

## 6. Install & test

```bash
adb install -r -d Infinity-v1.0.0.apk
```

> Never put the mod dex in as `classes.dex` — it must be appended as `classes3.dex`
> (the BlackBox base already ships `classes.dex` and `classes2.dex`).
