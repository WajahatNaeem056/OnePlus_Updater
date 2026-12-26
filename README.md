# OnePlus Updater

A native Android app (Kotlin + Jetpack Compose) that finds, downloads and unpacks full OTA firmware for OnePlus, OPPO and realme devices. It also builds flashable packages on the phone (**Flasher Builder**) and downloads any file link with several connections (**Downloader**).

Maintained by [WajahatNaeem056](https://github.com/WajahatNaeem056).

**Requires Android 12 or newer.** Supports OnePlus, OPPO and realme devices. Flasher Builder needs an arm64 device.

## Download

Get the latest APK from the [Releases](../../releases) page.

Every push to `main` also builds a signed test APK on GitHub Actions: open the **Actions** tab, pick the latest run and download its artifact.

## Features

### Updates

- **Latest full OTA lookup** with a fresh link on every check, so links are never stale.
- **Three sources, checked together**: Early Access, your device's own region server and a backup server. The newest verified package is shown, and on the same version the official source wins.
- **Early Access**: newer builds that are still rolling out. They are labelled in the app.
- **Regions**: Global, EU, India and China, plus Singapore.
- **Backup server**: used for every device. China devices accept only CN builds from it, and other devices never get a CN build.
- **Region guard**: a package is shown only if its own metadata matches your device and region. If it carries no readable model, it is marked unverified, not guessed.
- **Changelog and Source log**: the official changelog opens in a popup (with a translate chip for Chinese), and the Source log shows which version each source found.
- **Background check**: looks for a new OTA every 1 to 24 hours (your choice) and notifies you. On by default.
- **Languages**: Russian, Chinese, Turkish and Arabic (in-app choice needs Android 13).

### Downloading

- **Background download** with pause/resume. A `.part` file is kept on errors, MD5 is verified, and Save to Downloads makes the file visible to the system updater's local-install picker.
- **Downloader**: any file link with aria2 (1, 4, 8 or 16 connections), pause/resume, Google Drive share links, and the file name and size shown.

### Extracting

- **Partition extraction** from a link (only the needed parts are fetched) or from a local OTA `.zip`, with search, multi-select and Pause/Resume.
- **ARB check**: reads the anti-rollback index from the OTA's `xbl_config`.
- Output goes to `Downloads/OnePlus Updater/<OTA name>/`.

### Flasher Builder

Builds a flasher package on the phone from a full OTA (link or local ZIP). See the section below.

## Tabs

| Tab | What it does |
|---|---|
| Home | Detects your device and region and checks for the latest full OTA. Changelog, Source log, download link (copy), Download / Pause / Resume / Cancel. |
| Devices | Per-region device list with search, to fetch the OTA for other OnePlus, OPPO and realme devices. |
| Tools | Flasher Builder, Downloader and Partition Extraction. |
| Settings | Language, background check, app update, links. |

## Flasher Builder

Flasher Builder turns a full OTA into a flasher package, fully on the phone. The build backend is the [Flasher_Builder](https://github.com/koaaN/Flasher_Builder) Python code, which runs inside the app through Chaquopy (Python 3.12). It is not modified; `android_entry.py` only adapts it to Android.

**Requirements:** an arm64 device (the native tools are arm64 only) and an APK built with the tools (the CI APKs already include them).

### How to use

1. Open the **Tools** tab and tap **Flasher Builder**.
2. Pick the device. **Detect My Device** reads the phone's marketing name and matches it to the catalog, and it never guesses: if the name does not match exactly, you pick the device from the list.
3. Choose the **Flasher type** and **Region**. Only combinations that exist for that device are offered.
4. Give the OTA as a **Link** (full OTA ZIP link) or a **File** from the device. For devices that need it (for example the Ace 6 COS), a BASE OTA ZIP is asked for too.
5. For some builds the app asks whether to pack the vulnerable ABL (16.0.6). Choose Yes or No; the build will not start without an answer.
6. Press **Start build**. Progress is shown in 5 steps: preparing bloat files, downloading or preparing the OTA, preparing flasher files, extracting images, packaging with SHA-256. Tap a step to see its log lines.
7. When it is done, use **Save to Downloads**. The ZIP and its `.sha256` file are copied to `Download/OnePlus Updater/Flasher/`.

### Flasher types

`Super Flasher`, `Regional Flasher`, `SuperHybrid Flasher` and `RegionalHybrid Flasher`. The list of devices, types and regions comes from `app/src/main/assets/catalog.json`, which is generated from the Flasher_Builder `build_tools.yml` tables (17 devices, 86 valid combinations).

### Change image (advanced)

Turn on **Change image** to replace images in the package with images from another ROM.

- Paste an OTA link and press **Scan images**. Only the OTA manifest is downloaded. Select the images you want and press **Extract selected**; only those partitions are downloaded (HTTP Range).
- Or use **Choose image from device**. The file name must be the partition name, for example `odm.img`.
- `vbmeta`, `vbmeta_system`, `vbmeta_vendor` and `super` cannot be replaced, because the builder generates them and replacing them breaks AVB verification. Filesystem images are checked (sparse, erofs or ext4) before the build starts.
- Use only images that are compatible with your device. Wrong images can brick it.

### Storage and running a build

- A build needs about **4x the OTA size** in free space (an 8 GB OTA needs about 32 GB). The app warns when space is low.
- Build files live in the app's internal storage. The bloat cache is kept on purpose so it is not downloaded again for every build. **Clear Workspace** removes everything, including finished builds, so save them to Downloads first.
- Builds can take 10 to 40 minutes. Keep the phone charging and the app open (or its notification showing). A notification tells you when the build is complete or failed.
- You can cancel a running build. Turn on the log (Log page, with Copy and Clear log) if a build fails.
- **Check native tools** (Diagnostics) runs `otaripper` and `lpmake` once and shows their output, to confirm they work on your device.

## Build

CI builds automatically (see Download). A local build needs JDK 17, Gradle 9.8.1 and Python 3.12.

Flasher Builder and the Downloader need files that are not stored in git. CI runs these steps itself; for a local build run them first:

| Command | What it does |
|---|---|
| `bash tools/fetch_arm64_tools.sh` | Downloads `otaripper`, `lpmake` and `aria2c` (arm64), checks SHA-256 and puts them in `jniLibs`. |
| `python3 tools/bundle_repo.py` | Packs the needed part of Flasher_Builder into `assets/repo.tar.xz`. |
| `python3 tools/validate_catalog.py` | Checks the OnePlus device list. |
| `gradle assembleDebug` | Builds a debug APK. |
| `gradle testDebugUnitTest` | Runs the unit tests. |

To publish a release, bump `versionName` / `versionCode` in `app/build.gradle.kts`, push, then open the **Actions** tab, pick **Release APK** and press **Run workflow**. It needs the repo secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

## Device list

`devices/oneplus.json`, `devices/oppo.json` and `devices/realme.json` are the device and region lists. A copy of each is bundled in `app/src/main/assets/`.

## Credits

- **OnePlus Updater** app (design, code and maintenance): [WajahatNaeem056](https://github.com/WajahatNaeem056).
- [Flasher_Builder](https://github.com/koaaN/Flasher_Builder) by koaaN: the build backend and device tables.
- [FlasherBuilderAndroid](https://github.com/Senan521/FlasherBuilderAndroid) by Senan521: the Android version of Flasher Builder, which Flasher Builder in this app is built from.
- [otaripper](https://github.com/syedinsaf/otaripper) by syedinsaf: OTA payload extraction.
- `lpmake` (arm64) from [MIO-KITCHEN-SOURCE](https://github.com/ColdWindScholar/MIO-KITCHEN-SOURCE).
- `aria2c` 1.37.0 from [aria2](https://github.com/aria2/aria2), used by the Downloader.
- Chaquopy: Python on Android.

Their licenses are bundled in the APK where required.

## Privacy

The app contacts OnePlus/OPPO/realme update servers, Oxygen Updater, Daniel Springer's catalog and GitHub. Using the translate chip sends the changelog text to Google Translate.

## Disclaimer

This is an unofficial app, not affiliated with or endorsed by OnePlus, OPPO or realme. Flashing wrong firmware can brick your device or erase data. Use it at your own risk.

## License

Copyright (C) 2026 WajahatNaeem056

The app's original code is licensed under [GPL-3.0](LICENSE). Third-party components are not covered by it and keep their own terms.
