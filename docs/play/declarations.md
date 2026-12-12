# Play Console: declarations and forms (Play edition)

Answers prepared from what the code does on 11 Dec 2026. Re-check them if features change:
Google asks for a new VpnService declaration whenever the way the app uses it changes.

## 1. VpnService declaration

| Question | Answer |
|---|---|
| Is providing a VPN the core functionality? | **No** |
| Which permitted functionality? | **Device security (anti-virus, firewall)** |
| Does your VPN service collect or share data? | **No.** Blocked/allowed counts stay on the device. Allowed DNS lookups are passed to the network's DNS or, if the user turns on Encrypted lookups, to Cloudflare, Google or Quad9, exactly as the phone would look them up itself. See the decision note below. |
| Does it redirect or manipulate other apps' traffic for monetization? | **No.** No ads, no monetization. The Play edition does not block other apps' ads at all. |

Encryption requirement ("encrypt data sent to the tunnel endpoint"): the tunnel ends on the
device itself; nothing is sent to a remote tunnel endpoint.

**Decision for you before submitting:** Play's Data safety rules count data as "collected" when
it leaves the device. Allowed DNS lookups leave the device (they would without Unseen too).
The answer above treats Unseen as passing on the phone's own lookups, like Android's Private
DNS. If you want to be extra careful, answer "Yes" to collection and select **Web browsing**,
"processed ephemerally, not stored, not shared, required for the app to work". The privacy
policy already describes this either way.

### Video 1: the app in use (≤ 90 s)

1. Open Unseen (fresh install of the Play build).
2. Welcome screen → Next → "How free apps earn" → Get started.
3. Tap Turn on → Android's connection request → OK. The key icon appears.
4. Open a news app or Chrome for a few seconds, come back: Overview shows trackers blocked
   and which app tried.
5. Open one app's page: the servers it tried to reach.
Captions: "Unseen filters DNS on the phone to block trackers. Nothing is sent to a server."

### Video 2: prominent disclosure (≤ 90 s)

Only needed if you answer "Yes" to collection. Show the welcome screen with the points about
what Unseen does and that nothing leaves the phone, then tapping Get started, then the
Android permission dialog, then declining it and how to bring it back (Turn on again).
If you choose "Yes", ask me to add a separate consent screen for it first: Google wants a
disclosure on its own screen with an explicit accept button, not mixed with other text.

## 2. Data safety form

- Does your app collect or share any of the required user data types? **No** (see the
  decision note above).
- Is all user data encrypted in transit? Not applicable when nothing is collected.
- Do you provide a way for users to request deletion? Not applicable; data is only on the
  device (clearing storage or uninstalling deletes it).

## 3. Other declarations you will likely be asked for

| Item in the manifest | Why Unseen needs it | Play form |
|---|---|---|
| `FOREGROUND_SERVICE_SPECIAL_USE` | The filter must keep running | Foreground service declaration: describe "on-device content filter that must run continuously to block trackers"; a short video of protection staying on |
| `QUERY_ALL_PACKAGES` | Show which app tried to track, find fake banking apps, scan new apps | Permission declaration: "Device security / anti-malware" is an allowed use |
| `PACKAGE_USAGE_STATS` | Optional: unused apps and night data | Granted by the user in Settings; explain in the listing |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Android stops the filter otherwise | Play restricts this permission; if it's refused, the app can keep the in-app instructions instead of the direct request |
| Notification listener (scam warnings) | Reads notifications on the device to warn about scams | No separate form, but the listing and the in-app screen already explain it |

Google's forms change; check the current wording in Play Console. Policy page:
https://support.google.com/googleplay/android-developer/answer/12564964
