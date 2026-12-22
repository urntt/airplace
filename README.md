# airplace

## English

English | [中文](#中文)

A simple client-side Fabric mod for Minecraft: Java Edition that lets you place blocks in mid-air.

Hold the **Air Place Modifier** key and a block outline appears in mid-air in front of you. Press the use key to place the block you are holding there. Scroll the mouse wheel while holding the key to move the outline closer or farther. Only your own interactions are affected.

## Multiplayer warning

**This mod is disabled in multiplayer until you enable it: in custom mode through the multiplayer mode on its configuration screen, and in OneConfig mode, where air placement is off until you turn it on and then applies on every server you join.**

Placing blocks in mid-air is not possible in vanilla Minecraft. Servers that run anti-cheat systems may detect it, which can get you kicked or banned, and using it may break a server's rules. This mod does not try to bypass any anti-cheat. Check each server's rules before enabling it there, and use it in multiplayer at your own risk.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar from this repository's [Releases](https://github.com/urntt/airplace/releases) page. Each release supports a single Minecraft version, shown after the `+` in its version number. For example, `1.0.0+26.3` is for Minecraft 26.3.
3. Put the jar into your `.minecraft/mods` folder.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional. When installed, it opens the mod's configuration screen from its mod list.

[OneConfig](https://modrinth.com/mod/oneconfig) is optional too. When installed, it can manage the mod's settings; see [Configuration modes](#configuration-modes).

## Usage

In custom mode, air placement is enabled by default in singleplayer and disabled on multiplayer servers. In OneConfig mode, it is off until you turn it on in OneConfig.

- Hold **Air Place Modifier** (`R` by default). If nothing is in the way, the block at the placement distance in front of your eyes is outlined like a block under the crosshair. Press the use key (right mouse button by default) to place the block you are holding there.
- The mod does not place blocks itself. It hands the outlined spot to vanilla as if you had clicked one of its faces, the one facing you, so vanilla decides what the held item does, which hand is used, and how the block is oriented.
- One press of the use key does not place a second block against the one it has just placed in mid-air, also with mods that place blocks faster while the key is held, such as Accurate Block Placement. If you keep holding the key and look at another free spot, it goes on placing in mid-air. To place against a block, press the key again.
- If a block is in the way, or the spot at the placement distance holds something a placement would not replace (anything but air, water, lava, or a plant such as short grass), there is no outline in mid-air, and the use key works as usual.
- While you hold **Air Place Modifier**, each notch of the mouse wheel changes the placement distance by the scroll step instead of switching hotbar slots. The action bar shows the new distance with two decimals, for example `Placement Distance: 3.10`. The distance stays between the minimum and maximum distance and is saved, so it persists across game restarts.
- Air placement needs a game mode that allows building, so it does nothing in spectator and adventure mode.

The mod adds three key bindings in **Options → Controls → Key Binds**, in the **airplace** category:

- **Air Place Modifier**, bound to `R` by default, is the key you hold to place blocks in mid-air and to change the distance. Unbinding it turns air placement off.
- **Toggle Air Place**, unbound by default, turns air placement on or off and shows the new state on the action bar. On a server that the multiplayer settings rule out, it only shows that the mod is disabled there.
- **Open airplace Settings**, unbound by default, opens the configuration screen. With Mod Menu installed, you can also open it from the mod list, and with OneConfig installed, from the **Original menu** link on the mod's OneConfig page.

The toggle key and the mouse wheel change the settings of the current configuration mode: the mod's own settings in custom mode, and OneConfig's in OneConfig mode. In disabled mode the toggle key changes nothing and only shows that air placement is disabled in its settings, and the mouse wheel switches hotbar slots as usual.

### Configuration modes

The first button on the configuration screen chooses where the settings come from:

| Mode | Meaning |
| --- | --- |
| Disabled | Air placement is never active, and the toggle key changes nothing. |
| Custom | The settings on the mod's own configuration screen apply. |
| OneConfig | The settings in OneConfig apply: the toggle on the mod's card, which is off by default, turns air placement on and off (in OneConfig's mod list, it is the name bar at the bottom of the mod's card, blue while on, and the card's right-click menu offers **Enable** and **Disable**), and the distance settings below have the same defaults and limits as in custom mode. OneConfig has no defaults, reset rules, or multiplayer settings: once you turn air placement on there, it applies in singleplayer and on every server you join. To use different settings on some servers, use OneConfig profiles. The mod's own screen then shows the values OneConfig applies without letting you change them, and its **Open in OneConfig** button opens the mod's OneConfig page. This mode is only offered when OneConfig is installed. |

Until you choose a mode, OneConfig mode applies when OneConfig is installed, and custom mode otherwise. Your choice is saved, and if you choose OneConfig mode and later remove OneConfig, the custom settings apply until you install it again or choose another mode.

### Placement distance and vanilla servers

The placement distance is measured from your eyes along your view direction. Vanilla servers reject a block placement when the block is farther from your eyes than your block interaction range plus one block, which with default attributes is 5.5 blocks in survival and 6 in creative, measured to the nearest point of the block. Placements more than about 5 blocks away may therefore be rejected: the block appears for a moment and disappears again. The default maximum distance of 4.50 always stays within that limit.

### Settings

The mod's own settings are saved to `config/airplace.json` as soon as you change them. In OneConfig mode, OneConfig saves its settings itself. The configuration screen shows each setting's description as its tooltip; the multiplayer warning is in the tooltips of the multiplayer mode and of the OneConfig mode.

| Setting | Default | Meaning |
| --- | --- | --- |
| Air Place | On (Off in OneConfig) | The current state, the same one the toggle key switches. |
| Minimum Distance | 0.00 | The shortest placement distance the mouse wheel can select, in blocks. |
| Maximum Distance | 4.50 | The longest placement distance the mouse wheel can select, in blocks, up to 10. |
| Scroll Step | 0.10 | How many blocks one notch of the mouse wheel changes the placement distance, from 0.01 to 1.00. |
| Singleplayer Default | On | The state a reset restores in singleplayer worlds, including worlds you open to LAN. |
| Server Default | On | The state a reset restores on servers that the multiplayer mode allows. |
| Reset on World Exit | Off | Every world starts from its default state instead of keeping the last state. |
| Reset on Game Exit | Off | After restarting the game, the first world where the mod is allowed starts from its default state. |
| Multiplayer mode | Disabled | **Disabled**: never active on servers. **Whitelist**: active only on servers in the server list. **Blacklist**: active on all servers except those in the server list. |
| Server List | Empty | The addresses the whitelist and blacklist modes use. |

The last six settings, from Singleplayer Default to Server List, only exist in custom mode.

The placement distance itself, `3.00` at first, is changed with the mouse wheel and saved with the other settings of the current mode; the configuration screen and OneConfig show it as **Placement Distance**. Raising the minimum above the maximum raises the maximum too, and lowering the maximum below the minimum lowers the minimum.

The multiplayer mode is a hard limit: on a server it rules out, air placement stays off whatever the current state is. Joining another player's LAN world or a Realm counts as multiplayer.

Server list entries are compared with the address you connect to, ignoring upper and lower case. An entry without a port, such as `mc.example.com`, matches the server on any port, while an entry with a port, such as `mc.example.com:25566`, matches only that port. The server list screen marks invalid addresses in red and does not save until they are fixed or removed.

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Run the client game tests, which start Minecraft and check air placement in singleplayer and on a local dedicated server, the outline, how many blocks one press places, the distance adjustment and its limits, the key bindings, the configuration modes and screens, that every tooltip fits on the screen, the reset rules, the multiplayer modes, and the saved configuration:

```bash
./gradlew runClientGameTest
```

To run them with OneConfig installed, which also checks OneConfig mode, add `-PoneConfigRuntime=true`:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

The game tests need a display. On a headless Linux machine, run them under Xvfb. Xvfb offers no sRGB-capable OpenGL visuals, so install Mesa's Vulkan driver (`mesa-vulkan-drivers` on Ubuntu), which renders on the CPU. The test run lets the game's Vulkan backend use such a CPU device, which it skips otherwise:

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

The multiplayer tests start a local dedicated server, so the test setup in `build.gradle` accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for that test server.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个让你可以在空中放置方块的客户端模组。

按住**空中放置功能键**，你面前的空中就会出现一个方块轮廓。按下使用键即可把手中的方块放在那里。按住该键时滚动鼠标滚轮，可以把轮廓移近或移远。该模组只对自己的交互有效。

## 多人游戏警告

**该模组在多人游戏下默认禁用，需要手动开启：在自定义模式下，可以通过配置界面中的多人模式开启；在 OneConfig 模式下，空中放置默认关闭，开启后会在加入的每个服务器上生效。**

原版 Minecraft 无法在空中放置方块。运行反作弊系统的服务器可能会检测到它，从而导致你被踢出或封禁，使用它也可能违反服务器规则。此模组不会尝试绕过任何反作弊系统。请在多人游戏使用前查看各服务器的规则，并自行承担使用风险。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/) 和 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 从仓库的[发布页](https://github.com/urntt/airplace/releases)下载模组。每个模组版本都支持一个特定的 Minecraft 版本（模组版本号中加号后面那部分就对应这个版本的模组支持的 Minecraft 版本，比如模组版本 `1.0.0+26.3` 对应 Minecraft 26.3）。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。

可选安装 [Mod Menu](https://modrinth.com/mod/modmenu)。安装后，该模组的配置界面可以从它的模组列表中打开。

同样可选安装 [OneConfig](https://modrinth.com/mod/oneconfig)。安装后，可以通过它管理该模组的设置，详见下方[配置模式](#配置模式)。

## 使用

在自定义模式下，空中放置在单人游戏中默认启用，在多人游戏服务器上默认禁用。在 OneConfig 模式下，它默认关闭，需要在 OneConfig 中手动开启。

- 按住**空中放置功能键**（默认为 `R`）。如果前方没有阻挡，视线前方放置距离处的方块会像准星指向的方块一样显示轮廓。按下使用键（默认为鼠标右键）即可把手中的方块放在那里。
- 该模组本身不会放置方块。它会把显示轮廓的位置交给原版处理，就像你点击了这个位置朝向你的那个面一样，因此手中物品的作用、使用哪只手以及方块的朝向都由原版决定。
- 按一次使用键，不会在刚放到空中的方块上紧接着再放一个。与 Accurate Block Placement（精准方块放置）等会在按住按键时加快放置的模组一起使用时也是如此。按住不放并看向其他空位，可以继续在空中放置；要贴着方块放置，请重新按一次使用键。
- 如果有方块挡住，或者放置距离处有放置时不会被替换的东西（空气、水、熔岩和草等植物以外的任何东西），空中就不会显示轮廓，使用键也会照常工作。
- 按住**空中放置功能键**时，鼠标滚轮每滚一格都会按滚轮步长改变放置距离，而不是切换快捷栏槽位。动作栏会以两位小数显示新的距离，例如 `放置距离：3.10`。距离始终保持在最近距离和最远距离之间，并且会被保存，所以重启游戏后依然保留。
- 空中放置需要允许建造的游戏模式，因此在旁观模式和冒险模式下不起作用。

该模组在**选项 → 按键控制 → 按键绑定**的 **airplace** 分类中添加了三个可绑定项：

- **空中放置功能键**默认绑定为 `R`，按住它即可在空中放置方块或调整距离。取消绑定会关闭空中放置。
- **切换空中放置**默认未绑定，会开启或关闭空中放置并在动作栏中提示新的状态。在被多人游戏设置排除的服务器中使用则只会提示该模组在此已禁用。
- **打开 airplace 设置**默认未绑定，会打开配置界面。若安装了 Mod Menu，可以从模组列表打开配置界面；若安装了 OneConfig，可以从该模组的 OneConfig 界面上的 **Original menu** 链接打开配置界面。

切换快捷键和鼠标滚轮会根据当前配置模式修改对应设置：在自定义模式下会修改模组自己的设置，在 OneConfig 模式下则会修改 OneConfig 中的设置。在禁用模式下，切换快捷键不会修改任何设置，只会提示空中放置已在配置中禁用，鼠标滚轮也会照常切换快捷栏槽位。

### 配置模式

配置界面的第一个按钮用于选择模组设置的来源。

| 模式 | 说明 |
| --- | --- |
| 禁用 | 空中放置永不生效，切换快捷键也不改变任何设置。 |
| 自定义 | 使用模组自身配置界面中的设置。 |
| OneConfig | 使用 OneConfig 中的设置：模组卡片上的开关控制空中放置的开启和关闭，默认关闭（在 OneConfig 的模组列表中，它就是模组卡片底部的名称栏，开启时显示为蓝色；卡片的右键菜单中也有 **Enable** 和 **Disable**）；下面的距离设置的默认值和范围与自定义模式相同。只有安装了 OneConfig 后才能选择此模式。该模式下，模组自身的配置界面会显示 OneConfig 当前生效的值，但不能在这里修改。OneConfig 不提供默认值、恢复默认规则或多人游戏设置：在 OneConfig 中开启空中放置后，它会在单人游戏和加入的所有服务器上生效。如需按服务器区分，请使用 OneConfig profile。**在 OneConfig 中打开**按钮会打开该模组的 OneConfig 页面。 |

在手动选择配置模式之前，如果已经安装了 OneConfig，默认会使用 OneConfig 模式。如果没有安装 OneConfig，则默认使用自定义模式。选择的配置模式会被保存。如果选择了 OneConfig 模式，但随后卸载了 OneConfig，那么模组会暂时使用自定义设置，直到重新安装 OneConfig 或选择其他模式。

### 放置距离与原版服务器

放置距离从你的眼睛沿视线方向计算。如果方块与你眼睛的距离超过你的方块交互距离再加一格，原版服务器就会拒绝这次方块放置；在默认属性下，这个距离在生存模式中是 5.5 格，在创造模式中是 6 格，计算到方块上离你最近的一点。因此，距离超过约 5 格的放置可能会被拒绝：方块会短暂出现，然后再次消失。默认的最远距离 4.50 始终在这个限制之内。

### 设置

模组自身的设置保存在 `config/airplace.json`。每次修改设置时，配置文件都会立即保存。在 OneConfig 模式下，设置由 OneConfig 自行保存。配置界面会以提示框的形式显示每项设置的说明；多人游戏警告位于多人模式和 OneConfig 模式的提示框中。

| 设置 | 默认值 | 说明 |
| --- | --- | --- |
| 空中放置 | 开启（OneConfig 模式下为关闭） | 当前是否可以在空中放置方块，和切换快捷键控制的是同一个设置。 |
| 最近距离 | 0.00 | 鼠标滚轮能调到的最近放置距离，单位为格。 |
| 最远距离 | 4.50 | 鼠标滚轮能调到的最远放置距离，单位为格，最大为 10。 |
| 滚轮步长 | 0.10 | 鼠标滚轮每滚一格改变的放置距离，单位为格，范围为 0.01 到 1.00。 |
| 单人模式默认启用 | 开启 | 需要恢复默认时，单人世界里空中放置恢复成的状态，包括开放至局域网的世界。 |
| 服务器默认启用 | 开启 | 需要恢复默认时，在多人模式允许的服务器上空中放置恢复成的状态。 |
| 退出世界时恢复默认 | 关闭 | 每个世界都从默认状态开始，而不是沿用上次的状态。 |
| 退出游戏时恢复默认 | 关闭 | 重启游戏后，第一个允许生效的世界从默认状态开始。 |
| 多人模式 | 全部禁用 | **全部禁用**：在所有多人服务器上都不允许生效。**白名单**：只在服务器列表中的服务器上允许生效。**黑名单**：在服务器列表以外的服务器上允许生效。 |
| 服务器列表 | 空 | 白名单和黑名单模式使用的服务器地址。 |

最后六项设置（从单人模式默认启用到服务器列表）只存在于自定义模式中。

放置距离本身初始为 `3.00`，通过鼠标滚轮修改，并与当前模式的其他设置一起保存；配置界面和 OneConfig 中显示为**放置距离**。把最近距离调到最远距离以上时，最远距离也会随之提高；把最远距离调到最近距离以下时，最近距离也会随之降低。

多人模式限制是一个强限制。如果当前服务器被多人模式排除，那么无论当前开关状态如何，空中放置都不会生效。加入其他玩家开放的局域网世界或 Realm 也视为多人游戏。

服务器列表中的条目会与实际连接的服务器地址进行比较，不区分大小写。不带端口的条目（例如 `mc.example.com`）会匹配该服务器的所有端口，而带端口的条目（例如 `mc.example.com:25566`）只会匹配指定端口。服务器列表界面会以红色标记无效地址，在修正或删除这些地址之前无法保存。

## 开发

构建模组需要使用 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。

运行会启动 Minecraft 的客户端游戏测试，检查单人游戏和本地专用服务器上的空中放置、轮廓、按一次使用键放置的方块数量、距离调整及其限制、快捷键绑定、配置模式和界面、所有提示框能否完整显示在屏幕上、恢复默认规则、多人模式以及配置文件的保存情况：

```bash
./gradlew runClientGameTest
```

要在安装了 OneConfig 的情况下运行测试，以同时检查 OneConfig 模式，请添加 `-PoneConfigRuntime=true`：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

游戏测试需要图形显示环境。在无图形界面的 Linux 机器上，需要通过 Xvfb 运行测试。由于 Xvfb 不提供支持 sRGB 的 OpenGL 图形配置，因此需要安装 Mesa 的 Vulkan 驱动（Ubuntu 上的软件包为 `mesa-vulkan-drivers`），以使用 CPU 进行渲染。测试运行时会允许游戏的 Vulkan 后端使用这类通常会被跳过的 CPU 设备：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试生成的截图保存在 `build/run/clientGameTest/screenshots/`。

多人游戏测试会启动本地专用服务器，因此 `build.gradle` 中的测试配置会为该测试服务器接受 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

## 许可证

[MIT](LICENSE)
