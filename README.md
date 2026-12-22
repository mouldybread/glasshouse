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
  
# Glasshouse: Glassworks, but slimmed

</div>

A fork of the amazing [Glassworks](https://github.com/GlassworksHQ/glassworks).

This fork is a heavily reduced version that targets plain Android only. It leaves out the onboarding flow and OAuth. In their place is a simple control panel for setup and settings, and Home Assistant sign-in uses a long-lived access token.

The original app's onboarding didn't work for me because my Home Assistant is multihomed. The original also has a whole slew of features I'll never need. I just want an app that renders Home Assistant dashboards efficiently on my edge devices, so this is it.

It's a minimum viable version at the moment, and rough around the edges.
