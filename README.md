# Blackout

A local DNS firewall for Android that kills ad, tracker and telemetry domains before they resolve. No account, no analytics, no remote filtering server, no root.

> **The honest version:** Blackout can't magically switch off Bluetooth, revoke another app's permissions, or close its microphone. Android doesn't allow that for a normal app. It *can* stop most ad/tracker domains at the DNS layer automatically, show you which apps still hold sensitive permissions, and take you straight to the system switches for radios and ad settings.

## What it does

- **DNS firewall** — registers a VPN with a single `/32` route to a virtual resolver. Only DNS is captured; your normal traffic never passes through a remote server. Blocked names are answered locally with `0.0.0.0` / `::`.
- **Blocklists** — a built-in seed plus optional community lists (StevenBlack, AdAway, 1Hosts Lite, KADhosts). Lists download only when you tap update and stay in app-private storage.
- **Allowlist** — let a domain (and its subdomains) through when an app misbehaves.
- **Permission audit** — lists installed apps holding microphone, camera, location, contacts, SMS, call-log, body-sensor, activity, phone-state and calendar permissions. Tap through to the system settings page to revoke. Nothing about installed apps leaves the device.
- **One-tap system shortcuts** — Bluetooth, location, Google Ads settings (reset advertising ID), privacy dashboard.
- **Runs itself** — foreground service, reboot receiver, always-on VPN compatible (leave Android's "Block connections without VPN" lockdown off — Blackout only routes DNS).
- **No telemetry** — the app has no analytics SDK, no account, no ads, and stores no browsing history.

## Blocklist CSV

[`blocklist.csv`](blocklist.csv) is the bundled seed list in plain CSV form — one row per domain with its category and source:

```csv
domain,category,source
2mdn.net,Ad exchanges & mobile ad SDKs,blackout-seed
doubleclick.net,Ad exchanges & mobile ad SDKs,blackout-seed
```

Regenerate it after editing `app/src/main/assets/blocklist.txt`:

```bash
python tools/export_csv.py
```

The much larger community lists are not committed; the app downloads them on demand and keeps them in private storage.

## Install

1. Open the **Actions** tab → latest green **Android CI** run → download the `blackout-apk` artifact.
2. Unzip it, then install `blackout-release.apk`.
3. Open the app → **Arm Blackout** → accept Android's VPN consent prompt.

Tagged releases (`v*`) also publish the APKs and SHA-256 checksums on the **Releases** page.

> The release APK is signed with the CI runner's throwaway debug key. That is fine for personal sideloading, but if the key changes between CI runs you may need to uninstall the old copy before installing a new build. Use your own signing key for anything serious.

## Build locally

Requirements: JDK 17, Android SDK 34.

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## How the DNS filtering works

```
app ──DNS query──▶ 10.111.222.2 (virtual resolver, inside the VPN)
                        │
                        ├─ blocked?  → 0.0.0.0 / :: answer, never leaves the phone
                        └─ allowed?  → UDP forward to 1.1.1.1 (fallback 1.0.0.1 / 8.8.8.8)
```

Only `10.111.222.2/32` is routed into the tunnel, so there is no full-tunnel proxy and no remote traffic inspection. The DNS parser lives in [`DnsPacket.kt`](app/src/main/java/io/github/obitoo2005/blackout/vpn/DnsPacket.kt), the service in [`DnsShieldService.kt`](app/src/main/java/io/github/obitoo2005/blackout/vpn/DnsShieldService.kt).

## Known limits

- Android does not allow an ordinary app to toggle Bluetooth, location, or another app's runtime permissions. Blackout gives you shortcuts and an audit instead.
- Apps using their own DNS-over-HTTPS / DNS-over-TLS resolvers, or hardcoded IPs, bypass DNS blocking.
- First-party and CNAME-cloaked tracking can slip past hosts lists.
- YouTube, Instagram and similar apps serve many ads from their own domains, which DNS blocking cannot separate from content.
- Blocking a domain can occasionally break a legitimate app feature. Add the domain to the allowlist.
- This is a DNS firewall, not a packet-level tracker blocker.

## Privacy design

- No account, no cloud sync, no analytics, no crash reporting SDK.
- No browsing history is written to disk. The recent-block log is in-memory and cleared when the service restarts.
- Allowed DNS queries are forwarded to Cloudflare (`1.1.1.1`). Blocked domains are never sent upstream.
- Blocklist URLs are fetched only on demand from GitHub/AdAway.
- Installed-app data used by the audit stays on-device; the manifest's `QUERY_ALL_PACKAGES` permission exists only for that scan.

## Project layout

```
app/src/main/java/io/github/obitoo2005/blackout/
├── MainActivity.kt          # Compose shell + VPN consent flow
├── core/                    # settings, block store, DNS state, permission audit
├── ui/                      # Home, Lists, Audit, Guide, theme
└── vpn/                     # DnsShieldService, DNS wire format, boot receiver
```

## License

MIT. The bundled seed list is a small hand-curated set; downloaded lists keep their upstream licenses.
