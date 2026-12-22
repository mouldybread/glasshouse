<p align="center">
  <a href="https://github.com/mouldybread/glasshouse"><img alt="GitHub stars" src="https://img.shields.io/github/stars/mouldybread/glasshouse?style=for-the-badge"></a>
  <a href="https://github.com/mouldybread/glasshouse/releases"><img alt="GitHub release" src="https://img.shields.io/github/v/release/mouldybread/glasshouse?style=for-the-badge"></a>
  <a href="https://github.com/mouldybread/glasshouse/releases"><img alt="GitHub All Releases" src="https://img.shields.io/github/downloads/mouldybread/glasshouse/total?style=for-the-badge"></a>
  <a href="https://github.com/mouldybread/glasshouse/blob/main/LICENSE"><img alt="GitHub license" src="https://img.shields.io/github/license/mouldybread/glasshouse?style=for-the-badge"></a>
  <a href="https://github.com/mouldybread/glasshouse/issues"><img alt="GitHub issues" src="https://img.shields.io/github/issues/mouldybread/glasshouse?style=for-the-badge"></a>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/glasshouse-logo-dark.svg">
    <img src="docs/images/glasshouse-logo-light.svg" alt="Glasshouse" width="160">
  </picture>

<div align="center">
  
# Glasshouse

### A fork of the amazing [Glassworks](https://github.com/GlassworksHQ/glassworks)

</div>



This fork is a heavily reduced version that targets plain Android 9+ only. It removes almost all features, with just Dashboard rendering (Gecko or Vitro) and ESPHome remaining. 

I wanted an app that renders Home Assistant dashboards efficiently on my Android edge devices, so this is it. It's a minimum viable version at the moment and rough around the edges.

* Gecko rendering: working well. I haven't tested Vitro so much, but it should work within its own limitations.

* No auto-discovery: Glassworks features HA auto-discovery but as of writing does not handle manual HA hosts very well, and does not have the ability to accept invalid SSL certs. My Home Assistant is multihomed and requires an invalid cert to be trusted. So I have disabled the mDNS discovery and added the ability to accept an invalid cert in Glasshouse.

* You can authenticate against Home Assistant using a Long Lived Access Token instead of oauth. 


## Install

Glasshouse needs Android 9 (API 28) or later.

1. Download the APK for your device from the [latest release](https://github.com/mouldybread/glasshouse/releases/latest):
   - `arm64-v8a` for most current devices (64-bit)
   - `armeabi-v7a` for older 32-bit devices
2. Install it. Either open the APK on the device and allow installs from your browser or file manager, or use `adb`:

   ```
   adb install GlassHouse-<version>-arm64-v8a.apk
   ```
3. Open Glasshouse and enter your Home Assistant URL and a long-lived access token. Create the token in Home Assistant under your profile, in the Security tab. If your server uses a self-signed certificate, turn on **Accept invalid certificate**.

There is no in-app updater. To update, install the newer APK over the old one.

### Verify your download

Releases are signed and carry a GitHub build attestation. To check that an APK was built from this repository:

```
gh attestation verify GlassHouse-<version>-arm64-v8a.apk --repo mouldybread/glasshouse
```

Compare the `.sha256` file next to each APK with `sha256sum <apk>` (`Get-FileHash` on Windows).
