[![GitHub stars](https://img.shields.io/github/stars/mouldybread/glasshouse?style=for-the-badge)](https://github.com/mouldybread/glasshouse)
[![GitHub release](https://img.shields.io/github/v/release/mouldybread/glasshouse?style=for-the-badge)](https://github.com/mouldybread/glasshouse/releases)
[![GitHub All Releases](https://img.shields.io/github/downloads/mouldybread/glasshouse/total?style=for-the-badge)](https://github.com/mouldybread/glasshouse/releases)
[![GitHub license](https://img.shields.io/github/license/mouldybread/glasshouse?style=for-the-badge)](https://github.com/mouldybread/glasshouse/blob/main/LICENSE)
[![GitHub issues](https://img.shields.io/github/issues/mouldybread/glasshouse?style=for-the-badge)](https://github.com/mouldybread/glasshouse/issues)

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
