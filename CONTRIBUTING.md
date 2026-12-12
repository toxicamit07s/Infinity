# Contributing

Thanks for your interest in Infinity! 🎉

## Reporting bugs

Open an issue and include:

- Infinity version (see **Settings → About**, or the file name in `release/`)
- Android version and device model
- The exact steps to reproduce
- What you expected vs. what happened
- A `logcat` snippet if the app crashed:

  ```bash
  adb logcat -d | grep -iE "FATAL EXCEPTION|org.infinity.toxicamit7s"
  ```

## Pull requests

- Keep changes small and focused on one thing.
- Match the existing Java style in [`source/`](source).
- Describe **why** the change is needed.
- If you touch the build, update [`docs/BUILDING.md`](docs/BUILDING.md).

## Notes

- Infinity is a fork of [BlackBox](https://github.com/FBlackBox/BlackBox) (GPL-3.0);
  by contributing you agree your code is released under the same license.
- Do **not** commit generated APKs to a branch — attach them to a Release instead.
