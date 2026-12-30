# Network Command Center Android

Native Android companion app (Kotlin + Jetpack Compose + Material 3) for [Network Command Center](https://github.com/Pikurii/network-command-center).

Monitor your self-hosted homelab network, receive outage and unknown-device alerts, wake LAN devices via WoL, and block/unblock intruders directly from your phone.

## Features

- **Dual-URL Auto-Routing**: Configure both your Local LAN URL (for home Wi-Fi) and an optional Remote HTTPS URL (e.g. Cloudflare Tunnel or reverse proxy). The app fast-probes your local LAN first (1.8s) and switches automatically to Remote when you leave home.
- **Overview & Diagnostics**: Multi-layer ping (Router, ONT, Internet), rolling 24h / 7d / 30d SLA, latest download/upload speeds, live WAN throughput, fiber ONT optical Rx power, on-demand speedtest launcher (Cloudflare Edge / Ookla), and 6-point network diagnostics.
- **Devices, Wake-on-LAN & Router Blacklist**: Filter by All Online, Pinned, 5G, 2.4G, LAN, Unknown, or Blocked; search by name/IP/MAC; 1-tap Pin, 1-tap Wake-on-LAN, 1-tap Trust, and router-level Block / Unblock (when supported by the server's active router adapter).
- **Custom Uptime Monitors**: Inspect HTTP, ICMP Ping, and TCP Port monitors, and add or remove monitor targets directly from the app.
- **Background Alerts & Homescreen Widget**: Periodic WorkManager checks send native Android notifications on internet outages, packet loss, recovery, and unknown devices, while updating a live 4x2 homescreen widget.
- **Themes & Languages**: Obsidian/Graphite Dark, Light, and System themes with instant Indonesian (`ID`) and English (`EN`) switching.

## Download & Install (APK)

1. Open the **Releases** page (or the latest **Actions -> Build Android APK** workflow artifact) and download `NetworkCommandCenter-android.apk`.
2. Install the APK on your Android device (Android 8.0 / API 26 or newer).
3. Open **Network Command**, enter your Local LAN URL (for example `http://192.168.1.10:3020`) and optional Remote HTTPS URL, tap **Test Routes**, then **Save & Connect**.

## Building from Source

Requires JDK 17 and Android SDK (API 35):

```bash
gradle assembleDebug
```

The installable APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Requirements

- A running instance of [Network Command Center](https://github.com/Pikurii/network-command-center).

## License

MIT License. See [LICENSE](LICENSE).
