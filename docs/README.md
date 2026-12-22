# Glassworks documentation

New to Glassworks? Install the app with the steps in the [generic Android README](../frames/generic-android/README.md), then connect it to Home Assistant from the [Manage page](manage.md).

## User guide

Guides for setting up and using Glassworks every day on any supported panel.

| Guide | What it covers |
|---|---|
| [The Manage page](manage.md) | Managing your panel from a browser at `http://<panel>:8099/`: first-time setup, the access-code sign-in, settings, logs, diagnostics, and managing multiple panels |
| [Clarity performance grades](clarity.md) | What Clarity A+ to E grades mean, what gets tested, and how to read a device's grade |
| [Generic Android app](../frames/generic-android/README.md) | Installing and updating with adb or Obtainium, device owner and uninstalling |
| [Try Vitro](vitro.md) | Choose Vitro (Beta) during setup, check compatibility and report a card that looks wrong |

## Devices

Device-specific setup instructions, hardware details, and supported features live in each device's folder under `frames/`.


## Developers and hardware makers

Architecture, design philosophy, pane and frame development, standalone libraries, security, and project operations.

| Guide | What it covers |
|---|---|
| [Glassworks Principles](principles.md) | Design philosophy, core rules, and what Glassworks deliberately does not build |
| [Pane API & what makes a pane](../pane-api/src/main/java/dev/glassworks/README.md) | Writing a pane plugin and the criteria for new features |
| Writing a frame | Defining a new device (`frame.json` and its 3D model) |
| [Clarity benchmark spec](perf.md) | Full Clarity benchmark specification, scoring rubric, and `tools/perf/run.sh` runner reference |
| [Panel secrets and security](secrets.md) | How credentials and keys are sealed with the Android Keystore, and threat-model boundaries |
| [Text and languages (i18n)](i18n.md) | Glassworks is English only: how text is stored in catalogs, how code asks for it, and the CI check |
| [Running the tests](testing.md) | The unit-test commands, running them with `TZ=UTC` and a UTF-8 locale, and the known failures |
| [Keeping Vitro in step with upstream](vitro-sync.md) | How the Vitro copy is kept identical to upstream `main`, where fork-only changes go, and how to update it |
| [CI workflows](ci.md) | Which CI jobs run for each change, required checks, and adding new jobs |
| [Releasing](releasing.md) | How to build, sign and name a generic app release, plus library and npm publishing |
| [Changelog](../CHANGELOG.md) | User-visible changes in each release |

The Android app internals are documented in [frames/generic-android/README.md](../frames/generic-android/README.md).

## Hardware research

Reverse-engineering notes, hardware bring-up logs, protocol captures, and design studies—including dead ends and dated measurements.


## Images

`img/` stores the screenshots and diagrams used across these guides, including `fel-button.jpg` (also referenced by Kiln—keep its path stable), `kiln/` (web installer screens), and `panel/` (on-device screens).
