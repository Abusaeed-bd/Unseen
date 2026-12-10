# Unseen

**Apps can't watch what they can't see.**

Unseen blocks the trackers hidden inside your Android apps — with one tap, and
without turning off any app permissions, so your apps keep working.

## How it works

Unseen runs a small VPN **on your phone only**. It does not send your traffic
to any server. It only looks at DNS lookups (the "address book" requests apps
make before they connect):

- Request for a known tracker (for example `app-measurement.com`, `appsflyer.com`)
  → answered with `0.0.0.0`, so the app can't reach it.
- Anything else → passed to a normal DNS server (1.1.1.1, then 8.8.8.8).

All other internet traffic goes out directly, as usual.

## Features (v0.4.0)

**Protection**
- One-tap protection on/off, plus a Quick Settings tile
- Blocks trackers (built in), ads (~78,000 domains), scam/phishing/malware sites and,
  optionally, gambling sites. The lists update daily.
- Spots fake bKash / Nagad pages and warns you with a notification
- "Pause for 10 minutes" for banking apps; protection comes back by itself
- Pause protection for a single app; allow a single site if blocking it broke something
- bKash, Nagad and Rocket are left out by default (they refuse to run with a VPN on)
- Block internet for a single app (for offline games and tools)
- Phone makers' own data collection (OPPO / OnePlus / Realme HeyTap, Xiaomi) is blocked
- The phone's own virus scanner and permission manager are never blocked

**Make my phone safe (v0.4)**
- A safety score out of 100 from 12 checks: protection, scam blocking, risky apps,
  Always-on, Private DNS, background running, ads, phone-maker tracking, gambling,
  app lock, list freshness and notifications
- "Fix everything Unseen can" turns on every in-app protection in one tap; the rest
  each have a Fix button that opens the right Android screen
- Short scam-awareness tips for Bangladesh (OTP/PIN, "sent by mistake" money,
  hacked friends' links, casino bonuses, Accessibility, job and loan-app scams)
- Bengali option (Overview, safety screen, tips and alerts for now)
- Phone maker packs: Xiaomi, OPPO/Realme, Vivo, Samsung and Huawei phones download
  hagezi's native tracker list for their brand (GPL-3.0)
- Night block: chosen apps get no internet during the night hours you pick
- Unusual-behaviour alert, at most once a day per app, when an app tries trackers
  far more than its usual day

**Awareness**
- Today and last-7-days counts. When an app retries the same blocked server, repeats
  within a minute count once, so the numbers stay honest
- A careful estimate of data saved, and of money saved on mobile data, in taka, using
  your own data pack's price
- When Android doesn't say which app made a request, it is shown as "Probably <app>"
  only if a single app contacted that server that day
- For each app: which companies it tried to send data to, and why
- A–F privacy grade per app (tracker companies + sensitive permissions)
- Weekly report notification every Friday evening, and a "Share my week" image

**Safety**
- App lock: fingerprint/PIN before protection can be turned off or apps paused
- Alert and history entry if protection is turned off from phone settings
- Guide to Android's Always-on VPN
- Notices when the phone stops Unseen to save battery, and shows how to prevent it
  on Xiaomi, OPPO / OnePlus / Realme, Vivo, Tecno / Infinix, Samsung and Huawei
- Security check: lists apps with Accessibility, device admin, notification or
  keyboard access, and marks the ones worth a look
- Link checker: paste a link, or share a message to "Check link with Unseen", to see
  whether it is a known scam before opening it

## Known limits

- If **Private DNS** is set to a specific provider in Android settings, Unseen
  can't see DNS. The app shows a warning; set Private DNS to *Automatic* or *Off*.
- Only one VPN can run at a time on Android.
- Apps that use their own encrypted DNS can bypass DNS blocking.
- Some phones stop background apps to save battery. Unseen tells you when this
  happened and how to stop it, but can't prevent it on its own.
- "Block internet for this app" works through DNS: apps that connect by IP address
  can still get through.

## Build

Open the folder in Android Studio and press Run, or:

```
./gradlew assembleDebug
```

The APK is in `app/build/outputs/apk/debug/`. Every push to `main` also builds
the APK on GitHub Actions (see the **Actions** tab → latest run → *Artifacts*).

Requires Android 10 or newer.

## Releases (signed APK)

Releases are made automatically (`.github/workflows/release.yml`): when a push to `main`
changes `versionName` in `app/build.gradle.kts` to a version that has no release yet, the
workflow builds a signed APK, creates the tag (for example `v0.3.6`) and the release, takes
the notes from `CHANGELOG.md` and attaches the APK.

One-time setup, in **Settings → Secrets and variables → Actions**, add:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | the release keystore, base64-encoded |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `unseen` |
| `KEY_PASSWORD` | key password |

To hold a version back while testing, write its heading in `CHANGELOG.md` as
`## 0.3.6 (draft)`. To release it, delete ` (draft)` and commit. About ten minutes later
`Unseen-v0.3.6.apk` is on the Releases page. It can also be started by hand from
**Actions → Release APK → Run workflow**.
The key itself is never stored in this repository.

## Privacy

Unseen has no analytics, no ads and no servers. It only downloads the public block
lists once a day; nothing about you or your apps is ever sent.

## Lists

- Trackers: `app/src/main/assets/blocklist.txt` (one domain per line; subdomains blocked too)
- Ads and gambling: [StevenBlack/hosts](https://github.com/StevenBlack/hosts) (MIT)
- Phishing and malware: [malware-filter](https://gitlab.com/malware-filter) by curben (CC BY-SA 4.0),
  built from OpenPhish, PhishTank and URLhaus data. OpenPhish's community feed is for
  non-commercial use: check this before charging money for the app.

## License and official builds

Copyright (C) 2026 Abu Saeed. Unseen is free software under the
[GNU General Public License v3.0](LICENSE): you may use, study, share and change it, but a
changed version must keep this copyright notice and stay open source under the same license.

The name "Unseen" and its icon are not covered by the code license. Please don't publish a
changed app under the name Unseen or with its icon.

**Official builds** come only from this repository's
[Releases](https://github.com/Abusaeed-bd/Unseen/releases). They are signed with a key whose
SHA-256 certificate fingerprint is:

```
77:1C:7A:E0:FF:23:A1:A9:D1:F8:C3:7C:08:5D:0F:F0:FE:B9:19:42:57:2D:B8:1D:20:C7:9B:EF:2B:BB:32:EF
```

An APK with any other signature is not from this project.

Third-party parts: Inter and Geist Mono fonts (SIL Open Font License, see `licenses/`),
Haze and ZXing Android Embedded (Apache-2.0), and the block lists Unseen downloads (each under
its own license, for example hagezi's lists under GPL-3.0).
