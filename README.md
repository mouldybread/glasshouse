<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/glasshouse-logo-dark.svg">
    <img src="docs/images/glasshouse-logo-light.svg" alt="Glasshouse" width="160">
  </picture>
</p>

# Glasshouse: Glassworks, but slimmed

A fork of the amazing [Glassworks](https://github.com/GlassworksHQ/glassworks).

This fork is a heavily reduced version that targets plain Android only. It leaves out the onboarding flow and OAuth. In their place is a simple control panel for setup and settings, and Home Assistant sign-in uses a long-lived access token.

The original app's onboarding didn't work for me because my Home Assistant is multihomed. The original also has a whole slew of features I'll never need. I just want an app that renders Home Assistant dashboards efficiently on my edge devices, so this is it.

It's a minimum viable version at the moment, and rough around the edges.
