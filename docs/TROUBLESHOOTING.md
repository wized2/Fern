# Troubleshooting

## Per-app CPU / RAM is empty on Active apps
Per-app numbers need elevated access. Turn on **Advanced mode** in Settings, then grant Fern in [Shizuku](https://shizuku.rikka.app/) (or allow root). Without it Android only shows Fern what a normal app may see.

## Shizuku says Fern is not authorised
Open Shizuku, make sure it is running (restart it after a reboot unless you use root or wireless debugging auto-start), then open Fern and grant the permission again.

## The overlay does not appear
The overlay needs the "Display over other apps" permission. Enable it for Fern in system settings, then switch the overlay on again in Fern.

## A widget shows "Open Fern" or old numbers
Widgets only refresh about every 30 minutes on their own. Tap the widget to refresh it now. If it still says "Open Fern", open the app once so Android lets it read the values, then tap again.

## The widget looks stretched or cut off
Resize it: Fern redraws widgets at their real size. Wide and short gives a pill, taller or squarer gives a tile. Overview shows one to three rows depending on its height.

## Installed apps is missing an app
Installed apps lists every app Android reports to Fern (the `QUERY_ALL_PACKAGES` permission). Apps in a work profile or a second user may not be visible to apps outside that profile.

## A sensor or camera detail says "n/a"
Fern only shows what the phone reports. Many devices leave out sensor power, camera sensor size or ISO ranges. Nothing needs a permission, so there is nothing to grant.

## Changing the language changes only some text
The language setting changes the text Fern has translated so far: navigation, Home labels, widgets and the Language card. Other screens are still in English. Translations are welcome: copy `res/strings.xml` from `values/` to `values-<code>/` and see the issue about translating the new screens.

## Readings stop when the screen is off
Some vendors stop background work aggressively. Set Fern's battery usage to "Unrestricted" (wording varies by device) if you want continuous history.

## CPU shows a different value than another monitor
Fern samples the whole device from kernel counters over a short window. Other apps may use a different interval or exclude some cores, so small differences are normal.

## Exported CSV opens in one column
Fern writes comma-separated values with dot decimals. In your spreadsheet, choose "Comma" as the separator when importing.

## Still stuck?
Open an issue with your device model, Android version, and whether Advanced mode is on: https://github.com/wized2/Fern/issues/new/choose
