# Publishing the Play edition: checklist

1. **Developer account** in Play Console (one-time fee, identity check).
2. **Testing requirement:** new personal accounts must run a closed test with a minimum number
   of testers for a set number of days before production. Check the current numbers in
   Play Console and line up testers early (different phone makers help).
3. **App bundle:** from a green Build APK run, download the `unseen-play-bundle` artifact
   (`app-play-release.aab`). Use Play App Signing; keep `unseen-release.jks` as the upload
   key, safe and backed up. Never upload the key itself anywhere.
4. **Store listing:** texts and graphics from `store-listing.md`.
5. **Privacy policy URL:** `docs/privacy-policy.md` on GitHub (already linked inside the app,
   Settings → About).
6. **App content:** VpnService declaration, Data safety, foreground service, permissions,
   target audience (adults), ads ("No ads"), content rating questionnaire, from
   `declarations.md`.
7. **Videos:** record the two short screen recordings described in `declarations.md` and
   upload them as unlisted YouTube videos.
8. **Closed test → production** once the testing period is done and no policy issues come up.

The full edition stays on GitHub Releases (and later F-Droid) with ad blocking.
