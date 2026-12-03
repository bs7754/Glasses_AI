# Glasses AI – notes for Claude

Android app (Kotlin, no AndroidX, UI built in code) for a voice assistant shown on smart glasses.
Owner's hardware: Samsung Galaxy S26 Ultra + RayNeo iO glasses. Owner is not a developer:
explain steps plainly and deliver builds as an install link, not build instructions.

- Build: GitHub Actions `.github/workflows/build.yml` runs `./gradlew assembleDebug` on every push
  to `main` and republishes the APK to the `latest` GitHub release. Check runs with `gh run list`.
- Signing: stable key from repo secrets `SIGNING_KEYSTORE_B64`, `SIGNING_STORE_PASSWORD`,
  `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` so updates install over the old app. Never rotate it
  without telling the owner (they'd have to uninstall first).
- Claude calls: `brain/ClaudeBrain.kt`, Anthropic Java SDK, server-side refusal fallbacks enabled.
- New glasses = new `display/GlassesDisplay` implementation; keep the rest device-agnostic.
- Glasses output today: `NotificationDisplay` (RayNeo app forwards notifications). Direct BLE
  (`RayNeoIoDisplay`) is a stub; protocol notes in `docs/rayneo-io-protocol.md`, log decoder in
  `tools/rayneo_frames.py` (never commit btsnoop logs: they contain personal data).
