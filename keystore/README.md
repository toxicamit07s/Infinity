# Release signing key

`infinity-release.jks` is the key used to sign the official Infinity APKs.

| Field | Value |
|---|---|
| Keystore | `infinity-release.jks` |
| Store password | `Infinity2025` |
| Key alias | `infinity` |
| Key password | `Infinity2025` |
| Key algorithm | RSA 2048 |
| Validity | 10000 days |
| Certificate | `CN=Infinity, O=Infinity, C=IN` |

## Sign a build

```bash
apksigner sign \
  --ks infinity-release.jks \
  --ks-pass pass:Infinity2025 \
  --key-pass pass:Infinity2025 \
  --ks-key-alias infinity \
  --out Infinity-vX.Y.Z.apk base.apk
```

## ⚠️ Important

- **Keep this key.** Every future update must be signed with the **same** key,
  otherwise `adb install -r` / updating over an installed build fails with
  `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
- The key and its password are committed to this repository so that builds and
  updates stay consistent. If you fork Infinity for your **own** distribution,
  **delete it, generate your own key** and never share the password:

  ```bash
  keytool -genkeypair -v -keystore my-release.jks -alias mykey \
    -keyalg RSA -keysize 2048 -validity 10000
  ```
