# Glasses AI

Voice assistant for smart glasses: talk → speech-to-text on the phone → Claude → short reply
sized for a heads-up display.

- **Phone:** Samsung Galaxy S26 Ultra (Android app in this repo)
- **Glasses:** RayNeo iO (display adapter in progress; see below)

## Install on your phone

1. On the phone, open **Releases → latest** in this repo and tap `GlassesAI.apk`.
2. Allow installing from your browser when Android asks.
3. Open **Glasses AI → Settings**, paste your Anthropic API key (from console.anthropic.com), tap **Save**.
4. Tap **Tap to talk** and ask something. Replies show in the green glasses preview.

Every push to `main` builds a new APK automatically (GitHub Actions → *Build APK*).

## How it's built

```
voice/SpeechInput     phone speech recognizer → text
brain/ClaudeBrain     text → Claude (Anthropic Java SDK) → short reply, keeps the conversation
display/HudFormatter  wraps the reply to N columns × M lines, splits into pages
display/GlassesDisplay  one adapter per screen:
    PhonePreviewDisplay   on-phone mock of the HUD (working)
    RayNeoIoDisplay       RayNeo iO over Bluetooth (not built yet)
MainActivity / SettingsActivity   UI
```

To support a new pair of glasses, add a `GlassesDisplay` implementation and list it in
`MainActivity.displays`. Nothing else changes.

## RayNeo iO status

RayNeo hasn't published an SDK for the iO. Plan: capture the Bluetooth traffic between
RayNeo's official app and the glasses (Developer options → *Bluetooth HCI snoop log*, then
*Bug report*), work out how text is sent, and implement `RayNeoIoDisplay`.

## Settings

Model (default `claude-opus-5-5`), effort (default *low* for fast replies), characters per line,
lines per screen, seconds per page, and the assistant's instructions. The API key is stored only
in the app's private storage on the phone.
