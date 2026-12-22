# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`airplace` is a client-side [Fabric](https://fabricmc.net/) mod for Minecraft: Java Edition that lets the local player place blocks in mid-air.

Related repositories, which may be consulted for verified API usage and kept consistent with this mod where they overlap:

- [urntt/airjump](https://github.com/urntt/airjump) is the model for the hold-a-key trigger.
- [urntt/noclip](https://github.com/urntt/noclip) is the model for the configuration: the configuration modes, the configuration screen, the optional OneConfig integration, the scene defaults and reset rules, the multiplayer modes, and the server list screen. Follow noclip where it differs from nojumpdelay, which these settings originally came from.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- Development started on Minecraft 26.3 with Java 25. `gradle.properties` is the single source of truth for the mod, Minecraft, Fabric Loader, Loom, Fabric API, Mod Menu, OneConfig, and Java versions. `build.gradle`, `fabric.mod.json`, the mixin config, and the CI workflows read them from there; do not restate them elsewhere.
- Follow the latest official Fabric template ([FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod), also available from the [template generator](https://fabricmc.net/develop/template/)): the `net.fabricmc.fabric-loom` Gradle plugin, Mojang's official names with no `mappings` dependency, and `implementation` (not `modImplementation`) for dependencies. Do not use Yarn.
- Pin `loom_version` to a release version instead of the template's `-SNAPSHOT`, so builds are reproducible.
- Target only the latest stable (release) Minecraft version. Updates, fixes, and new features are always developed against it. Snapshots, pre-releases, and release candidates are not supported targets.
- Do not maintain older Minecraft versions and do not set up multi-version builds (no per-version branches, no Stonecutter or other preprocessors). When a new stable version is released, port the mod to it and drop the previous one.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `airplace` |
| Display name | `airplace` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.airplace` |
| Version format | `<SemVer>+<Minecraft version>`, for example `1.0.0+26.3` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+<Minecraft version>` suffix is build metadata naming the Minecraft version the build targets. Version numbers start at `1.0.0`.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly warn that placing blocks in mid-air is not possible in vanilla: servers that run anti-cheat systems may detect it, and using it in multiplayer may get the player kicked or banned. It must state that the mod does not try to bypass any anti-cheat, and that it is disabled in multiplayer until the player enables it: in custom mode through the multiplayer mode on the configuration screen, and in OneConfig mode, where air placement is off until the player turns it on and then applies on every server. On the configuration screen, as in noclip, the multiplayer mode's tooltip and the OneConfig mode's tooltip carry this warning.

### Scope and behavior

- Client-only: `fabric.mod.json` declares `"environment": "client"`. There is no server-side component and no networking of its own.
- The mod only adds air placement. It must not extend the reach of normal interactions, change block breaking, automate placement, or add anything that hides or disguises what the client sends (no packet or rotation spoofing). It does not try to bypass any anti-cheat.
- Only the local player's own interactions are affected.
- Air placement reuses vanilla instead of implementing placement itself. Do not change this approach without the user's explicit approval:
  - The Air Place mode is on while the **Air Place Modifier** key (default `R`) is held, `AirPlaceController` reports the feature active, and the player may build (`Player.mayBuild()`, which rules out spectator and adventure mode). Then the mod casts the same ray vanilla uses for the crosshair (`Entity.pick`, block outline shapes, no fluids) with the placement distance as its length.
  - If the ray hits a block, there is no air target and everything stays vanilla. If it misses, the resulting `BlockHitResult` miss carries the end point in the air, the face pointing back toward the player, and the block containing the end point. That block is the air target.
  - The air target is drawn with vanilla's block outline, and when vanilla starts using an item (`Minecraft.startUseItem`), it receives a regular (non-miss) copy of the air target instead of the crosshair target. Vanilla then handles everything else as if the player had clicked that face: hand order, what the held item does, placement rules, the arm swing, the use cooldown, and the `ServerboundUseItemOnPacket`.
  - One press of the use key never places a second block against the block it has just placed in mid-air. That block is under the crosshair at once, so vanilla would use it for the next repeat of a held key, and Accurate Block Placement, which starts its own item uses whenever the crosshair target changes, does so in the very next frame. Until the key is released, a press that has placed a block in mid-air therefore only goes on at air targets and at vanilla's pace. A new press is not restricted, except on the block just placed while vanilla's use delay (4 ticks) still runs, which is a bouncing mouse button. Presses that have placed nothing in mid-air stay vanilla.
- While the Air Place mode is on, the mouse wheel changes the placement distance by the scroll step per wheel notch instead of switching hotbar slots, and the action bar shows the new distance with two decimals. The distance stays within the configured minimum and maximum and is saved to the configuration file.
- Distance settings: the placement distance is measured from the player's eyes along the view direction. Defaults: distance `3.00`, minimum `0.00`, maximum `4.50`, scroll step `0.10`. All are kept to two decimals. The minimum and maximum accept up to `10.00`, and the scroll step `0.01` to `1.00`; raising the minimum above the maximum raises the maximum, and lowering the maximum below the minimum lowers the minimum. The tooltips of the placement distance and the maximum distance note that vanilla servers reject block placements more than about 5 blocks away (vanilla's limit is the block interaction range plus one block, measured to the nearest point of the block: 5.5 in survival, 6 in creative).
- Configuration mode, shown as the first button of the configuration screen, as in noclip:
  - Disabled: air placement is never active, the mouse wheel stays vanilla, and the toggle key changes nothing and says so on the action bar.
  - Custom: the mod's own settings apply: the toggle state, the distance settings, and the scene rules (the scene defaults, the reset rules, the multiplayer mode, and the server list).
  - OneConfig: the settings registered with OneConfig apply. OneConfig manages the toggle state, the toggle on the mod's card, which is off by default, and the distance settings, with the custom defaults and the same rules (`Distances`). It has no scene rules: once the toggle is on, air placement applies in singleplayer and on every server, and OneConfig's profiles, each with its own values, take the place of server lists. In OneConfig's mod list, the name bar at the bottom of the mod's card switches the toggle and is blue while it is on, and the menu that opens on a right-click on the card offers it as "Enable" and "Disable" (verified with OneConfig 1.10.4 and 1.11.2); the toggle key changes the same toggle, and the card follows it. The mod's own OneConfig page holds the distance sliders, so, unlike airjump's, the "Open in OneConfig" button opens that page. The toggle is a `@MasterToggle`, so OneConfig greys out the sliders on that page while it is off (verified with 1.10.4, 1.11.2, and 1.12.1); this is OneConfig's behavior and is kept. The mod's own screen shows these settings greyed out with the values OneConfig applies, without the defaults, reset and multiplayer sections, next to an "Open in OneConfig" button, and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise; a configuration file from 1.0.0 keeps its settings and has no chosen mode. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- `AirPlaceController` is the single owner of whether air placement is active: the toggle state is on and the current scene (singleplayer or a multiplayer server, determined on join) is allowed. It reads the settings of the configuration mode through suppliers, so the logic game test can give it any settings. Settings without scene rules (OneConfig's) allow every scene and reset nothing.
- The toggle key and the mouse wheel change the settings of the configuration mode: the mod's own in custom mode and OneConfig's in OneConfig mode. In custom mode the toggle state is enabled by default. The toggle key binding is unbound by default. Each toggle shows the new state on the action bar and saves it, so it persists across game restarts. Airplace has a single boolean setting, so unlike noclip it has no `Toggle` enum, and its toggle key keeps its 1.0.0 name `key.airplace.toggle` so existing bindings survive.
- The scene rules in the next four points (`SceneRules`) exist only in custom mode. Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows). Both are on by default.
- Reset rules restore the scene's default when the player joins an allowed scene: "reset on world exit" for every world, and "reset on game exit" for the first allowed world after the game starts. Both are off by default. Resets happen on join so that they use the next scene's default and still work after a crash.
- The multiplayer mode is a hard limit: `DISABLED` (the default) rules out every server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. On a ruled-out server air placement stays off and the toggle key only reports that the mod is disabled there. Joining another player's LAN world or a Realm counts as multiplayer.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- The configuration screen is built from vanilla widgets and opens through Mod Menu, a second key binding, "open settings", which is also unbound by default, and the "Original menu" link on OneConfig's page. Settings are laid out two per row under section headers, and every setting's description is its tooltip.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, the configuration screen, and the OneConfig option titles, uses translation keys. `SettingKeys` holds the settings' keys as compile-time constants, so OneConfig's annotations can use them; OneConfig translates a title, description, or subcategory that is a translation key. Never hard-code display strings.
- Provide translations for `en_us` and `zh_cn`, and keep both complete whenever a translation key is added or changed.

### Dependencies

- Required: Fabric Loader and Fabric API.
- Optional: Mod Menu, declared under `suggests` in `fabric.mod.json`. The mod must load and work normally without it, so Mod Menu classes may only be referenced from the Mod Menu entrypoint.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), approved by the user and declared under `suggests`. The build only compiles against its API (`clientCompileOnly`); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.airplace.compat.oneconfig` package, which OneConfig reaches through its `oneconfig:config` entrypoint, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`.
- The mod's own configuration is hand-written without a config library: a JSON file in the Fabric config directory, serialized with Gson (bundled with Minecraft). Any configuration screen uses vanilla widgets.
- Test-only: OneConfig and its dependencies (Fabric Language Kotlin, PolyCompose), from the Modrinth Maven repository at the Modrinth version ids in `gradle.properties` next to `oneconfig_version`, are loaded into the development client only with `-PoneConfigRuntime=true`. Update the ids together with `oneconfig_version`. The client game tests also compile against OneConfig's `ui` module (`gametestCompileOnly`), so that `OneConfigScreens`, which they only call while OneConfig is installed, can open OneConfig's mod list.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds only `fabric.mod.json` and the icon. All code and client resources live in `src/client`, and the client game tests live in `src/gametest`.
- The icon follows those of noclip, airjump and the user's other mods: the same hair clip, with a figure reaching out to place a block outline floating in mid-air, above a faint ground line under the figure only, in place of their pictogram. Its source is `art/icon.svg`. `src/main/resources/assets/airplace/icon.png` is rendered from it at 512 x 512 pixels with a transparent background (the fabric-client-mod skill's `render-icon.js`); render it again whenever the SVG changes.
- The settings are read through `AirPlaceSettings` (written through `EditableSettings`), which the mod's own `AirPlaceConfig`, OneConfig's `AirPlaceOneConfig`, and the constant `AirPlaceValues` implement. `Distances` is the single home of the distance rules (limits, two decimals, minimum and maximum pushing each other), so both configurations share them; `AirPlaceConfig.effective()` and `editable()` pick the settings of the configuration mode.
- `AirPlacement` holds the air placement logic: whether the Air Place mode is on, finding the air target, the outline, and the mouse wheel. The outline uses Fabric API's `LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION` to replace the `BlockOutlineRenderState` vanilla has just extracted, so vanilla draws it in its own style and under its own rules (for example not while the HUD is hidden).
- OneConfig settings are written through their property in the config tree (`getTree().getProp(...).setAs(...)`), never by assigning the field: OneConfig's card and menus only follow changes made through the property. A property change is not written to OneConfig's file until OneConfig saves for another reason (for example when its screen closes; verified with 1.10.4 and 1.11.2), so `AirPlaceOneConfig` calls `save()` after each change, as every setter of the mod's own configuration saves. The property ids, which are the fields' names and the keys in OneConfig's file, are constants in `OneConfigBridge`. `ModToggles.setEnabled` manages OneConfig's own list of disabled mods and does not reach a `@MasterToggle`.
- Mixins: Fabric API has no events for item use, key presses, or in-game scrolling, so three mixins remain. `MinecraftMixin` finds the air target at the head of `Minecraft.startUseItem` and hands it to every read of `hitResult` in that method (`@ModifyExpressionValue` with a shared local). It also cancels the uses that `AirPlacement.allowsUse` rules out there, not in `handleKeybinds`, because other mods call `startUseItem` themselves. `KeyMappingMixin` sees each press of the use key when `KeyMapping.consumeClick` hands it out, to vanilla or to another mod, which tells a new press from a held key. `MouseHandlerMixin` wraps the `ScrollWheelHandler.getNextScrollWheelSelection` call in `MouseHandler.onScroll`, so it reuses the wheel notches vanilla has already counted, including its sensitivity and discrete scrolling options. Prefer Fabric API events over new mixins. Where a mixin is necessary, prefer the MixinExtras injectors bundled with Fabric Loader (for example `@ModifyExpressionValue` and `@WrapOperation`) over `@Redirect` and `@Overwrite`, to stay compatible with other mods and keep porting work small. The game tests carry test-only mixins of their own in `src/gametest` (`airplace.gametest.mixins.json`), which never ship in the mod.

### Testing

- The client game tests in `src/gametest` start Minecraft and check air placement by reading the placed block on the client and on the server (`GameTestSupport`). They cover the address matching, the distance rules, the configuration defaults, modes and upgrades, and the controller's rules (`AirPlaceLogicGameTest`); the configuration modes and screens (`AirPlaceConfigScreenGameTest`); the default modifier key binding, the air target and its outline, placement with and without the modifier key, the number of blocks one press places (key held, another mod using the item again, a bouncing button), the distance adjustment and its limits, the rejection of placements beyond vanilla's range, a ray blocked by a wall, the toggle key in each configuration mode, and reset on world exit in singleplayer (`AirPlaceClientGameTest`); and each multiplayer mode, and OneConfig mode, on a local dedicated server (`AirPlaceMultiplayerGameTest`). Keep them passing and extend them when behavior changes.
- In OneConfig mode, `AirPlaceClientGameTest` takes a screenshot of OneConfig's mod list after the toggle key turns the toggle on and again after it turns it off, and checks that an area the size of the card's name bar is OneConfig's blue in the first and grey in the second, as airjump does; it also checks that OneConfig's file holds each toggle state and the scrolled distance. The check does not depend on the mod icon, but it does depend on OneConfig's look: if it fails after a OneConfig update, look at the screenshots to tell a changed look from a card that no longer follows the toggle.
- `AirPlaceConfigScreenGameTest` hovers every widget that has a tooltip on the configuration screen, in each configuration mode (and, without OneConfig, with OneConfig mode stored but missing) and in both languages, and checks that the whole tooltip lies inside the 854 x 480 window the tests run in, the smallest the game allows: vanilla places a tooltip above its widget when it does not fit below, and a tall one runs off the top of the screen. A test-only mixin (`GuiGraphicsExtractorMixin`) records where vanilla draws each tooltip, and the check compares its line count with the hovered widget's own tooltip. It keeps screenshots of the mode button's tooltip in each mode and of the distance and multiplayer mode tooltips. Keep the tooltips, in particular the OneConfig mode's, short enough to pass it; English is usually the longest.
- The run directory starts empty, so `AirPlaceConfigScreenGameTest` runs before the tests that join a world to see the configuration without a chosen mode. It leaves custom mode selected, and the world tests select custom mode themselves.
- OneConfig stores its settings in the same config directory as the mod's own `airplace.json` and watches its files, so its config file must keep a different name (`airplace-oneconfig.json`).
- Inactive vanilla buttons show a greyed copy of their label, so tests find buttons by the translation key of their label, not by comparing labels.
- Run the client game tests twice: without extra mods, and with `-PoneConfigRuntime=true`, which also checks OneConfig mode; CI does both. With OneConfig installed, a failing test can leave the game running until the run is stopped, so read the log for the `AssertionError` instead of waiting for the run to end; CI limits each run to 15 minutes.
- The dedicated server needs `eula = true` in the `configureTests` block of `build.gradle`; it accepts the Minecraft EULA only for that local test server. The multiplayer test also starts it with `spawn-protection=0`, because the test places blocks next to the spawn point.
- Headless machines such as CI render with Mesa's lavapipe, a Vulkan driver that runs on the CPU, because Xvfb offers no sRGB-capable OpenGL visuals. Since 26.4, Minecraft's Vulkan backend skips CPU devices unless the system property `renderpearl.vulkan.allowcpudevice` is set, so `build.gradle` sets it for the `clientGameTest` run only. Without a backend the game shows a blocking error dialog, so a headless run then hangs instead of failing.
- After porting to a new Minecraft version, run the client game tests. A successful build does not prove that the mixins still have the intended effect.
- `README.md` describes how to run them, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request: without extra mods, and with OneConfig.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache, because Maven Central rate-limits GitHub's runners. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded, and a release commit reuses the cache of the commit before it.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+26.3`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game tests pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
