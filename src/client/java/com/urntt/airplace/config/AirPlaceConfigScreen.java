package com.urntt.airplace.config;

import com.urntt.airplace.AirPlaceClient;
import com.urntt.airplace.AirPlacement;
import com.urntt.airplace.compat.OneConfigBridge;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The configuration screen, built from vanilla widgets. The mode button comes first. The settings below it can only
 * be edited in custom mode; otherwise they are greyed out and show the values that currently apply. OneConfig mode
 * has no defaults, reset rules, or multiplayer rules, so their sections are left out there.
 */
public final class AirPlaceConfigScreen extends OptionsSubScreen {
	private static final Component MULTIPLAYER_WARNING = Component.translatable(SettingKeys.MULTIPLAYER_WARNING);

	private final AirPlaceConfig config = AirPlaceClient.config();
	private @Nullable OptionInstance<Integer> minDistanceOption;
	private @Nullable OptionInstance<Integer> maxDistanceOption;

	public AirPlaceConfigScreen(final @Nullable Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(SettingKeys.TITLE));
	}

	/** Shows the screen on top of whatever screen is open. */
	public static void open(final Minecraft minecraft) {
		minecraft.gui.setScreen(new AirPlaceConfigScreen(minecraft.gui.screen()));
	}

	@Override
	protected void addOptions() {
		if (this.list == null) {
			return;
		}
		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		AirPlaceSettings shown = this.config.effective();

		this.list.addBig(this.createModeButton(mode));
		if (mode == ConfigMode.ONECONFIG) {
			this.list.addBig(Button.builder(Component.translatable(SettingKeys.OPEN_ONECONFIG),
					button -> OneConfigBridge.openOneConfig()).build());
		}

		this.list.addHeader(Component.translatable(SettingKeys.SECTION_CURRENT));
		this.list.addBig(toggle(SettingKeys.ENABLED, shown.isEnabled(), editable, this.config::setEnabled));

		this.addDistances(shown.distances(), editable);

		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(rules, editable);
		}
	}

	/**
	 * Adds the distance sliders. Changing the minimum or maximum distance can move the other one, so both are kept in
	 * sync with the configuration.
	 */
	private void addDistances(final Distances distances, final boolean editable) {
		if (this.list == null) {
			return;
		}
		OptionInstance<Integer> distance = distance(SettingKeys.DISTANCE, 0, Distances.DISTANCE_LIMIT,
				distances.distance(), value -> this.config.updateDistances(d -> d.withDistance(value)));
		OptionInstance<Integer> scrollStep = distance(SettingKeys.SCROLL_STEP, Distances.MIN_SCROLL_STEP,
				Distances.MAX_SCROLL_STEP, distances.scrollStep(),
				value -> this.config.updateDistances(d -> d.withScrollStep(value)));
		this.minDistanceOption = distance(SettingKeys.MIN_DISTANCE, 0, Distances.DISTANCE_LIMIT,
				distances.minDistance(), value -> {
					this.config.updateDistances(d -> d.withMinDistance(value));
					this.syncDistanceOptions();
				});
		this.maxDistanceOption = distance(SettingKeys.MAX_DISTANCE, 0, Distances.DISTANCE_LIMIT,
				distances.maxDistance(), value -> {
					this.config.updateDistances(d -> d.withMaxDistance(value));
					this.syncDistanceOptions();
				});

		this.list.addHeader(Component.translatable(SettingKeys.SECTION_DISTANCE));
		// Added as options rather than widgets, so the list can find their sliders to sync or grey them out.
		List<OptionInstance<Integer>> options = List.of(distance, scrollStep, this.minDistanceOption, this.maxDistanceOption);
		this.list.addSmall(options.toArray(OptionInstance[]::new));
		for (OptionInstance<Integer> option : options) {
			AbstractWidget slider = this.list.findOption(option);
			if (slider != null) {
				slider.active = editable;
			}
		}
	}

	/** Shows the minimum and maximum distance the configuration holds after one of them has moved the other. */
	private void syncDistanceOptions() {
		Distances distances = this.config.distances();
		this.sync(this.minDistanceOption, distances.minDistance());
		this.sync(this.maxDistanceOption, distances.maxDistance());
	}

	private void sync(final @Nullable OptionInstance<Integer> option, final double value) {
		int hundredths = Distances.toHundredths(value);
		if (option != null && option.get() != hundredths) {
			option.set(hundredths);
			this.resetOption(option);
		}
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules, which OneConfig mode does not have. */
	private void addSceneRules(final SceneRules rules, final boolean editable) {
		this.addGroup(SettingKeys.SECTION_DEFAULTS, List.of(
				toggle(SettingKeys.SINGLEPLAYER_DEFAULT, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				toggle(SettingKeys.MULTIPLAYER_DEFAULT, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));
		this.addGroup(SettingKeys.SECTION_RESET, List.of(
				toggle(SettingKeys.RESET_ON_WORLD_EXIT, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				toggle(SettingKeys.RESET_ON_GAME_EXIT, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		CycleButton<MultiplayerMode> multiplayerMode = CycleButton.builder(MultiplayerMode::label, rules.multiplayerMode())
				.withValues(List.of(MultiplayerMode.values()))
				.withTooltip(value -> Tooltip.create(
						CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)))
				.create(Component.translatable(SettingKeys.MULTIPLAYER_MODE),
						(button, value) -> this.config.setMultiplayerMode(value));
		multiplayerMode.active = editable;
		Button servers = Button.builder(Component.translatable(SettingKeys.EDIT_SERVERS),
						button -> this.minecraft.gui.setScreen(new ServerListScreen(this, this.config)))
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION)))
				.build();
		servers.active = editable;
		this.addGroup(SettingKeys.SECTION_MULTIPLAYER, List.of(multiplayerMode, servers));
	}

	private CycleButton<ConfigMode> createModeButton(final ConfigMode mode) {
		List<ConfigMode> modes = OneConfigBridge.isAvailable()
				? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		boolean oneConfigMissing = this.config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable();
		return CycleButton.builder(ConfigMode::label, mode)
				.withValues(modes)
				.withTooltip(value -> Tooltip.create(oneConfigMissing && value == mode
						? Component.translatable(SettingKeys.ONECONFIG_MISSING)
						// OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does.
						: value == ConfigMode.ONECONFIG
								? CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)
								: value.description()))
				.create(Component.translatable(SettingKeys.MODE), (button, value) -> {
					this.config.setMode(value);
					// The settings below change their values and whether they can be edited, so start over.
					this.minecraft.gui.setScreen(new AirPlaceConfigScreen(this.lastScreen));
				});
	}

	/** Adds a header and the widgets below it, two per row. */
	private void addGroup(final String headerKey, final List<AbstractWidget> widgets) {
		if (this.list == null) {
			return;
		}
		this.list.addHeader(Component.translatable(headerKey));
		this.list.addSmall(widgets);
	}

	private static CycleButton<Boolean> toggle(final String key, final boolean value, final boolean editable,
			final Consumer<Boolean> setter) {
		Tooltip tooltip = Tooltip.create(Component.translatable(key + SettingKeys.DESCRIPTION));
		CycleButton<Boolean> button = CycleButton.onOffBuilder(value)
				.withTooltip(ignored -> tooltip)
				.create(Component.translatable(key), (cycleButton, newValue) -> setter.accept(newValue));
		button.active = editable;
		return button;
	}

	/**
	 * Creates a slider for a distance in blocks with two decimals, which it stores in hundredths so the arrow keys
	 * move it by 0.01. Its tooltip is the translation of {@code captionKey + ".description"}.
	 */
	private static OptionInstance<Integer> distance(final String captionKey, final double min, final double max,
			final double value, final DoubleConsumer onChange) {
		return new OptionInstance<>(
				captionKey,
				OptionInstance.cachedConstantTooltip(Component.translatable(captionKey + SettingKeys.DESCRIPTION)),
				(caption, hundredths) -> Options.genericValueLabel(caption,
						Component.literal(AirPlacement.format(Distances.fromHundredths(hundredths)))),
				new OptionInstance.IntRange(Distances.toHundredths(min), Distances.toHundredths(max)),
				Distances.toHundredths(value),
				hundredths -> onChange.accept(Distances.fromHundredths(hundredths)));
	}
}
