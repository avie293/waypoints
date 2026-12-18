package cc.avie.waypoints.waypoint;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adds imported waypoints to the waypoints of a world, both by dimension. */
final class WaypointMerger {
	private WaypointMerger() {
	}

	/** Skips waypoints which already exist and returns how many were added. */
	static int merge(Map<String, List<Waypoint>> target, Map<String, List<Waypoint>> imported) {
		boolean hasLatestDeath = false;
		Set<Integer> usedNumbers = new HashSet<>();
		for (List<Waypoint> waypoints : target.values()) {
			for (Waypoint waypoint : waypoints) {
				hasLatestDeath |= waypoint.type == Waypoint.Type.DEATH;
				if (waypoint.type == Waypoint.Type.OLD_DEATH) {
					usedNumbers.add(waypoint.deathNumber);
				}
			}
		}

		List<Waypoint> formerLatest = new ArrayList<>();
		Map<Waypoint, Integer> formerNumbers = new HashMap<>();
		int added = 0;
		for (Map.Entry<String, List<Waypoint>> entry : imported.entrySet()) {
			List<Waypoint> waypoints = target.computeIfAbsent(entry.getKey(), dimension -> new ArrayList<>());
			List<Waypoint> existing = List.copyOf(waypoints);
			for (Waypoint waypoint : entry.getValue()) {
				if (existing.stream().anyMatch(other -> same(other, waypoint))) {
					continue;
				}
				if (waypoint.type == Waypoint.Type.DEATH) {
					if (hasLatestDeath) {
						waypoint.type = Waypoint.Type.OLD_DEATH;
						formerLatest.add(waypoint);
					}
					hasLatestDeath = true;
				} else if (waypoint.type == Waypoint.Type.OLD_DEATH && usedNumbers.contains(waypoint.deathNumber)) {
					formerNumbers.put(waypoint, waypoint.deathNumber);
					waypoint.deathNumber = 0;
				}
				waypoints.add(waypoint);
				added++;
			}
		}
		if (added > 0) {
			numberOldDeaths(target, formerLatest, formerNumbers);
		}
		return added;
	}

	static boolean same(Waypoint a, Waypoint b) {
		if (a.x != b.x || a.y != b.y || a.z != b.z) {
			return false;
		}
		// The name of a death changes when the next one is added
		return a.name.equals(b.name) || a.type != Waypoint.Type.NORMAL && b.type != Waypoint.Type.NORMAL;
	}

	private static void numberOldDeaths(Map<String, List<Waypoint>> target, List<Waypoint> formerLatest, Map<Waypoint, Integer> formerNumbers) {
		int next = target.values().stream()
			.flatMap(List::stream)
			.mapToInt(waypoint -> waypoint.deathNumber)
			.max().orElse(0) + 1;
		List<Waypoint> unnumbered = new ArrayList<>(target.values().stream()
			.flatMap(List::stream)
			.filter(waypoint -> waypoint.type == Waypoint.Type.OLD_DEATH && waypoint.deathNumber == 0)
			.toList());
		unnumbered.sort(Comparator.<Waypoint, Boolean>comparing(formerLatest::contains)
			.thenComparing(waypoint -> formerNumbers.getOrDefault(waypoint, 0)));
		for (Waypoint waypoint : unnumbered) {
			waypoint.deathNumber = next++;
			if (waypoint.autoName) {
				waypoint.name = Component.translatable("avies-waypoints.death.old", waypoint.deathNumber).getString();
			}
		}
	}
}
