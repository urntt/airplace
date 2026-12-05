package com.urntt.airplace.config;

/**
 * Translation keys of the settings, shared by the configuration screen, the action bar, and the OneConfig
 * integration. They are compile-time constants so that OneConfig's option annotations can use them.
 */
public final class SettingKeys {
	private static final String PREFIX = "options.airplace.";

	public static final String TITLE = PREFIX + "title";
	public static final String MODE = PREFIX + "mode";
	public static final String ONECONFIG_MISSING = PREFIX + "mode.oneconfig.missing";
	public static final String OPEN_ONECONFIG = PREFIX + "open_oneconfig";

	public static final String SECTION_CURRENT = PREFIX + "section.current";
	public static final String SECTION_DISTANCE = PREFIX + "section.distance";
	public static final String SECTION_DEFAULTS = PREFIX + "section.defaults";
	public static final String SECTION_RESET = PREFIX + "section.reset";
	public static final String SECTION_MULTIPLAYER = PREFIX + "section.multiplayer";

	public static final String ENABLED = PREFIX + "enabled";
	public static final String DISTANCE = PREFIX + "distance";
	public static final String MIN_DISTANCE = PREFIX + "min_distance";
	public static final String MAX_DISTANCE = PREFIX + "max_distance";
	public static final String SCROLL_STEP = PREFIX + "scroll_step";

	public static final String SINGLEPLAYER_DEFAULT = PREFIX + "singleplayer_default";
	public static final String MULTIPLAYER_DEFAULT = PREFIX + "multiplayer_default";
	public static final String RESET_ON_WORLD_EXIT = PREFIX + "reset_on_world_exit";
	public static final String RESET_ON_GAME_EXIT = PREFIX + "reset_on_game_exit";

	public static final String MULTIPLAYER_MODE = PREFIX + "multiplayer_mode";
	public static final String MULTIPLAYER_WARNING = MULTIPLAYER_MODE + ".warning";
	public static final String EDIT_SERVERS = PREFIX + "edit_servers";

	/** Suffix of the key that describes a setting, shown as its tooltip. */
	public static final String DESCRIPTION = ".description";

	private SettingKeys() {
	}
}
