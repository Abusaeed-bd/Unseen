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

## v0.4.3 — encrypted lookups
- Encrypted DNS upstream (DNS-over-HTTPS) with fallback to normal DNS if it fails
- Bengali for Settings, Apps and app pages

## v0.5 — deeper view
- Full traffic mode (see every connection, not only DNS lookups)
- Hidden trackers behind a site's own address (CNAME cloaking)
- Night data monitor: which apps send data while you sleep, in MB per app

## v0.6 — people who need it most
- SMS and notification scam warnings (fake bKash messages, OTP requests, scam links)
- Family mode: big simple screen, locked settings, weekly report to share with family

## Later / parked
- Scam-caller warnings (needs a reliable number list first)
- Onboarding about how apps earn from data; "what your data is worth" card with sources
