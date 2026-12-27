# Life OS

A personal organiser for Android with one job: nothing gets forgotten, and money keeps its own record.

- **Home** shows the money left this month and what needs doing, each with one tap to settle it.
- **Calendar**, **Tasks** and **Money** have their own tabs. Everything else is a plain list under **More**.

Prepared by Tayyab Shoukat.

Needs Android 9 or later.

## Install

1. Open **Actions**, choose the latest green **Android** run, and download **Life-OS**.
2. Unzip it on the phone and open `Life-OS.apk`. Allow installing from this source if asked.
3. In the app open **More > Settings** and turn on alarms, bank SMS, phone calendar and fingerprint lock.

A newer APK installs over the old one and keeps the data.

If Android refuses the SMS permission, open **App info > three dots > Allow restricted settings**, then try again.

## How it is built

| Part | Where |
| --- | --- |
| Screens and logic | `app/src/main/assets/www/app.js` |
| Layout and colours | `app/src/main/assets/www/app.css` |
| Phone features the page can call | `Bridge.kt`, `MainActivity.kt` |
| Encrypted storage | `Store.kt` |
| Reminders | `Alarms.kt` |
| Home screen widget | `BriefWidget.kt` |

`index.html` also opens in a desktop browser, where it keeps its data in the browser.

## Privacy

The app has no internet permission. Data is encrypted with a key kept in the phone's secure hardware store. Bank messages are read on the phone. Only the amount, shop and date of a payment are saved, never the message, and each one can be edited or deleted. Backups are made by hand from **More > Backup**, and a backup file is plain text, so keep it somewhere safe.

## Signing

`signing/sideload.jks` is a shared key for installing the APK directly, so updates keep working. It is not secret. Create a private key before publishing on the Play Store, which also limits apps that read SMS.
