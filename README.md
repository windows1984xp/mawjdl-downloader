<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="MawjDl logo" width="128" />
  <h1>MawjDl — موج</h1>
  <p><b>Ride the stream. Save the wave.</b></p>
  <p>A fast, lightweight Android downloader for public YouTube and Facebook videos.</p>
  <p>
    <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="GPL-3.0" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/ABI-arm64--v8a-0AA7E8?style=flat-square" alt="arm64-v8a" />
  </p>
</div>

---

**MawjDl** (موج, "wave") is a personal fork of [VRKA Android](https://github.com/MaverickRox/VRKA-Android), trimmed down and re-themed for one job: saving public videos from YouTube and Facebook quickly, with no clutter.

## What it does

- Share a YouTube or Facebook link to MawjDl from any app and a compact sheet opens.
- Pick **Music** (M4A or MP3) or **Video** (1080p, 720p, 480p, 360p, 240p, 144p).
- The size of each option is looked up as soon as you share the link.
- Video is saved as MP4 whenever the source has one.
- Everything runs on your device with bundled `yt-dlp` and `FFmpeg`. No ads, no analytics.

## What changed from VRKA

| Area | Change |
| --- | --- |
| Browser fallback (GeckoView, uBlock) | Removed, which makes the app much smaller |
| Share sheet | Rebuilt as a simple list with sizes |
| Qualities | Added 240p, 144p and M4A; removed "Best available" |
| Look | New name, logo, splash and blue colour scheme |
| Languages | English and Arabic (in progress) |

Only **public** videos are supported. Private or login-only videos are not.

## Build

Debug builds are produced by GitHub Actions (`.github/workflows/build-apk.yml`) on every push to a non-`main` branch. Open **Actions**, pick the latest run, and download the `app-debug-apk` artifact. A debug build is signed with a temporary key, so uninstall an older build before installing a new one.

Local build: JDK 21 and the Android SDK, then `./gradlew assembleDebug`.

## Credits and licence

MawjDl is based on [VRKA Android](https://github.com/MaverickRox/VRKA-Android) by MaverickRox and is released under the same **GPL-3.0** licence (see [LICENSE](LICENSE)). It also relies on [yt-dlp](https://github.com/yt-dlp/yt-dlp), [youtubedl-android](https://github.com/yausername/youtubedl-android) and [FFmpeg](https://ffmpeg.org). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). The original VRKA readme is kept in [docs/README_VRKA_ORIGINAL.md](docs/README_VRKA_ORIGINAL.md).

Use MawjDl only for content you have the right to save.

---

<div dir="rtl" align="right">

**موج** تطبيق أندرويد خفيف وسريع لتنزيل الفيديوهات العامة من يوتيوب وفيسبوك. شارك الرابط من أي تطبيق، اختر الصوت (M4A أو MP3) أو الفيديو (من 144 إلى 1080)، وسيظهر الحجم لكل خيار.

</div>
