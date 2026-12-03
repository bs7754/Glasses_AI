# RayNeo iO Bluetooth protocol (what we know so far)

Decoded from an Android Bluetooth HCI snoop log of RayNeo's official app talking to the glasses
(firmware "Strix OS 1.0.7.22", device type "RayNeo iO"). Unofficial; may change with firmware.

## Link
- The glasses keep a classic Bluetooth link (audio etc.) **and** a Bluetooth LE link.
- App data goes over BLE GATT:
  - phone → glasses: *Write Without Response* to attribute handle `0x8005`
  - glasses → phone: notifications from handle `0x8002` (enabled via CCCD `0x8003`)
- Messages longer than the ATT MTU are split across several writes/notifications with no extra
  header; reassemble by the frame length below.

## Frame
```
AA 55 | LEN (u16 BE) | SEQ (u16 BE) | 00 | CHANNEL (u8) | BODY ... | CRC (u16 BE)
```
- `LEN` = number of bytes after the first 6 (i.e. from the `00` byte through the CRC).
- `SEQ` = per-direction counter.
- `CRC` = CRC-16/XMODEM (poly 0x1021, init 0, no reflection) over bytes `[4 .. end-2)`
  (SEQ through end of BODY). Verified on several frames.

## Body
Most channels use a small protobuf wrapper around JSON:
```
field 1 (varint) = 1
field 2 (varint) = command id
field 3 (bytes)  = JSON text
field 4 (bytes) / 5, 6 (varint) = optional, seen empty/0
```
Channel `0x06` carries bare JSON (capability exchange). Channel `0x10` is a binary TLV handshake.

## Channels seen
| Ch | Direction | Purpose (inferred) |
|----|-----------|--------------------|
| 0x10 | both | Session handshake: phone sends name/model, then a 256-byte blob that looks cryptographic; glasses reply with name/serial/ack. **Possibly authentication.** |
| 0x06 | both | Capabilities: phone `app.aisubtitle.segment`, `app.muse.main`, `app.navigation.main`, ...; glasses `small.aisubtitle.segment`, `small.assistant.main`, `small.conversationassist.main`, `small.launcher.main`, `small.muse.main`, `small.navigation.main`, `small.recall.main` |
| 0x0F | both | General `{"cmd": ..., "payload": {...}}` commands: `sync_time`, `language_change`, `dashboard_config`, `weather_update`, `sync_ai_settings`, `glass_preview`, `analytics_log`, ... |
| 0x13 | both | Text session, cmd id 11: `{"sid", "state", "text"}`. Likely AI subtitles/captions. Only `state: "idle"` with empty text was captured. |
| 0x17 | glasses → phone | Same `{"sid","state","text"}` shape, cmd id 11 (assistant?). |
| 0x15 | phone → glasses | Notification forwarding settings (cmd 17): `notification`, `callNotification`, `displayTime` (s), `intervalTime`, `filterUID` (list of app package names). |
| 0x0D | both | Voice/recording tasks (cmd 161–168). |
| 0x14, 0x16, 0x0E, 0x20 | both | Lists/sync, calendar/todo, navigation. |

## Still unknown (needs another capture)
- Which `state` values on channel 0x13/0x17 make text appear (e.g. start / update / end).
  Capture while using RayNeo's live captions and its assistant.
- Whether the glasses accept frames from a second app on the same link, or require the
  channel-0x10 handshake per sender.

## How the app shows text today
`NotificationDisplay` posts each reply as an Android notification; RayNeo's app forwards it to
the glasses (notification forwarding must be on, and Glasses AI must not be filtered out).
