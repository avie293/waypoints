package cc.avie.waypoints.config;

import cc.avie.waypoints.AviesWaypoints;
import cc.avie.waypoints.Keybinds;
import cc.avie.waypoints.platform.Platform;
import cc.avie.waypoints.waypoint.XaeroImporter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class WaypointsConfig {
	public enum ShowMode {
		ALWAYS,
		LOOKING,
		NEVER
	}

	public static final BooleanOption ENABLED = new BooleanOption("enabled", true);
	public static final EnumOption<ShowMode> SHOW_DISTANCE = new EnumOption<>("showDistance", ShowMode.LOOKING).dependsOn(ENABLED);
	public static final BooleanOption NAME_WITH_DISTANCE = new BooleanOption("nameWithDistance", true).dependsOn(ENABLED);
	public static final NumberOption<Double> SCALE = NumberOption.ofDouble("scale", 1.0, 0.5, 3.0, 0.1).dependsOn(ENABLED);
	public static final NumberOption<Integer> OPACITY = NumberOption.ofInt("opacity", 80, 10, 100, 5,
		value -> Component.literal(value + "%")).dependsOn(ENABLED);
	public static final NumberOption<Integer> MAX_DISTANCE = NumberOption.ofInt("maxDistance", 0, 0, 1_000_000, 0,
		value -> value == 0 ? Component.translatable("config.avies-waypoints.maxDistance.unlimited") : Component.literal(value + " m")).dependsOn(ENABLED);

	public static final BooleanOption DEATH_WAYPOINTS = new BooleanOption("deathWaypoints", true);
	public static final BooleanOption KEEP_OLD_DEATHS = new BooleanOption("keepOldDeaths", true).dependsOn(DEATH_WAYPOINTS);
	public static final BooleanOption DETECT_SHARED = new BooleanOption("detectShared", true);
	public static final BooleanOption IMPORT_XAERO = new BooleanOption("importXaero", true);

	public static final BooleanOption PLAYER_HEADS = new BooleanOption("playerHeads", false);
	public static final BooleanOption WAYPOINTS_ON_BAR = new BooleanOption("waypointsOnBar", false).dependsOn(PLAYER_HEADS);

	public static final List<ConfigEntry.Section> SECTIONS = List.of(
		new ConfigEntry.Section("display", ENABLED, SHOW_DISTANCE, NAME_WITH_DISTANCE, SCALE, OPACITY, MAX_DISTANCE),
		new ConfigEntry.Section("waypoints", DEATH_WAYPOINTS, KEEP_OLD_DEATHS, DETECT_SHARED, IMPORT_XAERO,
			new ConfigEntry.Action("importXaeroNow", WaypointsConfig::importNow)),
		new ConfigEntry.Section("locatorBar", PLAYER_HEADS, WAYPOINTS_ON_BAR),
		new ConfigEntry.Section("keys",
			new KeyOption("keyAdd", Keybinds.ADD),
			new KeyOption("keyList", Keybinds.LIST),
			new KeyOption("keyToggle", Keybinds.TOGGLE),
			new KeyOption("keyConfig", Keybinds.CONFIG))
	);
	public static final List<Option<?>> OPTIONS = options();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private WaypointsConfig() {
	}

	private static List<Option<?>> options() {
		List<Option<?>> options = new ArrayList<>();
		for (ConfigEntry.Section section : SECTIONS) {
			for (ConfigEntry entry : section.entries()) {
				if (entry instanceof Option<?> option) {
					options.add(option);
				}
			}
		}
		return List.copyOf(options);
	}

	private static void importNow() {
		Minecraft minecraft = Minecraft.getInstance();
		Component message = minecraft.level == null
			? Component.translatable("avies-waypoints.import.no_world")
			: Component.translatable("avies-waypoints.import.done", XaeroImporter.importCurrentWorld(minecraft));
		minecraft.gui.hud.getChat().addClientSystemMessage(message.copy().withStyle(ChatFormatting.GRAY));
	}

	private static Path file() {
		return Platform.get().configDir().resolve(AviesWaypoints.MOD_ID + ".json");
	}

	public static void load() {
		Path file = file();
		moveFromTabbyLib(file);
		if (!Files.exists(file)) {
			save();
			return;
		}
		JsonObject json;
		try {
			json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			AviesWaypoints.LOGGER.error("Could not read {}, the default settings are used", file, e);
			backupBroken(file);
			return;
		}
		for (Option<?> option : OPTIONS) {
			JsonElement value = json.get(option.key());
			if (value == null) {
				continue;
			}
			try {
				option.fromJson(value);
			} catch (RuntimeException e) {
				AviesWaypoints.LOGGER.warn("Invalid value for {} in {}, using the default", option.key(), file);
			}
		}
	}

	/** Up to 3.0.0 the settings were stored by TabbyLib. */
	private static void moveFromTabbyLib(Path file) {
		Path old = file.resolveSibling("tabbylib").resolve(file.getFileName());
		if (Files.exists(file) || !Files.exists(old)) {
			return;
		}
		try {
			Files.move(old, file);
		} catch (IOException e) {
			AviesWaypoints.LOGGER.error("Could not move {} to {}", old, file, e);
		}
	}

	private static void backupBroken(Path file) {
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			AviesWaypoints.LOGGER.error("Could not back up {}", file, e);
		}
	}

	public static void save() {
		JsonObject json = new JsonObject();
		for (Option<?> option : OPTIONS) {
			JsonElement value = option.toJson();
			if (value != null) {
				json.add(option.key(), value);
			}
		}
		Path file = file();
		Path temp = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(temp, GSON.toJson(json));
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			AviesWaypoints.LOGGER.error("Could not save {}", file, e);
		}
	}

	public static boolean isDirty() {
		return OPTIONS.stream().anyMatch(Option::isDirty);
	}

	/** Saves the pending values of the config screen. */
	public static void commit() {
		boolean keysChanged = false;
		for (Option<?> option : OPTIONS) {
			if (option.isDirty()) {
				keysChanged |= option instanceof KeyOption;
				option.commit();
			}
		}
		save();
		if (keysChanged) {
			KeyMapping.resetMapping();
			Minecraft.getInstance().options.save();
		}
	}

	public static void discard() {
		OPTIONS.forEach(Option::discard);
	}
}
