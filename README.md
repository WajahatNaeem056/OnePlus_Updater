# OnePlus Updater

A native Android app (Kotlin + Jetpack Compose) that finds, downloads and unpacks full OTA firmware for OnePlus phones, straight from OnePlus update servers. It also builds flashable packages on the phone (**Flasher Builder**) and downloads any file link with several connections (**Downloader**).

Maintained by [WajahatNaeem056](https://github.com/WajahatNaeem056).

**Requires Android 13 or newer.** Works only on OnePlus devices. Flasher Builder needs an arm64 device.

## Download

Get the latest APK from the [Releases](../../releases) page.

Every push to `main` also builds a signed test APK on GitHub Actions: open the **Actions** tab, pick the latest run and download its artifact.

## Features

### Updates

- **Latest full OTA lookup** with a fresh link on every check, so links are never stale.
- **Three sources, checked together**: OnePlus Early Access, your device's own region server on OnePlus, and a backup server. The newest verified package is shown, and on the same version the official OnePlus source wins.
- **Early Access**: newer builds that OnePlus is still rolling out. They are labelled in the app.
- **Regions**: Global, EU, India and China.
- **Backup server**: used for every device. China devices accept only CN builds from it, and other devices never get a CN build.
- **Region guard**: a package is shown only if its own metadata matches your device and region. If it carries no readable model, it is marked unverified, not guessed.
- **Changelog and Source log**: the official changelog opens in a popup (with a translate chip for Chinese), and the Source log shows which version each source found.
- **Background check**: looks for a new OTA every 6 hours and notifies you. On by default.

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
| Devices | Per-region device list with search, to fetch the OTA for other OnePlus devices. |
| Tools | Flasher Builder, Downloader and Partition Extraction. |
| Settings | Theme (AMOLED, Dark, Auto, Light), background check, app update. |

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

## Project structure

```
OnePlus_Updater/
├─ app/
│  ├─ build.gradle.kts                  # App module: version, dependencies, Chaquopy (Python 3.12)
│  └─ src/
│     ├─ main/
│     │  ├─ java/com/wajahatnaeem/oneplusupdater/
│     │  │  ├─ ServiceLocator.kt        # Creates and shares the app's services (source chain, HTTP, downloader)
│     │  │  ├─ background/
│     │  │  │  └─ UpdateCheckWorker.kt  # Checks for a new OTA every 6 hours and sends the notification
│     │  │  ├─ data/                    # Where OTA info comes from
│     │  │  │  ├─ OtaSource.kt          # SourceChain: asks all sources together, newest verified package wins
│     │  │  │  ├─ OplusSource.kt        # OnePlus server of the device's own region
│     │  │  │  ├─ OplusEarlySource.kt   # Early Access: newer builds still being rolled out
│     │  │  │  ├─ OxygenUpdaterSource.kt# Backup server, with the CN region lock
│     │  │  │  ├─ OplusV5Client.kt      # OnePlus /update/v5 gateway client
│     │  │  │  ├─ OplusV6Client.kt      # OnePlus /update/v6 gateway client
│     │  │  │  ├─ OplusServers.kt       # Server list per region, with RSA public keys
│     │  │  │  ├─ OplusCrypto.kt        # Request encryption (AES-256-CTR, RSA-wrapped key)
│     │  │  │  ├─ DanielCatalog.kt      # Public catalog of older real builds, used by Early Access
│     │  │  │  ├─ RegionGuard.kt        # Rejects a package that does not match your model and region
│     │  │  │  ├─ LinkResolver.kt       # Fresh download links and link status
│     │  │  │  ├─ DeviceCatalog.kt      # Device and region list
│     │  │  │  ├─ ChangelogPage.kt      # Loads the official changelog page
│     │  │  │  ├─ ChangelogTranslator.kt# Chinese to English translation for changelogs
│     │  │  │  ├─ AppUpdate.kt          # Checks for a new app release
│     │  │  │  └─ Models.kt             # OtaPackage, SourceType and other shared models
│     │  │  ├─ device/
│     │  │  │  ├─ DeviceInfo.kt         # Reads the phone's model, product name and region
│     │  │  │  └─ OtaSupport.kt         # Decides whether a device has an OTA source
│     │  │  ├─ download/
│     │  │  │  ├─ DownloadService.kt    # Foreground service for OTA downloads
│     │  │  │  ├─ ResumableDownloader.kt# HTTP Range resume with If-Range, keeps the .part file
│     │  │  │  ├─ Aria2Service.kt       # Foreground service that runs aria2c for the Downloader
│     │  │  │  └─ DownloadState.kt      # Download progress and state
│     │  │  ├─ extract/                 # Partition extraction
│     │  │  │  ├─ PartitionExtractorWorker.kt  # Background extraction job with saved progress
│     │  │  │  ├─ ExtractPaths.kt       # Output folders under Downloads
│     │  │  │  ├─ arb/                  # Anti-rollback index (ArbChecker, XblConfigParser)
│     │  │  │  ├─ engine/               # OtaExtractor and local ZIP access
│     │  │  │  ├─ network/              # Range HTTP client and server capability check
│     │  │  │  ├─ payload/              # payload.bin manifest and partition extractor
│     │  │  │  ├─ resume/               # Saved extraction state for Pause/Resume
│     │  │  │  ├─ utils/                # BsDiffApplier
│     │  │  │  └─ zip/                  # Remote ZIP central directory parser
│     │  │  ├─ flasher/                 # Flasher Builder
│     │  │  │  ├─ BuildService.kt       # Foreground service that runs a build
│     │  │  │  ├─ data/                 # LocalEngine (build engine), Catalog, DeviceDetector, NativeTools,
│     │  │  │  │                        # LocalInbox (OTA and image inbox), LocalExport (Save to Downloads),
│     │  │  │  │                        # RepoBundle, Prefs, UiState, MainViewModel
│     │  │  │  └─ ui/                   # Flasher Builder Compose screens, icons and theme
│     │  │  └─ ui/                      # Compose screens
│     │  │     ├─ MainActivity.kt       # App entry, glass navigation bar, tab pages
│     │  │     ├─ Screens.kt            # Home, Devices and Settings screens
│     │  │     ├─ OtaViewModel.kt       # State for Home, Settings and app update
│     │  │     ├─ ExtractTab.kt         # Tools list and Partition Extraction screen
│     │  │     ├─ ExtractViewModel.kt   # Extraction state, Pause/Resume
│     │  │     ├─ DownloaderPage.kt     # Downloader screen
│     │  │     ├─ ToolHeader.kt         # Header with back button for tool pages
│     │  │     ├─ GlassStyle.kt         # Glass colors, cards and theme (AMOLED, Dark, Auto, Light)
│     │  │     ├─ GlassShape.kt         # Continuous rounded corner shapes
│     │  │     ├─ LinkTools.kt          # Copy, open and share helpers for links
│     │  │     ├─ TapGuard.kt           # Prevents accidental double taps
│     │  │     ├─ AppIcons.kt           # App icon set
│     │  │     └─ glass/                # Glass bar, floating bottom bar, pill dropdown menu,
│     │  │                              # plus animation/, liquid/ and modifier/ helpers
│     │  ├─ python/
│     │  │  └─ android_entry.py         # Chaquopy entry point that adapts Flasher_Builder to Android
│     │  ├─ assets/
│     │  │  ├─ oneplus_devices.json     # Device list bundled in the app (same as devices/oneplus.json)
│     │  │  └─ catalog.json             # Flasher Builder devices, types and regions
│     │  └─ res/                        # Icons and resources
│     └─ test/                          # Unit tests (OtaSupportTest)
├─ devices/
│  └─ oneplus.json                      # Device and region catalog
├─ tools/
│  ├─ fetch_arm64_tools.sh              # Downloads otaripper, lpmake and aria2c (arm64), SHA-256 checked
│  ├─ bundle_repo.py                    # Packs the needed Flasher_Builder files into the app
│  ├─ validate_catalog.py               # Checks that the two device lists are identical
│  └─ check_new_devices.py              # Lists OnePlus models missing from devices/oneplus.json
├─ .github/workflows/
│  ├─ build.yml                         # Test release APK on every push
│  ├─ release.yml                       # Manual signed release
│  └─ new-devices.yml                   # Daily check for new devices
├─ build.gradle.kts
├─ gradle.properties
└─ settings.gradle.kts
```

## Build

CI builds automatically (see Download). A local build needs JDK 17, Gradle 8.13 and Python 3.12.

Flasher Builder and the Downloader need files that are not stored in git. CI runs these steps itself; for a local build run them first:

| Command | What it does |
|---|---|
| `bash tools/fetch_arm64_tools.sh` | Downloads `otaripper`, `lpmake` and `aria2c` (arm64), checks SHA-256 and puts them in `jniLibs`. |
| `python3 tools/bundle_repo.py` | Packs the needed part of Flasher_Builder into `assets/repo.tar.xz`. |
| `python3 tools/validate_catalog.py` | Checks that the two device lists are identical. |
| `gradle assembleDebug` | Builds a debug APK. |
| `gradle testDebugUnitTest` | Runs the unit tests. |

To publish a release, bump `versionName` / `versionCode` in `app/build.gradle.kts`, push, then open the **Actions** tab, pick **Release APK** and press **Run workflow**. It needs the repo secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

## Device list

`devices/oneplus.json` is the device and region catalog. A copy is bundled at `app/src/main/assets/oneplus_devices.json`, and both files must be identical (CI checks this). `tools/check_new_devices.py` lists models that exist online but not in the catalog; a person adds the market name and region.

## Credits

- **OnePlus Updater** app (design, code and maintenance): [WajahatNaeem056](https://github.com/WajahatNaeem056).
- [Flasher_Builder](https://github.com/koaaN/Flasher_Builder) by koaaN: the build backend and device tables.
- [FlasherBuilderAndroid](https://github.com/Senan521/FlasherBuilderAndroid) by Senan521: the Android version of Flasher Builder, which Flasher Builder in this app is built from.
- [otaripper](https://github.com/syedinsaf/otaripper) by syedinsaf: OTA payload extraction.
- `lpmake` (arm64) from [MIO-KITCHEN-SOURCE](https://github.com/ColdWindScholar/MIO-KITCHEN-SOURCE).
- `aria2c` 1.37.0 from [aria2](https://github.com/aria2/aria2), used by the Downloader.
- Chaquopy: Python on Android.

Their licenses are bundled in the APK where required.

## Rules for changes

- Keep the `.part` file on download errors.
- Keep `Accept-Encoding: identity` and `If-Range` on resume.
- Keep sources asked together: the newest verified package wins, and official beats backup on the same version.
- Keep the CN region lock on the backup source.
- Keep the OnePlus-only gate.
- Ask a device only on its own region's server.
- Keep the SHA-256 check in `fetch_arm64_tools.sh` when updating `otaripper`, `lpmake` or `aria2c`.
- Keep Flasher Builder arm64-only, and keep the native tools as `lib*.so` in `jniLibs`.
- Keep the blocked images (`vbmeta*`, `super`) non-replaceable in Change image.
- Do not edit the upstream Flasher_Builder sources; adapt them in `android_entry.py`.
