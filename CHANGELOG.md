# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+26.3`.

## [Unreleased]

## [1.1.2+26.4.1] - 2026-12-22

### Changed

- Update to Minecraft 26.4.1.

### Fixed

- Placing a block in mid-air no longer places a second block against it right away. This happened on a single click with [Accurate Block Placement](https://modrinth.com/mod/accurate-block-placement-reborn) installed, and without it when the use key was held for longer than a moment or the mouse button bounced. A press of the use key that has placed a block in mid-air now only goes on placing in mid-air; press the key again to place against a block.

## [1.1.1+26.4] - 2026-12-12

### Changed

- Update to Minecraft 26.4.

## [1.1.0+26.3] - 2026-12-11

### Added

- Add a configuration mode as the first button of the configuration screen. **Disabled** turns air placement off and makes the toggle key change nothing, **Custom** uses the mod's own settings, and **OneConfig** uses the settings in OneConfig.
- Add optional [OneConfig](https://modrinth.com/mod/oneconfig) support. OneConfig manages the mod's toggle on its card, which is off by default, and the placement distance, its limits, and the scroll step. It has no defaults, reset rules, or multiplayer settings: once air placement is turned on there, it applies in singleplayer and on every server, and OneConfig profiles take the place of server lists. In OneConfig mode, the toggle key and the mouse wheel change OneConfig's settings.

### Changed

- Until a configuration mode is chosen, OneConfig mode applies when OneConfig is installed, and custom mode otherwise. Settings from 1.0.0 are kept.
- The configuration screen shows the settings two per row, now including the placement distance, and only lets you change them in custom mode. In the other modes it shows the values that apply.
- New mod icon: a figure placing a block in mid-air, in the style of the author's other mods.
- The notes on the configuration screen moved into tooltips: the multiplayer warning is in the tooltips of the multiplayer mode and of the OneConfig mode, and the note that vanilla servers reject placements more than about 5 blocks away is in the tooltips of the placement distance and the maximum distance.

## [1.0.0+26.3] - 2026-10-02

### Added

- Place blocks in mid-air: while the Air Place Modifier key (`R` by default) is held, the block at the placement distance in front of the player is outlined, and the use key places the held block there. Vanilla handles the placement as if the player had clicked that block's face.
- Change the placement distance with the mouse wheel while the modifier key is held. The action bar shows the new distance with two decimals. The distance starts at 3.00 and stays between a minimum (0.00 by default) and a maximum (4.50 by default), and each wheel notch changes it by the scroll step (0.10 by default).
- Add a configuration screen built from vanilla widgets, with the current state, the distance limits and scroll step, separate defaults for singleplayer worlds and allowed servers, and options to reset to the default on world exit or game exit. It notes that vanilla servers reject block placements more than about 5 blocks away. Settings are saved to `config/airplace.json`.
- Add multiplayer modes (disabled, whitelist, blacklist) and a server list screen for editing the addresses they use. Air placement is disabled on multiplayer servers by default.
- Add "Toggle Air Place" and "Open airplace Settings" key bindings, both unbound by default. The toggle key shows the new state on the action bar.
- Open the configuration screen from Mod Menu, which is optional.
- Add English and Simplified Chinese translations.
