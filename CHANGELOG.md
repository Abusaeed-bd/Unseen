# Changelog

## 0.7.1 (draft)

**From the 25 Dec report**
- Full traffic mode no longer turns itself off because one app keeps retrying one dead server
  (seen twice, at night, when little else was running). The safety net now also needs at
  least 4 different servers to fail. The activity log says how many servers were tried.
- Encrypted lookups: the report now counts every kind of error per server
  (`encryptedDns.errorCounts`, e.g. "9.9.9.9: HTTP 505"), not only the last one.
- The report shows Unseen's own processor time and uptime (`processUse`), to judge battery use.

## 0.7.0 (draft)

**Full traffic mode (experimental, off by default)**
- Settings → Tools → Experimental. Every IPv4 connection from your apps goes through Unseen,
  which makes the same connection itself, so you see which app connected where, also when it
  didn't make a DNS lookup (a fixed address, or its own private DNS).
- "Connections today": by app, each server with how often, how much data, and "without a
  lookup". Kept in memory only.
- Trackers reached without a lookup are cut by their website name (TLS SNI) and counted as
  blocked. "Block internet" and Night block also stop these connections now.
- DNS sent to any server (not only Unseen's) is checked like any other lookup.
- Safety net: if apps keep trying but nothing gets through for two minutes while the phone is
  online, and Unseen itself can still reach the internet, the mode turns itself off and goes
  back to normal blocking. (The first test build turned it off after one bad minute, also
  when the Wi-Fi itself had no internet.)
- IPv6 too, when your network has it (on networks without IPv6 nothing changes). Addresses
  from IPv6 lookups (AAAA) are matched to names like IPv4 ones. The Export report has counts
  per app (no server names).

**From the 12 Dec report**
- Scam warnings: outside messaging apps (for example in Claude), only a link that is on a
  scam list warns now. The "looks suspicious" signs (an unfamiliar long address, a brand name
  in the wrong place) only count in messages, where scams arrive. Two more false warnings in
  the Claude app led to this.
- Full traffic mode: when connections stop getting through, it first restarts itself once;
  only if it happens again within 30 minutes does it turn off. The activity log now says how
  many connections were tried and the last error, so the cause can be found.
- Named more servers seen in Chrome: WordPress.com Stats, Quantcast, Akamai mPulse,
  BuySellAds, Conductrics, Salesforce Commerce Cloud, Vidoomy.

**How free apps earn**
- A second welcome step and a page from Overview ("Why apps send this") with four plain facts:
  ads, built-in tracking code, the advertising ID (and how to delete it), and that you can
  say no. The page also shows the last 7 days by kind: ads, usage reports, install tracking,
  crash reports, phone maker.

**Two editions**
- full (GitHub Releases, F-Droid): everything, as before. Its APK is now
  `app-full-release.apk` in the Build APK artifact.
- play (for Google Play, whose rules don't allow blocking other apps' ads): the same app
  without ad blocking; the Ads switch, the Ads count and the ad check in the safety score
  are hidden. Built as an app bundle (`unseen-play-bundle`) for Play Console.

**Google Play preparation**
- `docs/privacy-policy.md` (and a Bengali copy): what stays on the phone and what leaves it,
  linked from Settings → About → Privacy policy.
- `docs/play/`: store listing texts (English and Bengali), answers for the VpnService
  declaration, Data safety and permission forms, video scripts, and a publishing checklist.

**License**
- Unseen is now free software under GPL-3.0 (LICENSE). Copyright notice in every source file
  and in About, with a link to the official builds. README lists the signing key's SHA-256
  fingerprint so anyone can check an APK is official.

## 0.6.1 (draft)

**From the 10 Dec report**
- "Scam link in a message" fired three times on Claude app notifications. Notification checks
  read text like `com.bKash.customerapp`, `Unseen-v0.6.1-changed.zip` or
  `mobile.pipe.aria.microsoft.com` as links, and long service addresses counted as a trick.
  Now notifications skip app package and file names written without http:// or www., don't
  count "many parts" alone, and check every link in the message (not only the first).
  The manual link checker is unchanged.
- Named Spotify's ad-measurement pixel (pixel.spotify.com), seen on websites opened in Facebook.

**From the OnePlus report (5 Dec)**
- The OPPO/OnePlus/Realme maker list blocks ColorOS cloud servers (allawnos.com), including the
  ones that deliver app and system updates. Update servers (sau-server, component-ota, ota) now
  always go through so the phone keeps getting security updates; the tracking ones stay blocked.
- allawnos.com is now named "OPPO / OnePlus / Realme (ColorOS cloud)" instead of an unknown server.

**From the 5 Dec report**
- A normal Signal chat was flagged as "someone is asking for your code". Now only OTP, PIN or
  verification-code words count on their own; plain "code" (programming, discount codes) counts
  only when the message also mentions an SMS, phone number, bKash/Nagad or an account. The ask
  ("send me", "বলুন") must also be close to the code word.
- Scam message warnings fired on a Citytouch (City Bank) offer notification. Apps' own
  notifications (banks, telecoms, shops) are full of "bonus" and "congratulations", so now only
  messaging apps (SMS, WhatsApp, Messenger, Signal, Telegram, imo, Viber, email and similar)
  get the full check; for other apps only a scam link triggers a warning.
- Named two more servers: adsmoloco.com (Moloco ads, in Pinterest) and beacon.qq.com
  (Tencent Beacon analytics, in TP-Link Tether).

**From the 4 Dec report**
- Chrome showed "Check your Secure DNS settings" and wouldn't load pages when its own Secure
  DNS was set to a provider: "Stop apps going around Unseen" turned that server away and Chrome
  doesn't fall back. Browsers (Chrome, Brave, Firefox, Edge, Samsung Internet, Opera, Vivaldi,
  DuckDuckGo, Kiwi) now keep their own Secure DNS; other apps are still turned away.
- Encrypted lookups went the plain way more often than over HTTPS (829 vs 706). Most of
  those were probably lookups made during the five-minute rest after a few failures.
  Now: shorter waits (2 s to connect, 2.5 s to read), a third server (Quad9 9.9.9.9), it starts
  with whichever server answered last, rests only after 5 failures in a row and only for one
  minute, and Unseen can handle 16 lookups at once instead of 8.
- The report now tells apart lookups that failed over HTTPS from those sent plain while
  resting, and shows the last error, so the next report says exactly what went wrong.
- Scam message warnings answer in the message's language: a Bengali scam message gets a
  Bengali warning even when the app is in English.
- The report now shows whether Notification access (for scam message warnings) is on.

## 0.6.0 (draft)

Includes 0.4.3 below (not released separately).

**v0.5 — deeper view**
- **Hidden trackers (CNAME cloaking)**: when a harmless-looking address turns out to be
  another name for a tracker or ad server, the app gets a blocked answer. Counted per day in
  the report ("cloakedTrackers"). Settings → Blocking.
- **Last night**: which apps used the internet during your night hours and how much, from
  Android's own counters (needs Usage access), with "Block at night" next to each app.
  On Overview's shortcuts and in Settings → Protection.

**v0.6 — for the people who need it most**
- **Scam message warnings**: with Notification access, Unseen reads new notifications on the
  phone and warns when a message asks for an OTP/PIN, says money was "sent by mistake",
  threatens to block an account, offers prizes or money-first jobs, or carries a scam link.
  Real OTP messages that say "never share" are not flagged. Nothing is stored. Tapping the
  warning opens Check a link with the message. Counted in the safety score.
- **Simple mode for family**: one big protected/not-protected status and four big buttons
  (check a link, is my phone safe, safety tips, send this week's report). No tab bar.
  Leaving it asks for the app lock. Settings → Look and language.

**Not yet: full traffic mode.** Seeing every connection (not only lookups) needs a complete
network stack inside the app. Done badly it can break the internet on the phone, so it waits
until it can be built and tested on real phones.

## 0.4.3 (draft)

- **Encrypted lookups**: the lookups Unseen lets through now go over DNS-over-HTTPS
  (Cloudflare 1.1.1.1, then Google 8.8.8.8), so a mobile operator or Wi-Fi owner can't read
  or change them. If both fail three times in a row, Unseen uses normal DNS for five minutes
  and tries again. On by default; Settings → Blocking. Counted in the safety score.
- **More Bengali**: Settings, the Apps list and each app's page.
- Settings menu rows are larger, each with its own icon.

## 0.4.2 (draft)

Includes everything from the unreleased 0.4.1 below.

**Easier to use**
- Settings is now a short menu of five groups (Blocking, Protection, Safety tools, Look and
  language, Activity and your data); each opens its own page.
- Overview has shortcut chips under the protection pill: Security check, Permissions,
  Stay safe, Data pack.
- Smaller floating tab bar.
- The protection pill moves: a soft light sweeps across it while you're protected, the ghost
  floats and a ring breathes out from it; colours fade between on, paused and off.

**New safety tools**
- **Look-alike money apps**: Security check now lists apps that call themselves bKash, Nagad,
  Rocket or a bank but aren't the official app, and official ones that weren't installed from
  a store. Counts towards the safety score.
- **Stop apps going around Unseen**: lookups of public DNS-over-HTTPS servers (dns.google,
  Cloudflare, Quad9, AdGuard, NextDNS and others) are turned away, so apps fall back to
  normal DNS that Unseen can filter. On by default; Settings → What to block.
- **Permission clean-up**: apps holding camera, microphone, location, contacts, SMS or call
  log, with the ones you haven't opened in 30+ days first (needs Usage access).
- **New app scan**: when an app is installed, Unseen looks inside its code for 31 known
  tracker and ad SDKs and tells you what it found. Each app's page also shows "Built into
  this app".
- **Scan QR** in Check a link: checks the link in a QR code without opening it.
- **Before you install**: share a Play Store link to Unseen to open Exodus Privacy's public
  report of the trackers inside that app.
- Test APKs from Actions → Build APK are now signed with the release key, so they install
  as an update and keep your history and settings.
- Safety score: three new checks (fake money apps, private DNS bypass, forgotten apps with
  permissions).

## 0.4.1 (not released separately)

**From the 3 Dec report**
- Unusual-behaviour alerts fired for Authenticator and Play services on days that were
  normal for them: with only a day or two of history, the average was spread over 7 days
  and came out far too low. Now only days Unseen was running count, and no alert is sent
  until there are at least 3 of them.
- Named three servers that showed as "Ad or tracking server": sstats.adobe.com (Adobe
  Analytics, in Lightroom), cdn.liftoff-creatives.io (Liftoff ads) and zenmxapps.com
  (MX Player's ad and settings server).
- Overview's Today and Safety score cards take the weekly share card's look: a soft violet
  glow from the corner, a faint violet edge and violet labels.
- Big headings and numbers (UNSEEN, SETTINGS, APPS, today's count, safety score, taka saved)
  are now set in Geist Mono Bold instead of round dots, so Unseen has a look of its own.
- Always-on turned on in Android settings now shows in Unseen right away. Before, Unseen only
  checked when protection started, so the safety score kept asking for it.
- More room between the Pause tip and the safety score card on Overview.
- Taka savings under one paisa show as "৳0" instead of "৳0.00".

## 0.4.0 (draft)

**Make my phone safe**
- New screen with a safety score out of 100 and a checklist of 12 checks. "Fix everything
  Unseen can" turns on scam, ad, gambling and phone-maker blocking and starts protection;
  every other item has a Fix button that opens the right place.
- The score is on Overview; the screen is also in Settings → Safety tools.
- "Stay safe": 8 short tips on common scams in Bangladesh.

**Bengali**
- Settings → Language: English or বাংলা. Covers Overview, the safety screen, the tips and
  alerts for now.

**Phone maker packs**
- Xiaomi, OPPO/Realme/OnePlus, Vivo, Samsung and Huawei phones download the matching
  "native tracker" list from hagezi/dns-blocklists (GPL-3.0) with the other lists, and
  block the maker's own usage tracking. On by default, switch in Settings → What to block.

**Night block**
- Settings → Night block: pick hours (12–6 AM, 11 PM–7 AM or 10 PM–6 AM), then choose apps
  on each app's page ("Block at night"). Those apps get no internet during the night.

**Unusual-behaviour alerts**
- A notification, at most once a day per app, when an app tries trackers at least 40 times
  and four times its average day (80 times for an app with no history).

**Fixes from the 30 Nov report**
- "Protected" time was counted too low (362 minutes by 3:51 PM, though protection ran all
  day). While the screen is off Android delays Unseen's once-a-minute tick, so minutes were
  lost. Each tick now counts the real time since the last one. A stretch across midnight is
  split between the two days.
- Requests from Google Play services were credited to "Google Services Framework". Both
  share one Android identity; Unseen now names Play services.

## 0.3.6 (draft)

**Fix**
- Unseen could stop with a crash when a cloned or "dual" app (a second copy of an app,
  kept by Android as another user) was blocked. Android doesn't let other apps ask about
  that copy, so Unseen now credits it to the original app instead.
- Counting a blocked request can no longer stop protection, even if something unexpected
  goes wrong.

**New**
- Light mode. Settings → Appearance: Dark, Light or Same as phone. Unseen still starts dark.
- Floating frosted-glass tab bar: icons only, the open tab sits in a violet circle, and the
  screen blurs softly behind it as you scroll (real blur on Android 12 and newer; a solid
  glass colour on older phones). Uses the Haze library by Chris Banes (Apache-2.0).

**Design polish**
- Text no longer has extra letter spacing or tall gaps between lines.
- Apps and Settings now have dot-matrix titles, like Overview.
- Pause, Resume and Check link buttons have icons; the protection pill's line is shorter
  so it isn't cut off.
- The ring on Today now shows how much of today so far protection was running.
- "1 company kept out" instead of "1 companies".
- Security check lists only apps worth a look; apps with no warning signs are folded into
  one row you can open.

## 0.3.5

**New look**
- Black, grey and white throughout, with violet used only to show that protection is on
  and red only for danger.
- Overview: dot-matrix wordmark and numbers, a large protection pill with Pause and Check
  link next to it, a "Today" card with a ring showing how long protection ran, a light
  "Saved this month" tile and a Security tile that counts apps worth a look.
- Text-only tab bar, mono section labels, outlined A–F grades (grey A–C, red D–F),
  rounder cards, white main buttons.
- Fonts bundled in the app: Inter and Geist Mono (both SIL Open Font License, see
  `licenses/`). Dot lettering is drawn by the app, so it needs no font file.

**Fix**
- Ad servers that are also on the tracker list (Google Ads, DoubleClick) now count as ads.
  Before, "Ads" could stay at 0 while Google Ads was being blocked.

## 0.3.4

Built from four real-world export reports (OnePlus, Nothing, Xiaomi, OPPO).

**Honest numbers**
- Repeats of the same app + blocked server within a minute count once; the raw number
  of attempts is kept in the export report.
- Analytics and crash-report servers found on ad lists now count as trackers, not ads.
- New, careful data-saved estimate: about 20 KB per blocked ad server and 1 KB per other
  request (before: 30 KB per ad, 3 KB per tracker).
- Mobile data and Wi-Fi are counted separately.
- About 40 more company names (Chrome reports, Google ad CDNs, Opera Ads, Start.io,
  TrafficStars, Yandex Metrica, Microsoft Clarity, Pinterest, Sift and others).

**Who made the request**
- Asks Android twice which app made a request (some OPPO phones miss the first time).
- If Android still can't say, the request is shown as "Probably <app>" only when exactly
  one app contacted that server that day; otherwise it stays "Unknown app".

**Phone makers**
- OPPO / OnePlus / Realme (HeyTap) and Xiaomi data collection is blocked and labelled.
- The built-in virus scanner (`shepherd.ff.avast.com`) and Xiaomi's permission manager
  (`authbe.sec.intl.miui.com`) are never blocked.

**Keep protection running**
- Notices when the phone stopped Unseen to save battery, logs it, and sends a notice.
- "Keep Unseen running" guide with steps for each phone brand, a one-tap battery
  exemption, and a button to the brand's auto-start screen.
- Minutes protected per day are recorded.

**New**
- Security check: apps with Accessibility, device admin, notification or keyboard access.
- Link checker: in the app, or share any message to "Check link with Unseen".
- Unseen's own scam list, starting with `fearwin.com` (fake "celebrity crypto casino").
- Block internet for a single app.
- Savings in taka from your mobile data pack's price, on Overview and on the share card.
- Allowing a site now asks first and offers Undo.
- Paused apps that aren't installed show their real name (bKash, Nagad, Rocket).

**Export report**
- Format `unseen-report/2`: attempts, protected minutes, unattributed requests, mobile
  data estimate, domain kind, blocked-internet apps, battery settings and the last time
  the phone stopped Unseen.
