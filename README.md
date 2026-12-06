# Muse Link — muse-phone-control

**Muse Link** is a small personal companion app for **Younes's own phone only**
(Infinix HOT 40i, Android). It lets Muse — his personal AI assistant — reach him
on his own phone: ring, show a message, set an alarm, vibrate.

> هذا التطبيق خاص بهاتف يونس فقط. يتيح لـ Muse الوصول إليه على هاتفه:
> رنين، رسالة على الشاشة، ضبط منبه، اهتزاز.

## How it works / كيف يعمل

- The app runs a foreground service that polls `commands.json` in this repo
  every 15 seconds:
  `https://raw.githubusercontent.com/Jonas-bo/muse-phone-control/main/commands.json`
- A command is executed **only if its `secret` matches the secret baked into
  the app** at build time (from the GitHub Actions secret `APP_SECRET`).
- Commands: `ring` | `message` | `alarm` | `vibrate` | `stop`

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

- `alarm` uses `"time": "HH:mm"` (24h). `message` uses `"text"`.

## Build

Pushing to `main` triggers GitHub Actions (`.github/workflows/build-apk.yml`),
which builds the debug APK with JDK 17 + Android SDK and uploads it as the
`muse-link-v1` artifact. The repo must have the Actions secret `APP_SECRET`
set to the shared secret (same value as in `SECRET.txt` kept by Muse — it is
never committed to this repo).

The launcher icon PNGs are stored as base64 text in `icon-b64/` (the GitHub
connector only transfers text files); the workflow decodes them into
`app/src/main/res/mipmap-*/` before building. A local build
(`./build-local.sh`, no Gradle needed) uses the PNGs directly.

## Install (on Younes's phone)

1. Download the APK from the workflow artifact (`muse-link-v1`).
2. Allow "Install unknown apps" for the browser/files app when asked.
3. Open **Muse Link**, grant **Notifications** permission, tap
   "تفعيل إذن المنبه الدقيق" and allow exact alarms.
4. Tap "تشغيل الخدمة" and keep the app running (disable battery
   optimization for it if Android stops it).

## Privacy

- The app talks only to `raw.githubusercontent.com` to fetch `commands.json`.
- It sends nothing anywhere else. No ads, no tracking, no data collection.
- Keep this repo **private** if possible: `commands.json` carries the shared
  secret, so anyone who can read the repo could send commands to the phone.
