# Call Blocker (Android)

A small Android app that **rejects unwanted calls before your phone rings**. It can block:

- **numbers starting with a prefix**, such as a whole country code (`+49`) or a range (`+2126…`)
- **specific numbers**
- optionally, **hidden / private numbers**
- **businesses by name** (for example `Epiltech`): their SMS and WhatsApp messages are hidden, and phone numbers written in them are blocked for calls

Most blocking apps let the call ring once and then hang up, so the caller learns your number is active. This app uses Android's built-in [`CallScreeningService`](https://developer.android.com/reference/android/telecom/CallScreeningService). Android asks it about each incoming call *before* ringing, and a matching call is rejected straight away. Your phone stays silent and shows no notification.

Other details:

- Rules are saved as soon as you add or remove them. There's no Save button.
- Specific numbers match on their last 9 digits, so `0522647171` also matches `+212522647171` whatever country code is set.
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
- **Block a business:** type its name under *Blocked businesses* (for example `Epiltech`) and tap **Add**. The first time, tap **Allow notification access** and switch Call Blocker on. See [Blocking a business](#blocking-a-business).
- **Country code:** check that *My country code* shows your SIM's country (`41` for a Swiss SIM, `212` for a Moroccan one). Tap **Set** after changing it.

**Test it:** add a friend's number (or the first digits of it), ask them to call you, and check that your phone stays silent. Then remove it.

## Blocking a business

Some businesses send marketing by call, SMS and WhatsApp, each time from a different number. Add the business name under *Blocked businesses* to handle all three channels:

| Channel | What happens |
|---|---|
| **SMS** (Samsung Messages, Google Messages) | Messages that mention the name, in the sender, text or links, are hidden as soon as they arrive and logged under *Blocked calls* |
| **WhatsApp** | Same: notifications from chats or messages that mention the name are hidden |
| **Calls** | Every phone number written in their messages, or used to send them, is added to *Numbers learned from blocked businesses*. Calls from those numbers are rejected before ringing |

Names are matched ignoring case, accents, spaces and punctuation, so `Epiltech` also catches `EPIL TECH`, `Épiltech` and `tinyurl.com/epiltech-gf`. Names must have at least 3 letters.

**What Android doesn't allow:**

- **The message still arrives.** Only the default SMS app can stop an SMS, and no app can stop a WhatsApp message. Call Blocker removes the **notification**, so you aren't disturbed, but the message stays in the conversation list. Delete or archive that conversation when you like.
- **The notification sound can still start.** Android plays the sound before any app can remove the notification. For SMS from a fixed sender name (like *EpilTech*), also mute that conversation once in your Messages app: open it → ⋮ → *Notifications* off (or *Mute*). For WhatsApp, turn on *Settings → Privacy → Advanced → Block unknown account messages*.
- **Numbers that never appear in a message can't be recognised.** If they call from a brand-new number before texting from it, that first call rings. Add it under *Block specific numbers*.
- Calls from your **contacts** are never blocked. A message from a contact that mentions a blocked business is hidden, but that contact's number isn't learned.

Notification access is needed only for this feature. The app has no internet permission, so message content never leaves the phone.

> Android 13 and newer: for apps installed from an APK, the *Notification access* switch may be greyed out ("Restricted setting"). Open *Settings → Apps → Call Blocker → ⋮ → Allow restricted settings* first.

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
| `src/.../FilterService.java` | `NotificationListenerService`: hides SMS/WhatsApp notifications from blocked businesses and learns their numbers |
| `src/.../MainActivity.java` | The settings screen and role activation |
| `tests/RulesTest.java` | Matching tests, run by `build.sh` |
| `AndroidManifest.xml` | Declares the service with `BIND_SCREENING_SERVICE` |

## License

MIT
