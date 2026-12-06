# Muse Link

<img src="docs/icon.png" alt="Muse Link app icon — a cream fuzzy plush mascot face on a deep green background" width="160">

> **تطبيق يونس الخاص — يربط تيليفونك بـ Muse**
> *(Younes's personal app — it links his phone to Muse.)*

## What is Muse Link?

**Muse Link** is a small personal companion app for **Younes's own phone only**
(Infinix HOT 40i, Android). It lets **Muse** — his personal AI assistant —
reach him on his own phone, even when the phone is silent or the screen is off:

- **🔔 Ring** — play a loud ringtone at full volume, even if the phone is on silent, with vibration.
- **💬 Show a message** — display a full-screen message from Muse.
- **⏰ Set an alarm** — set an exact alarm remotely (e.g. to wake up for Fajr prayer).
- **📳 Vibrate** — vibrate the phone to get his attention.
- **🛑 Stop** — stop a ringing alarm from the app.

It does nothing else. There are no ads, no tracking, and no data collection.

## How remote control works

Muse (in the cloud) and the phone cannot talk to each other directly, so this
repository acts as a shared mailbox:

1. Muse writes a **command** into [`commands.json`](commands.json) in this repo.
2. The app runs a foreground service that checks that file **every 15 seconds**:
   `https://raw.githubusercontent.com/Jonas-bo/muse-phone-control/main/commands.json`
3. A command is executed **only if its `secret` matches the secret baked into
   the app** at build time (from the GitHub Actions secret `APP_SECRET`).
   Without the secret, a command is ignored.

### Command format

```json
{
  "id": "cmd-20261206-001",
  "secret": "<shared secret — never share it>",
  "action": "ring",
  "text": "",
  "time": "",
  "created_at": "2026-12-06T18:00:00+01:00"
}
```

| Action | Does | Fields |
| ------ | ---- | ------ |
| `ring` | Rings loudly at max volume + vibrates | — |
| `message` | Shows a full-screen message | `text` |
| `alarm` | Sets an exact alarm | `time` as `"HH:mm"` (24h) |
| `vibrate` | Vibrates the phone | — |
| `stop` | Stops ringing | — |
| `none` | Does nothing (idle) | — |

## Download

- **Latest release (recommended):** [Muse Link v1.0 — `muse-link-v1.apk`](https://github.com/Jonas-bo/muse-phone-control/releases/tag/v1.0.0)
- Or download the latest build from the **Actions** tab (artifact `muse-link-v1`).

> The app is installed by **sideloading** the APK (it is not on Google Play).
> It is signed with a debug key and is meant for Younes's own phone only.

## Install (on Younes's phone)

1. Download `muse-link-v1.apk` from the [latest release](https://github.com/Jonas-bo/muse-phone-control/releases/tag/v1.0.0) and open it.
2. Allow **"Install unknown apps"** for the browser/files app when asked.
3. Open **Muse Link** and grant the **Notifications** permission.
4. Tap **"تفعيل إذن المنبه الدقيق"** (Enable exact-alarm permission) and allow it.
5. Tap **"تشغيل الخدمة"** (Start service) and keep the service running.
6. To stop Android from killing the service in the background:
   - Disable battery optimisation for Muse Link.
   - Allow autostart, and lock the app in the recent-apps list.

## Permissions the app needs

| Permission | Why |
| ---------- | --- |
| Notifications | To keep the foreground service alive and show messages |
| Exact alarms (`SCHEDULE_EXACT_ALARM`) | To set alarms at a precise time |
| Vibrate | For the vibrate / ring commands |
| Internet | To check `commands.json` for new commands |
| Run at startup | To restart the service after the phone reboots |

## Build it yourself

Pushing to `main` triggers GitHub Actions
([`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)), which
builds the debug APK with JDK 17 + Android SDK and uploads it as the
`muse-link-v1` artifact. The repo must have the Actions secret `APP_SECRET`
set to the shared secret (same value as in `SECRET.txt` kept by Muse — it is
never committed to this repo).

The launcher icon PNGs are stored as base64 text in `icon-b64/` (the GitHub
connector only transfers text files); the workflow decodes them into
`app/src/main/res/mipmap-*/` before building. A local build
(`./build-local.sh`, no Gradle needed) uses the PNGs directly.

## Privacy & limits

- The app only talks to `raw.githubusercontent.com` to fetch `commands.json`.
  It sends nothing anywhere else.
- It works **only on Younes's own phone**, with his permission — it is not a
  general-purpose remote-control tool.
- It **cannot** ring a phone that is fully powered off. It can only ring a
  phone that is on, even if the screen is off or the phone is silent.
- `commands.json` carries the shared secret while a command is live, so
  anyone who can read this public repo could see a live command. The secret
  can be rotated at any time by rebuilding the app with a new `APP_SECRET`.

## Project

- **Package:** `com.younes.muselink` · **Version:** 1.0 · **Min SDK:** 26 · **Target SDK:** 34
- **Language:** Kotlin · **Licence:** for personal use by Younes.
- How Muse sends a command: see [`HOW_MUSE_SENDS_COMMANDS.md`](HOW_MUSE_SENDS_COMMANDS.md).
