package cc.avie.waypoints.gui;

import cc.avie.waypoints.AviesWaypoints;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/** The file dialogs of the operating system. They do not block, the result arrives later on the client thread. */
public final class FileDialog {
	/** Kept forever like the filter, because SDL may still use them after the dialog is closed. */
	private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create(FileDialog::onResult);
	private static final SDL_DialogFileFilter.Buffer FILTER = SDL_DialogFileFilter.calloc(1);

	static {
		FILTER.get(0).name(MemoryUtil.memUTF8("JSON")).pattern(MemoryUtil.memUTF8("json"));
	}

	private static @Nullable Listener listener;
	private static Path folder = Path.of(System.getProperty("user.home"));

	private record Listener(Consumer<Path> onChosen, Runnable onError) {
	}

	private FileDialog() {
	}

	/** Nothing is called when the dialog is canceled. */
	public static void open(Consumer<Path> onChosen, Runnable onError) {
		show(new Listener(onChosen, onError), () ->
			SDLDialog.SDL_ShowOpenFileDialog(CALLBACK, 0, window(), FILTER, folder.toString(), false));
	}

	public static void save(String fileName, Consumer<Path> onChosen, Runnable onError) {
		show(new Listener(file -> onChosen.accept(withExtension(file)), onError), () ->
			SDLDialog.SDL_ShowSaveFileDialog(CALLBACK, 0, window(), FILTER, folder.resolve(fileName).toString()));
	}

	private static void show(Listener newListener, Runnable dialog) {
		if (listener != null) {
			return;
		}
		listener = newListener;
		dialog.run();
	}

	private static long window() {
		return Minecraft.getInstance().getWindow().handle();
	}

	/** Not every system adds the extension. An existing file is not replaced, the dialog only asked about the chosen name. */
	private static Path withExtension(Path file) {
		if (file.getFileName().toString().contains(".")) {
			return file;
		}
		Path withExtension = file.resolveSibling(file.getFileName() + ".json");
		return Files.exists(withExtension) ? file : withExtension;
	}

	/** May be called on any thread. The list is null on errors and empty when the dialog was canceled. */
	private static void onResult(long userData, long files, int filter) {
		String error = files == MemoryUtil.NULL ? SDLError.SDL_GetError() : null;
		long first = files == MemoryUtil.NULL ? MemoryUtil.NULL : MemoryUtil.memGetAddress(files);
		String chosen = first == MemoryUtil.NULL ? null : MemoryUtil.memUTF8(first);
		Minecraft.getInstance().execute(() -> {
			Listener current = listener;
			listener = null;
			if (current == null) {
				return;
			}
			if (chosen != null) {
				Path file = Path.of(chosen);
				if (file.getParent() != null) {
					folder = file.getParent();
				}
				current.onChosen.accept(file);
			} else if (error != null) {
				AviesWaypoints.LOGGER.error("Could not open the file dialog: {}", error);
				current.onError.run();
			}
		});
	}
}
