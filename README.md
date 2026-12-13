# Hello! This is Seconds in Status Bar for Oppo. ツ

This app displays seconds in the Oppo / ColorOS status bar clock and notification bar. With ColorOS 17 Oppo added the option to display status bar time with hours, minutes and seconds, but limited it by showing the seconds for only five minutes. This app gives the option to show seconds permanently or in a scheduled timeframe. The app was built with Material 3 for Android devices - open, for free, and with no ads. Tested on ColorOS 17.0.1.

> [!NOTE]
> Showing seconds on status bar clock can have a small impact on battery life, though it's usually minimal in everyday use.

Startscreen | Timeframe | Timepicker
:-------------------------:|:-------------------------:|:-------------------------:
<img width="1440" height="3168" alt="opposeconds_screenshot_100_01" src="https://github.com/user-attachments/assets/cc8ff6fb-1fb9-4ef8-b498-6804c0a8c287" /> | <img width="1440" height="3168" alt="opposeconds_screenshot_100_02" src="https://github.com/user-attachments/assets/d4669e83-2cc1-4985-ad22-8d1391308955" /> | <img width="1440" height="3168" alt="opposeconds_screenshot_100_03" src="https://github.com/user-attachments/assets/c05b6c8c-af0b-47a2-9247-45d6ed9caf5e" /> |

## Features

- Toggle seconds on or off anytime
- Automatic timeframe schedule with custom start and end times

## Permissions

- WRITE_SECURE_SETTINGS – Toggles the system clock seconds setting (granted once via ADB)
- FOREGROUND_SERVICE / POST_NOTIFICATIONS – Keeps the timeframe schedule active in the background with a status notification
- SCHEDULE_EXACT_ALARM – Backup wakeup trigger for scheduled start and end times
- RECEIVE_BOOT_COMPLETED – Restores your active schedule automatically after a device reboot

> [!NOTE]
> In case the command `adb shell pm grant com.easyapps.opposeconds android.permission.WRITE_SECURE_SETTINGS` did not work on Oppo device:
>- Change system language to English
>- Go to Developer Options (To unlock Developer Options on Oppo device, go to Settings > About device > Version, and tap Version No. seven times)
>- Enable "Disable system optimisation"
>- Try the command again
>- Possible to disable "Disable system optimisation" and change to default system language back after entering command was successful

## AI Usage

What happens, when someone without any developing skills discovers AI and starts creating apps? This is Seconds in Status Bar for Oppo, a vibe-coding project. Apps created with AI - made for humans.

This app was created with Claude and in Android Studio with Gemini, Antigravity.
