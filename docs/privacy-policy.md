# Unseen privacy policy

*Last updated: 11 December 2026* · [বাংলা](privacy-policy.bn.md)

Unseen is a free, open-source app by Abu Saeed (github.com/Abusaeed-bd) that blocks trackers,
ads and scam sites on Android phones. This policy covers both editions: the full edition from
GitHub Releases and the Play edition from Google Play.

## In short

- Unseen has **no account, no servers of its own, no analytics and no ads**.
- Everything Unseen records about your phone (what was blocked, which app tried, your
  settings) **stays on your phone**. The developer never receives it.
- Nothing is sold or shared with anyone.

## How Unseen works

Unseen uses Android's **VpnService** to set up a local filter on your phone. It is not a VPN
to a remote server: your traffic is not sent to the developer or to any Unseen server.

- **Normal mode:** only DNS lookups (the step where an app asks "what is the address of this
  website?") go through Unseen. If the name is on a block list, Unseen answers "not found";
  otherwise it passes the lookup on.
- **Full traffic mode** (optional, off by default): your apps' connections go through Unseen,
  which makes the same connection itself to the same destination, so it can show which app
  connects where. The content of connections is not stored. Unseen reads only the website
  name at the start of an encrypted connection (TLS server name), to block trackers.

## What leaves your phone, and why

| What | Sent to | When |
|---|---|---|
| DNS lookups that are allowed | Your network's DNS server, or with **Encrypted lookups** on, Cloudflare (1.1.1.1), Google (8.8.8.8) or Quad9 (9.9.9.9) | Whenever an app looks up a name. This is the same lookup your phone makes without Unseen; Unseen only passes it on. |
| Connections in full traffic mode | The same server the app was connecting to | Only when you turn that mode on |
| A request to download updated block lists | GitHub, jsDelivr, GitLab Pages and Cloudflare Pages, which host the public lists | About once a day. No personal data is sent; like any download, the host sees your IP address. |
| The Export report | Whoever you choose to share it with | Only when you tap Export and share it yourself |
| "Trackers before you install" | Your browser opens the public Exodus Privacy report | Only when you tap that link |

## What stays on your phone

- Counts of blocked requests, by app and by server name, for the last days
- Your settings, paused apps, allowed sites and night block times
- In full traffic mode, today's list of connections (in memory only, cleared on restart)
- **Scam message warnings:** if you give Unseen notification access, it reads the text of new
  notifications on your phone to warn about scam messages. The text is checked on the phone
  and is not stored or sent anywhere.
- **Usage access** (optional): used only to show which apps you haven't opened for a long time
  and how much data apps used at night.
- The list of installed apps: used to show which app tried to track you, to find fake banking
  apps, and to check new apps for tracking code.

You can delete all of it by clearing Unseen's storage or uninstalling it.

## Children

Unseen is not directed at children and collects no data from anyone.

## Changes and contact

Changes to this policy are published in this file, with the date at the top. Questions:
open an issue at github.com/Abusaeed-bd/Unseen/issues.
