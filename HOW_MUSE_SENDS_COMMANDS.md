# How Muse sends a command to Younes's phone

## The pieces

- **Repo:** `Jonas-bo/muse-phone-control` (branch `main`)
- **Commands file:** `commands.json` in the repo root, served at
  `https://raw.githubusercontent.com/Jonas-bo/muse-phone-control/main/commands.json`
- **App:** `com.younes.muselink` (Muse Link v1). A foreground service polls
  that URL every 15 seconds and executes a command only when
  `secret` equals the secret baked into the app at build time.
- **Shared secret:** generated once, stored ONLY in
  `~/workspace/muse-phone-control/SECRET.txt` on the Muse VM and as the
  GitHub Actions secret `APP_SECRET` in the repo. Never print it in chat,
  never commit it, never put it in any file the user will see.
  Read it with `cat ~/workspace/muse-phone-control/SECRET.txt` when a tool
  call needs it (pass it as a parameter, do not echo it into a reply).

## Sending a command (GitHub API, via the github CLI)

Use the `create_or_update_file` MCP tool through the github CLI
(`/opt/hatch/bin/github call-tool --name create_or_update_file ...`).
It needs the file's current SHA — fetch it first with
`call-read-tool --name get_file_contents` for `commands.json`.

JSON body of `commands.json` (always replace the whole file):

```json
{
  "id": "cmd-YYYYMMDD-HHMMSS",
  "secret": "<value from SECRET.txt>",
  "action": "ring | message | alarm | vibrate | stop",
  "text": "message text, or alarm label",
  "time": "HH:mm (only for alarm, 24h)",
  "created_at": "2026-12-06T18:00:00+01:00"
}
```

- **New `id` every time** — the app ignores a command whose `id` equals the
  last one it executed.
- After updating, the phone picks the command up within ~15 seconds, plus
  GitHub raw CDN cache delay (usually seconds to a few minutes). If it does
  not arrive, update the file again with a fresh `id` (same action).
- To stop a ringing phone: send `action: "stop"`.
- To clear / disarm: write the idle file back:
  `{"id": "none", "secret": "", "action": "none", "text": "", "time": "", "created_at": ""}`

## Notes

- `raw.githubusercontent.com` may cache for a short time; a fresh `id`
  does not help if the CDN serves a stale file — waiting 1–2 minutes and
  re-pushing usually fixes it.
- The secret is visible to anyone who can read `commands.json` while a
  command is live, so keep the repo **private** and rotate the secret
  (rebuild the APK + update `APP_SECRET`) if it ever leaks.
- If the app was rebuilt, the phone must install the new APK (same secret).
