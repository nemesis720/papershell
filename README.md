# PaperShell

<p><img src="docs/icon.svg" width="96" alt="PaperShell icon: a folded paper tortoise with a keyhole in its shell"></p>

An app lock for Android 8 and later. No ads, no internet access, no permissions, no libraries.

## How it works

Android's accessibility service tells PaperShell which app has just opened. If you chose to lock that app, PaperShell covers it until you pass your phone's own lock or a separate PIN. PaperShell has not asked to read what is on the screen, and it saves only your list of locked apps, your two choices and a salted hash of the PIN.

The accessibility switch isn't a manifest permission, but it is special access that you must turn on. An app lock can't see other apps opening without this or something similar.

## Limits

- It keeps out people who borrow an unlocked phone. It isn't encryption, and it can't stop someone who can use safe mode or a computer with USB debugging.
- Lock Settings too, or PaperShell can be switched off or removed from there. If Play Store is not locked, PaperShell can be uninstalled from it.
- Notifications and the recent apps screen can still show a locked app's content. The app may also flash for a moment before the lock appears.
- Split screen is not specially handled.
- If you lock the phone or clock app, answering a call or stopping an alarm may need an unlock.
- Some banking apps refuse to run while an accessibility service is on.
- Force stopping PaperShell switches it off, and so do some phones' battery savers.

- Leave PaperShell's accessibility shortcut off. The volume keys or accessibility button could switch PaperShell off.
- Another app with accessibility access can read the PIN as you type it. Fingerprint unlock avoids that.
- On Xiaomi phones, lock the Security app too.

## Changes

**0.4**

- New name and icon: Latch is now PaperShell. It installs over Latch and keeps your locked apps and PIN

**0.3** (second review)

- An unlock that finishes after the screen goes off is refused.
- Each unlock attempt belongs to one app, so its answer can't open another.
- Keyboard apps lock as soon as you choose them. Typing with one doesn't trigger the lock.
- Opening a just installed app counts as leaving a locked one.
- Removing an app from the list and adding it again starts it locked.
- Saving a PIN no longer runs on the main thread, and its window can't be captured.
- Open windows in PaperShell's list close when you leave it.

**0.2** (security check)

- Fixed: after 5 wrong PINs, a restart could make the wait last as long as the phone had been on before.
- A PIN try is counted before it is checked, and only one check runs at a time.
- The PIN screen can't be captured or recorded.
- A Settings page about credentials no longer skips the lock.
- Other apps can't join PaperShell's screens on Android 10 and older.
- PaperShell warns about its accessibility shortcut and an unlocked Play Store.

## Forgotten PIN

Uninstall PaperShell. If Settings is locked, restart the phone in safe mode first.

## Build

`KEYSTORE=your.jks KEYSTORE_PASSWORD=... ./build.sh`

The script runs the tests, then fails if any permission or network code is present. To check the APK yourself: `aapt dump permissions latch.apk`.

## Acknowledgement

The developer acknowledges the usage of Claude code for coding assistance.

Licensed under GPL-3.0.
