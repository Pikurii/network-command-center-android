# Network Command Center Android

[![Download Android APK](https://img.shields.io/badge/Download-Android_APK-16a34a?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Pikurii/network-command-center-android/releases/latest/download/NetworkCommandCenter-android.apk) [![Latest Release](https://img.shields.io/github/v/release/Pikurii/network-command-center-android?style=for-the-badge&label=Release&color=1f2937)](https://github.com/Pikurii/network-command-center-android/releases/latest)

Native Android companion app (Kotlin + Jetpack Compose + Material 3) for [Network Command Center](https://github.com/Pikurii/network-command-center).

Monitor your self-hosted homelab network, receive outage and unknown-device alerts, wake LAN devices via WoL, and block/unblock intruders directly from your phone.

## How It Works (Client-Server Architecture)

This app is a **native mobile client**, not a standalone network scanner. It requires a running instance of the [Network Command Center](https://github.com/Pikurii/network-command-center) server on your home network (Mini PC, Raspberry Pi, Proxmox LXC/VM, NAS, or always-on computer).

```text
[Home Router / ONT / LAN Devices]
               |
               v  (24/7 ping, SLA history, ARP/nmap scan, router/ONT telemetry)
[Network Command Center Server]  <-- Docker / Python + SQLite (port 3020)
               |
               |  REST API over Local LAN HTTP or Remote HTTPS
               +---> Web Dashboard (Browser / PWA)
               +---> Browser Extension Companion
               +---> Android App (this repository)
```

Because the heavy 24/7 monitoring runs on your homelab server:
- Your phone battery is not drained by constant pings or LAN scans.
- Historical SLA (24h / 7d / 30d), pinned devices, speedtest results, and uptime monitors stay synchronized across the web dashboard, browser extension, and Android app.
- You can manage your home LAN (including Wake-on-LAN and router MAC blocking) even while away from home on mobile data.

## Requirements & Prerequisites

### Required
1. **A running [Network Command Center](https://github.com/Pikurii/network-command-center) server** (latest version exposing `/api/config`, `/api/summary`, `/api/devices`, `/api/monitors`, `/api/speedtest/run`, and `/api/diagnose`).
2. **An Android device** running **Android 8.0 (API 26) or newer**.
3. **Network reachability** to your server:
   - On home Wi-Fi: direct Local LAN URL (for example `http://192.168.1.10:3020`).

### Optional (Depending on Features You Want)
- **Remote access outside home Wi-Fi**: Expose your server over HTTPS using a reverse proxy, Cloudflare Tunnel, or a personal VPN (Tailscale / WireGuard), then add that HTTPS address as the **Remote URL** in the app.
- **HTTP Basic Auth**: Only required if you set `DASHBOARD_AUTH_USER` and `DASHBOARD_AUTH_PASS` in your server's `.env`.
- **Router MAC Block / Unblock**: Automatically appears in the app when your server has a router adapter with blacklist support enabled (currently `ROUTER_DRIVER=tenda_ax` in server `.env`). Hidden cleanly when `ROUTER_DRIVER=none`.
- **Live WAN & Fiber ONT Optical Rx cards**: Automatically appear when `ROUTER_DRIVER` and/or `ONT_DRIVER` are enabled on your server.
- **Wake-on-LAN (WoL)**: Requires the target PC/server to be connected via Ethernet and have Wake-on-LAN enabled in its BIOS/UEFI and OS network adapter settings.

## Features

- **Dual-URL Auto-Routing**: Configure both your Local LAN URL (for home Wi-Fi) and an optional Remote HTTPS URL. The app fast-probes your local LAN first (1.8s) and switches automatically to Remote when you leave home, displaying an active `LAN` or `Remote` route badge in the top bar.
- **Overview & Diagnostics**: Multi-layer ping (Router, ONT, Internet), rolling 24h / 7d / 30d SLA, latest download/upload speeds, live WAN throughput, fiber ONT optical Rx power, on-demand speedtest launcher (Cloudflare Edge / Ookla), and 6-point network diagnostics.
- **Devices, Wake-on-LAN & Router Blacklist**: Filter by All Online, Pinned, 5G, 2.4G, LAN, Unknown, or Blocked; search by name/IP/MAC; 1-tap Pin (synced with server and browser extension), 1-tap Wake-on-LAN, 1-tap Trust, and router-level Block / Unblock with confirmation prompts.
- **Custom Uptime Monitors**: Inspect HTTP, ICMP Ping, and TCP Port monitors, and add or remove monitor targets directly from the app.
- **Background Alerts & Homescreen Widget**: Periodic WorkManager checks send native Android notifications on internet outages, packet loss, recovery, and unknown devices, while updating a live 4x2 homescreen widget.
- **Themes & Languages**: Obsidian/Graphite Dark, Light, and System themes with instant Indonesian (`ID`) and English (`EN`) switching.

## Download & Install (APK)

> **Direct Download (Latest APK):** [Download NetworkCommandCenter-android.apk](https://github.com/Pikurii/network-command-center-android/releases/latest/download/NetworkCommandCenter-android.apk)  
> **All Versions & Changelog:** [GitHub Releases](https://github.com/Pikurii/network-command-center-android/releases)

1. Make sure your [Network Command Center](https://github.com/Pikurii/network-command-center) server is already running and reachable at `http://<server-ip>:3020`.
2. Tap the **Download Android APK** button above to download `NetworkCommandCenter-android.apk` directly to your phone.
3. Install the APK on your Android phone (allow installing unknown apps from your browser/file manager if prompted).
4. Open **Network Command**:
   - Enter your **Local LAN URL** (for example `http://192.168.1.10:3020`).
   - Optionally enter your **Remote HTTPS URL** (for example `https://net.example.com`) and HTTP Basic Auth credentials if enabled on your server.
   - Tap **Test Routes**, then tap **Save & Connect**.
5. Optional: Long-press your phone's home screen -> **Widgets** -> add **Network Command** (4x2 live telemetry widget).

## Building from Source

Requires JDK 17 and Android SDK (API 35):

```bash
gradle assembleDebug
```

The installable APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. Pushing a Git tag matching `v*` triggers `.github/workflows/build-apk.yml` to compile and attach the APK to a GitHub Release automatically.

## Related Repositories

- Server & Web Dashboard: [Pikurii/network-command-center](https://github.com/Pikurii/network-command-center)
- Browser Extension Companion: [Pikurii/network-command-center-extension](https://github.com/Pikurii/network-command-center-extension)

## License

MIT License. See [LICENSE](LICENSE).
