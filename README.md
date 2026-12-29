<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="MawjDl logo" width="110" />
  <h1>MawjDl — موج</h1>
  <p><b>Ride the stream. Save the wave.</b></p>
  <p>A small, fast Android app to save public YouTube and Facebook videos.</p>
  <p>
    <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/windows1984xp/mawjdl-downloader?style=flat-square&label=Download" alt="Latest release" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="GPL-3.0" />
  </p>
</div>

## How to use

1. Open **YouTube** or **Facebook** and tap **Share** on a video.
2. Choose **MawjDl**.
3. Pick **Music** (M4A or MP3) or **Video** (144p up to 1080p). The size of each choice is shown.
4. The file is saved to your phone.

Only **public** videos work. No ads, no tracking, no account.

## Screenshots

<p align="center">
  <img src="docs/screenshots/download.jpg" width="23%" />
  <img src="docs/screenshots/quality.jpg" width="23%" />
  <img src="docs/screenshots/queue.jpg" width="23%" />
  <img src="docs/screenshots/history.jpg" width="23%" />
</p>

## Install

Download the latest `MawjDl-v…-arm64.apk` (or `-arm32.apk`) from [**Releases**](../../releases/latest) and open it. Phone must be **Android 8.0+**. Pick `arm64` for most phones, or `arm32` for older 32-bit phones.

## Build it yourself

GitHub Actions builds the app. Or on a computer with JDK 21 and the Android SDK: `./gradlew assembleDebug`.

## Credits

MawjDl is made by [windows1984xp](https://github.com/windows1984xp). It is based on [VRKA Android](https://github.com/MaverickRox/VRKA-Android) by MaverickRox, under the same **GPL-3.0** licence ([LICENSE](LICENSE)). Built with [yt-dlp](https://github.com/yt-dlp/yt-dlp), [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) and [FFmpeg](https://ffmpeg.org) — see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). The original readme is in [docs/README_VRKA_ORIGINAL.md](docs/README_VRKA_ORIGINAL.md).

Use it only for videos you have the right to save.
