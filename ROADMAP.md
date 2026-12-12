# Unseen roadmap

Updated 3 Dec 2026. Every release ships as `(draft)` in CHANGELOG.md, is tested on a phone,
then released by removing `(draft)`.

## v0.4.2 — safety tools (built 3 Dec)
- Look-alike money apps (bKash, Nagad, Rocket, banks) in Security check
- Stop apps going around Unseen (DNS-over-HTTPS servers turned away)
- Permission clean-up (camera, mic, location, contacts, SMS, call log; unused 30+ days first)
- New-app scan for 31 tracker/ad SDKs, plus "Built into this app" on each app's page
- Scan QR in Check a link
- Play Store link → Exodus Privacy tracker report before installing
- Everything held back from 0.4.1: Always-on detection, Geist Mono headings, violet glow
  cards, unusual-alert fix, three newly named servers, small Overview fixes

## v0.4.3 — encrypted lookups (built 3 Dec)
- Encrypted DNS upstream (DNS-over-HTTPS) with fallback to normal DNS if it fails
- Bengali for Settings, Apps and app pages

## v0.5 + v0.6 — built 3 Dec, shipped together as 0.6.0
- Hidden trackers behind a site's own address (CNAME cloaking)
- Last night: which apps used data while you slept, with Block at night
- Scam message warnings from notifications (OTP requests, "sent by mistake", threats, prizes, scam links)
- Simple mode for family

## v0.7.0 — built 10 Dec
- Full traffic mode, experimental and off by default (IPv4; needs testing on real phones)
- "How free apps earn" welcome step and page, with the week by kind
- Two editions: full and play (no ad blocking)
- GPL-3.0 license, copyright notices, official-build fingerprint

## Next
- Full traffic mode: speed check on real phones (IPv6 added 11 Dec), then on by choice for everyone
- Google Play: texts and form answers are ready in docs/play; needs a developer account,
  graphics, two short videos and a closed test

## Later / parked
- Scam-caller warnings (needs a reliable number list first)
- "What your data is worth" in money: only with figures from a public source
