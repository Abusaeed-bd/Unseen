# Unseen

**Apps can't watch what they can't see.**

Unseen blocks the trackers hidden inside your Android apps — with one tap, and
without turning off any app permissions, so your apps keep working.

## How it works

Unseen runs a small VPN **on your phone only**. It does not send your traffic to any server.
It looks at DNS lookups (the "address book" requests apps make before they connect):

- Request for a known tracker, ad or scam server (for example `app-measurement.com`) → answered
  as "not found", so the app can't reach it.
- Anything else → sent on to a public DNS server over HTTPS (Cloudflare, Google, Quad9), and
  over normal DNS if those fail, so browsing never stalls.

All other internet traffic goes out directly, as usual. The optional **full traffic mode**
(experimental, off by default) also sees connections made without a lookup.

## Features (v0.7.0)

**Blocking**

- One-tap protection on/off, plus a Quick Settings tile
- Blocks trackers (built in), ads (~78,000 domains), scam/phishing/malware sites and, optionally,
  gambling sites. The lists update daily.
- Hidden trackers behind a site's own address (CNAME cloaking) are caught
- Apps that go around Unseen with their own private DNS are turned away (browsers keep their
  own Secure DNS)
- Phone makers' own data collection is blocked with per-brand lists (Xiaomi, OPPO / OnePlus /
  Realme, Vivo, Samsung, Huawei); system update servers always go through
- Encrypted lookups (DNS-over-HTTPS) with fallback to normal DNS
- Pause protection for 10 minutes, for one app, or allow a single site; block internet for one
  app; Night block for chosen apps
- bKash, Nagad and Rocket are left out by default (they refuse to run with a VPN on)

**Full traffic mode (experimental)**

- Every IPv4 and IPv6 connection goes through Unseen, so you see which app connected where,
  also when it made no DNS lookup. Trackers reached that way are cut by their website name.
- "Connections today" per app, kept in memory only
- A safety net turns it off if connections stop getting through. It can slow the internet.

**Scams and safety**

- Scam message warnings from notifications (OTP requests, "sent by mistake" money, threats,
  prizes, scam links), in the language of the message. Nothing is stored.
- Link checker: paste a link, share a message to "Check link with Unseen", or scan a QR code
- Look-alike banking and wallet apps (bKash, Nagad, Rocket, banks) in the Security check
- Security check: apps with Accessibility, device admin, notification or keyboard access
- Permission clean-up and a new-app scan for tracker/ad SDKs, with a Play Store link to the
  Exodus Privacy report before installing
- A safety score out of 100, with "Fix everything Unseen can" and a Fix button for the rest
- App lock: fingerprint/PIN before protection can be turned off
- Notices when the phone stops Unseen to save battery, and how to prevent it per brand

**Awareness**

- Today and last-7-days counts; which companies each app tried to send data to, and why
- A–F privacy grade per app
- "How free apps earn": ads, tracking code, the advertising ID, and the week by kind
- Last night: which apps used data while you slept, with Block at night
- Weekly report notification, "Share my week" image, and an Export report for bug reports
- Estimate of data and money saved, in taka, using your own data pack's price
- Simple mode for family: big status and four big buttons
- English and Bengali

## Known limits

- If **Private DNS** is set to a specific provider in Android settings, Unseen can't see DNS.
  The app shows a warning; set Private DNS to *Automatic* or *Off*.
- Only one VPN can run at a time on Android.
- Without full traffic mode, apps that connect straight to an IP address, or use their own
  encrypted DNS that Unseen cannot recognise, can bypass DNS blocking.
- Some phones stop background apps to save battery. Unseen tells you when this happened and
  how to stop it, but can't prevent it on its own.
- "Block internet for this app" works through DNS unless full traffic mode is on.
- Full traffic mode is experimental and can slow the internet.

## Build

Open the folder in Android Studio and press Run, or:

```
./gradlew assembleFullDebug
```

There are two editions: **full** (GitHub Releases and F-Droid, everything including ad blocking)
and **play** (for Google Play, whose rules don't allow blocking other apps' ads). The APK is in
`app/build/outputs/apk/full/debug/`. Every push to `main` also builds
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
