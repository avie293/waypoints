package cc.avie.waypoints.waypoint;

import cc.avie.waypoints.AviesWaypoints;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Moves the waypoints of all worlds and servers to another instance with a single file. */
public final class WaypointTransfer {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FORMAT = "avies-waypoints";
	private static final int VERSION = 1;

	/** The id tells worlds with the same name apart, servers have none. */
	record World(@Nullable String id, Map<String, List<Waypoint>> dimensions) {
		int count() {
			return this.dimensions.values().stream().mapToInt(List::size).sum();
		}
	}

	private record ExportFile(String format, int version, Map<String, World> worlds) {
	}

	/** @param skippedWorlds worlds which only have the same name as a world of this instance */
	public record ImportResult(int added, int skippedWorlds) {
	}

	private WaypointTransfer() {
	}

	public static boolean hasWaypoints() {
		return !WaypointStore.readAllWorlds().isEmpty();
	}

	/** Returns the number of exported waypoints. */
	public static int exportTo(Path file) throws IOException {
		Map<String, World> worlds = WaypointStore.readAllWorlds();
		try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
			GSON.toJson(new ExportFile(FORMAT, VERSION, worlds), writer);
		}
		int count = worlds.values().stream().mapToInt(World::count).sum();
		AviesWaypoints.LOGGER.info("Exported {} waypoints from {} worlds to {}", count, worlds.size(), file);
		return count;
	}

	public static ImportResult importFrom(Path file) throws IOException {
		int added = 0;
		int skipped = 0;
		for (Map.Entry<String, World> entry : read(file).entrySet()) {
			int count = WaypointStore.importWorld(entry.getKey(), entry.getValue());
			if (count < 0) {
				skipped++;
			} else {
				added += count;
			}
		}
		AviesWaypoints.LOGGER.info("Imported {} waypoints from {}, skipped {} worlds", added, file, skipped);
		return new ImportResult(added, skipped);
	}

	/** Checks the whole file first, so that a broken one is not imported halfway. */
	private static Map<String, World> read(Path file) throws IOException {
		ExportFile content;
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			content = GSON.fromJson(reader, ExportFile.class);
		} catch (RuntimeException e) {
			throw new IOException("Not a waypoint export", e);
		}
		if (content == null || !FORMAT.equals(content.format) || content.worlds == null) {
			throw new IOException("Not a waypoint export");
		}
		if (content.version != VERSION) {
			throw new IOException("Unsupported version " + content.version);
		}
		Map<String, World> worlds = new LinkedHashMap<>();
		content.worlds.forEach((name, world) -> {
			if (world == null || world.dimensions == null) {
				return;
			}
			Map<String, List<Waypoint>> dimensions = new LinkedHashMap<>();
			world.dimensions.forEach((dimension, waypoints) -> {
				Identifier id = Identifier.tryParse(dimension);
				List<Waypoint> fixed = WaypointStore.fix(waypoints);
				if (id != null && !fixed.isEmpty()) {
					dimensions.put(id.toString(), fixed);
				}
			});
			if (!dimensions.isEmpty()) {
				worlds.put(name, new World(world.id, dimensions));
			}
		});
		return worlds;
	}
}
