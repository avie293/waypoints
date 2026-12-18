package cc.avie.waypoints.gui;

import cc.avie.waypoints.AviesWaypoints;
import cc.avie.waypoints.platform.Platform;
import cc.avie.waypoints.waypoint.WaypointTransfer;
import cc.avie.waypoints.waypoint.XaeroImporter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Consumer;

/** The buttons of the "Import &amp; Export" section, the result is shown in the config screen. */
public final class TransferActions {
	private TransferActions() {
	}

	public static void exportWaypoints(Consumer<Component> status) {
		if (!WaypointTransfer.hasWaypoints()) {
			status.accept(error("avies-waypoints.export.empty"));
			return;
		}
		String fileName = AviesWaypoints.MOD_ID + "-" + LocalDate.now() + ".json";
		FileDialog.save(fileName, file -> exportTo(file, status), () -> {
			// Some Linux systems have no file dialog
			Path folder = Platform.get().gameDir().resolve("awp");
			try {
				Files.createDirectories(folder);
			} catch (IOException e) {
				AviesWaypoints.LOGGER.error("Could not create {}", folder, e);
			}
			exportTo(folder.resolve(fileName), status);
		});
	}

	private static void exportTo(Path file, Consumer<Component> status) {
		try {
			int count = WaypointTransfer.exportTo(file);
			status.accept(success(Component.translatable("avies-waypoints.export.done", count, file.getFileName().toString())));
		} catch (IOException e) {
			AviesWaypoints.LOGGER.error("Could not export the waypoints to {}", file, e);
			status.accept(error("avies-waypoints.export.failed"));
		}
	}

	public static void importWaypoints(Consumer<Component> status) {
		FileDialog.open(file -> importFrom(file, status), () -> status.accept(error("avies-waypoints.import.no_dialog")));
	}

	static void importFrom(Path file, Consumer<Component> status) {
		try {
			WaypointTransfer.ImportResult result = WaypointTransfer.importFrom(file);
			if (result.skippedWorlds() > 0) {
				status.accept(Component.translatable("avies-waypoints.import.file.skipped", result.added(), result.skippedWorlds()).withStyle(ChatFormatting.YELLOW));
			} else {
				status.accept(success(Component.translatable("avies-waypoints.import.file.done", result.added())));
			}
		} catch (IOException e) {
			AviesWaypoints.LOGGER.error("Could not import {}", file, e);
			status.accept(error("avies-waypoints.import.file.failed"));
		}
	}

	public static void importXaero(Consumer<Component> status) {
		Minecraft minecraft = Minecraft.getInstance();
		status.accept(minecraft.level == null
			? error("avies-waypoints.import.no_world")
			: success(Component.translatable("avies-waypoints.import.done", XaeroImporter.importCurrentWorld(minecraft))));
	}

	private static Component success(MutableComponent text) {
		return text.withStyle(ChatFormatting.GREEN);
	}

	private static Component error(String key) {
		return Component.translatable(key).withStyle(ChatFormatting.RED);
	}
}
