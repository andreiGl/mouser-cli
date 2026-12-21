# Mouser CLI

Mouser CLI is a small Java command-line tool that keeps your desktop session active. On macOS, it also prevents sleep and can ping a VPN host to help prevent idle disconnects.

**[Download Mouser CLI 1.0.0](https://github.com/andreiGl/mouser-cli/releases/tag/v1.0.0)**. It needs Java 17 or later and a graphical desktop session.

If you prefer a menu-bar app that does not need Java, use [Mouser for Mac](https://github.com/andreiGl/Mouser).

- [Quick start](#quick-start)
- [Features](#features)
- [Options](#options)
- [Allow native activity on macOS](#allow-native-activity-on-macos)
- [Schedule Slack pauses](#schedule-slack-pauses)
- [Choose a VPN host](#choose-a-vpn-host)
- [Good to know](#good-to-know)
- [Build from source](#build-from-source)
- [Testing](#testing)

## Quick start

1. Download and extract `Mouser-v1.0.0.zip`.
2. Keep `Mouser.jar` and `MouserNativeHelper` in the same directory.
3. Open a terminal in that directory and start Mouser:

   ```bash
   java -jar Mouser.jar
   ```

This command moves the pointer by one pixel every minute. On macOS, it also prevents sleep.

Press `Ctrl+C` to stop Mouser. To stop it automatically, add a time:

```bash
java -jar Mouser.jar 18:00
```

On an Apple Silicon Mac, Mouser can signal activity without moving the pointer. [Grant permission](#allow-native-activity-on-macos) first, then use `--native-activity`:

```bash
java -jar Mouser.jar --native-activity
```

## Features

| Feature | What it does | Works on |
| :--- | :--- | :--- |
| Sleep prevention | Keeps the computer and its display awake. Always on. | macOS |
| Mouse activity | Moves the pointer by one pixel every minute. This is the default. | macOS and other desktops |
| Native activity | Signals user activity every 30 seconds. The pointer does not move. | Apple Silicon Macs |
| Idle threshold | Signals native activity only after you have been idle for a set time. | Apple Silicon Macs |
| Slack pauses | Stops activity during a daily interval, on weekends, or both. | macOS and other desktops |
| VPN ping | Pings a host that you choose, about once a minute. | macOS |

Native activity also stops while the screen is locked. Sleep prevention and VPN pings continue during a lock or a Slack pause.

## Options

| Option | Purpose |
| :--- | :--- |
| `HH:mm` | Stops Mouser after this local time today. |
| `--native-activity` | Uses native activity instead of mouse activity. |
| `--idle-seconds N` | Waits until you have been idle for `N` seconds. Needs `--native-activity`. `N` must be greater than zero. |
| `--slack-off-from HH:mm` | Starts the daily Slack pause. Needs `--slack-off-until`. |
| `--slack-off-until HH:mm` | Ends the daily Slack pause. Needs `--slack-off-from`. |
| `--slack-off-weekends` | Pauses activity all day on Saturday and Sunday. |
| `--vpn-host HOST` | Pings a host name or IPv4 address about once a minute. |

Use 24-hour times with two digits, such as `08:00`. You can put the options and the stop time in any order.

The stop time cannot cross midnight. If the time has already passed today, Mouser exits immediately.

This example uses most of the options:

```bash
java -jar Mouser.jar --native-activity --idle-seconds 120 --vpn-host 10.0.0.1 --slack-off-from 18:00 --slack-off-until 08:00 --slack-off-weekends
```

## Allow native activity on macOS

macOS must allow both `MouserNativeHelper` and your terminal application to post input events. If you use more than one terminal application, grant permission to each one.

**On macOS 27.3 or later:**

1. Open **System Settings > Privacy & Security > System & App Protection Override**.
2. Click `+` and select `MouserNativeHelper` in the directory that contains `Mouser.jar`.
3. Select **Override System Protections**, not **Choose Apps**. Mouser posts input events to the whole system.
4. Click `+` again and add your terminal application, such as **iTerm** or **Terminal**.
5. Select **Override System Protections** for the terminal application too.

**On earlier versions:** Grant Accessibility permission to the helper when macOS asks for it.

Then run this check in the terminal that will start Mouser:

```bash
./MouserNativeHelper check-access
```

If it prints `granted`, you can use `--native-activity`. If it prints `denied`, Mouser stops at startup with the error `Accessibility permission denied`. The error uses that wording on every macOS version.

Mouse activity does not use the helper. macOS can still ask you to grant Accessibility permission to your terminal application or Java.

## Schedule Slack pauses

This example pauses activity from 18:00 until 08:00 the next morning:

```bash
java -jar Mouser.jar --native-activity --slack-off-from 18:00 --slack-off-until 08:00
```

Activity stops at the start time and resumes at the end time. The two times must be different.

You can use `--slack-off-weekends` alone or with a daily pause. If you use both, activity stops when either one applies.

A pause does not stop Mouser. To end the process, use a stop time or press `Ctrl+C`.

## Choose a VPN host

Choose a host that you reach through the VPN and that answers pings. If you do not know one, ask your network administrator.

Enter only the host name or IPv4 address. For example, use `internal.example.com`, not `https://internal.example.com/path`.

A host can answer pings without using the VPN. To see which route your Mac uses, run:

```bash
route -n get internal.example.com
```

Look at the `interface` line. A name that starts with `utun` normally means that the traffic uses the VPN. A name such as `en0` normally means that it does not.

## Good to know

- **Slack:** Mouser signals activity to the operating system. It cannot confirm that Slack shows you as active.
- **VPN:** Pings help only with idle timeouts. They do not prevent fixed session limits, network failures, or disconnects by an administrator.
- **Network policy:** Use VPN pings only when your network policy permits them. Mouser does not change VPN settings or bypass authentication.
- **Power:** Part of the sleep prevention (`caffeinate -s`) works only while the Mac uses AC power.
- **Ping messages:** Mouser logs a ping result only when it differs from the previous one. A failed ping does not stop other features.

## Build from source

You need a JDK, version 17 or later. To build the native helper, you also need the Swift compiler from Xcode Command Line Tools.

Build the JAR from the repository root:

```bash
javac --release 17 -d out src/Mouser.java src/NativeActivity.java src/SlackPause.java
jar cfm Mouser.jar out/MANIFEST.MF -C out Mouser.class -C out NativeActivity.class -C out SlackPause.class
```

Build and sign the native helper for Apple Silicon and macOS 12 or later:

```bash
swiftc -target arm64-apple-macos12.0 native/MouserNativeHelper.swift -o MouserNativeHelper
codesign --sign - --identifier ca.glotov.mouser.nativehelper MouserNativeHelper
```

The signature is ad hoc, so macOS can require you to grant permission again after a rebuild. Keep the helper in the same directory as `Mouser.jar`.

### How it works

- **Sleep prevention** runs `caffeinate -dims`. Mouser stops it on exit, including after `Ctrl+C`.
- **Mouse activity** uses `java.awt.Robot` and alternates between left and right. It stays more than 10 pixels away from screen corners, so it does not trigger hot corners.
- **Native activity** declares user activity to macOS and posts a mouse-moved event with zero movement at the current pointer position. It does not type or record input.
- **VPN ping** runs `ping -c 1 -t 3 <host>`. Mouser stops a ping that takes longer than five seconds.
- **Exit status** is 2 for incorrect options and 1 for other errors.

## Testing

The tests need an Apple Silicon Mac, and the helper must have [permission](#allow-native-activity-on-macos). Run them from the repository root:

```bash
./test/run-tests.sh
```

The script rebuilds `MouserNativeHelper`. To keep the current helper and its permission, skip that step:

```bash
MOUSER_SKIP_NATIVE_BUILD=1 ./test/run-tests.sh
```

The tests cover options, schedules, log messages, and process cleanup. They use a stand-in for the helper when they test activity, so they do not post input events.

## License

Mouser CLI is available under the [MIT License](LICENSE).
