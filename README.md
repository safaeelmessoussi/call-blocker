# Call Blocker (Android)

A small Android app that **rejects unwanted calls before your phone rings**. It can block:

- **numbers starting with a prefix**, such as a whole country code (`+49`) or a range (`+2126…`)
- **specific numbers**
- optionally, **hidden / private numbers**

Most blocking apps let the call ring once and then hang up, so the caller learns your number is active. This app uses Android's built-in [`CallScreeningService`](https://developer.android.com/reference/android/telecom/CallScreeningService). Android asks it about each incoming call *before* ringing, and a matching call is rejected straight away. Your phone stays silent and shows no notification.

Other details:

- Rules are saved as soon as you add or remove them. There's no Save button.
- Numbers are normalised, so `+49…`, `0049…` and `+49 151-…` all match. Numbers typed without a country code use **your country code**. The app detects it from the SIM, and you can change it. For example, with `+41` set, `079 123 45 67` is stored as `+41791234567`.
- Works on **any SIM in the phone**, including a Swiss SIM, a Moroccan SIM, or both in a dual-SIM phone.
- The app keeps a list of blocked calls (time, number, which rule matched).
- You can choose whether blocked calls also appear in the phone's call log.
- No internet permission, no ads, no tracking. About 35 KB.

Requires **Android 10 or newer**. Built and used on a Samsung Galaxy S10 (Android 12).

## Install

1. Download `CallBlocker.apk` from the [latest release](../../releases/latest) and open it on your phone.
2. Allow **Install unknown apps** when asked. If Play Protect warns you, tap **Install anyway** (the app isn't on the Play Store).
3. Open **Call Blocker** and tap **Activate blocking**. Choose the app as your **Caller ID & spam app**.
   - Or go to *Settings → Apps → Default apps → Caller ID & spam app*.
4. The status box turns green when it's active.
5. Uninstall or turn off any other call-blocking app so the two don't conflict.

Updating from an older version: install the new APK over the old one. Your rules are kept.

## Use

- **Block a prefix:** type it under *Block numbers starting with* (for example `+49`) and tap **Add**.
- **Block a number:** type it under *Block specific numbers* and tap **Add**.
- **Unblock:** tap **Remove** next to the entry.
- **Pause everything:** untick **Blocking on**.
- **Country code:** check that *My country code* shows your SIM's country (`41` for a Swiss SIM, `212` for a Moroccan one). Tap **Set** after changing it.

**Test it:** add a friend's number (or the first digits of it), ask them to call you, and check that your phone stays silent. Then remove it.

## Make your number look inactive to blocked callers

Your phone rejects the call, and your **mobile operator** decides what the caller hears next. It's the same as when you decline a call:

| Operator setup | What the caller gets |
|---|---|
| Voicemail / call forwarding on (default) | Your voicemail greeting |
| Voicemail / call forwarding off | The operator's *"number not available"* message |

To get the second result, turn off voicemail and call forwarding by dialling this code like a normal call:

| Code | Effect |
|---|---|
| `##002#` | Cancels **all** call forwarding, including voicemail (works on every GSM operator) |
| `##67#` | Cancels only "forward when busy". Rejected calls go through this one |
| `*#67#` | Checks whether "forward when busy" is still on |

Dial the code with the SIM that receives the unwanted calls. On a dual-SIM phone the dialler asks which SIM to use.

**Migros Mobile / M-Budget Mobile (Switzerland, COMBOX):**
- Dial `##002#`. This is the standard GSM code and works on Migros' network.
- Or turn it off online: log in at [mobile.migros.ch](https://mobile.migros.ch/de/hilfe/mobile-abo-combox) → *Mein Konto* → *Dienste verwalten* → *Anrufe, Umleitungen und COMBOX* → turn COMBOX and call forwarding off.
- Customer service: 0800 15 17 28.
- When you're abroad, turning COMBOX off also avoids roaming charges for forwarded calls.

**inwi / win by inwi (Morocco):** `##002#` turns off the inwi voicemail. To turn it back on later, dial `**67*123#` for "busy", or `**61*123#` / `**62*123#` for "no answer" / "unreachable".

On a Samsung you can check the result under *Phone app → ⋮ → Settings → Supplementary services → Call forwarding* (pick the SIM).

> An app can't make a phone number look nonexistent. The network already knows your phone is reachable before the app sees the call. Rejecting before it rings, with no voicemail behind it, is as close as you can get from the phone.

## Limitations

- **Contacts are never blocked.** Android only sends calls from numbers that aren't in your contacts to a non-dialer screening app.
- Only one app can hold the *Caller ID & spam* role at a time.
- Blocking a whole country code also blocks real calls from that country.
- Local numbers (starting with a single `0`) use the country code set in the app. On a dual-SIM phone there's one setting for both SIMs, so set the country whose local numbers you type most. Numbers with `+` or `00` always work.

## Build from source

The project builds without Gradle or Android Studio, using the Ubuntu-packaged Android tools:

```bash
sudo apt install aapt dalvik-exchange apksigner zipalign android-sdk-platform-23 openjdk-21-jdk
bash build.sh        # runs the rule tests, then writes build/CallBlocker.apk
```

**Signing key:** `build.sh` signs with `release.keystore`. That file is **git-ignored and must stay private**. Android only installs an update if it's signed with the same key as the installed app. If `release.keystore` is missing, the script creates a new one, and you'll have to uninstall the old app before installing the new build.

The API 23 SDK doesn't include the newer screening APIs, so small compile-only stubs live in `stubs/`. They aren't packaged into the APK, because the phone provides the real classes.

### Code layout

| File | Purpose |
|---|---|
| `src/.../BlockerService.java` | The `CallScreeningService`: checks each incoming call and rejects matches |
| `src/.../Rules.java` | Number normalisation and matching (pure Java) |
| `src/.../Store.java` | Rules, settings and blocked-call log (SharedPreferences, saved instantly) |
| `src/.../MainActivity.java` | The settings screen and role activation |
| `tests/RulesTest.java` | Matching tests, run by `build.sh` |
| `AndroidManifest.xml` | Declares the service with `BIND_SCREENING_SERVICE` |

## License

MIT
