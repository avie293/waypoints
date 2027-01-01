package cc.avie.waypoints.gui;

import cc.avie.waypoints.AviesWaypoints;
import cc.avie.waypoints.config.ConfigEntry;
import cc.avie.waypoints.config.KeyOption;
import cc.avie.waypoints.config.Option;
import cc.avie.waypoints.config.WaypointsConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** The sections on the left, the options of the selected section on the right. */
public class ConfigScreen extends Screen {
	static final int ACCENT = 0xFFF2A541;
	private static final Identifier PANEL = AviesWaypoints.id("config/panel");
	private static final int MARGIN = 8;
	private static final int GAP = 4;
	private static final int TOP = 24;
	private static final int FOOTER = 30;
	private static final int HEADER = 27;
	/** Otherwise the names and controls are too far apart on wide screens. */
	private static final int MAX_WIDTH = 640;
	private static final int STATUS_MILLIS = 3000;
	private static final int RESULT_MILLIS = 8000;

	private final @Nullable Screen parent;
	private ConfigEntry.Section section = WaypointsConfig.SECTIONS.getFirst();
	private String search = "";
	private ConfigOptionList optionList;
	private EditBox searchBox;
	private @Nullable KeyOption capturing;
	private @Nullable Component status;
	private long statusUntil;

	private int listX;
	private int listWidth;
	private int contentX;
	private int contentWidth;
	private int panelHeight;

	public ConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("avies-waypoints.config.title"));
		this.parent = parent;
		WaypointsConfig.discard();
	}

	@Override
	protected void init() {
		int usableWidth = Math.min(this.width - MARGIN * 2, MAX_WIDTH);
		this.listX = (this.width - usableWidth) / 2;
		this.listWidth = Math.clamp(usableWidth / 4, 80, 140);
		this.contentX = this.listX + this.listWidth + GAP;
		this.contentWidth = usableWidth - this.listWidth - GAP;
		this.panelHeight = this.height - FOOTER - TOP;

		double scroll = this.optionList == null ? 0 : this.optionList.scrollAmount();
		this.optionList = new ConfigOptionList(this.minecraft, this, this.contentX + 2, TOP + HEADER, this.contentWidth - 4, this.panelHeight - HEADER - 3);

		int searchWidth = Math.min(130, this.contentWidth / 3);
		this.searchBox = new EditBox(this.font, this.contentX + this.contentWidth - searchWidth - 6, TOP + 5, searchWidth, 16,
			Component.translatable("avies-waypoints.config.search"));
		this.searchBox.setHint(Component.translatable("avies-waypoints.config.search").withStyle(EditBox.SEARCH_HINT_STYLE));
		this.searchBox.setValue(this.search);
		this.searchBox.setResponder(text -> {
			this.search = text;
			this.rebuildOptions();
		});

		ConfigSectionList sectionList = new ConfigSectionList(this.minecraft, this, this.listX + 2, TOP + 3, this.listWidth - 4, this.panelHeight - 6);
		sectionList.select(this.section);
		this.addRenderableWidget(sectionList);
		this.addRenderableWidget(this.searchBox);
		this.addRenderableWidget(this.optionList);

		int buttonWidth = Math.min(100, (this.width - MARGIN * 2 - GAP * 3) / 4);
		int x = (this.width - buttonWidth * 4 - GAP * 3) / 2;
		int y = this.height - FOOTER + 5;
		this.addRenderableWidget(Button.builder(Component.translatable("avies-waypoints.config.reset"), button -> this.reset())
			.tooltip(Tooltip.create(Component.translatable("avies-waypoints.config.reset.tooltip")))
			.bounds(x, y, buttonWidth, 20).build());
		x += buttonWidth + GAP;
		this.addRenderableWidget(Button.builder(Component.translatable("avies-waypoints.config.discard"), button -> this.discard())
			.bounds(x, y, buttonWidth, 20).build());
		x += buttonWidth + GAP;
		this.addRenderableWidget(Button.builder(Component.translatable("avies-waypoints.config.save"), button -> this.save())
			.bounds(x, y, buttonWidth, 20).build());
		x += buttonWidth + GAP;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			this.save();
			this.close();
		}).bounds(x, y, buttonWidth, 20).build());

		this.rebuildOptions();
		this.optionList.setScrollAmount(scroll);
	}

	void selectSection(ConfigEntry.Section section) {
		if (this.section == section && this.search.isEmpty()) {
			return;
		}
		this.section = section;
		if (this.search.isEmpty()) {
			this.rebuildOptions();
		} else {
			this.searchBox.setValue("");
		}
	}

	private void rebuildOptions() {
		this.capturing = null;
		this.optionList.clear();
		String query = this.search.trim().toLowerCase(Locale.ROOT);
		if (query.isEmpty()) {
			for (ConfigEntry entry : this.section.entries()) {
				this.optionList.add(entry);
			}
		} else {
			this.addSearchResults(query);
		}
		this.optionList.setScrollAmount(0);
	}

	private void addSearchResults(String query) {
		for (ConfigEntry.Section section : WaypointsConfig.SECTIONS) {
			boolean headerAdded = false;
			for (ConfigEntry entry : section.entries()) {
				if (!matches(entry, query)) {
					continue;
				}
				if (!headerAdded) {
					this.optionList.addText(section.name(), ACCENT);
					headerAdded = true;
				}
				this.optionList.add(entry);
			}
		}
		if (this.optionList.children().isEmpty()) {
			this.optionList.addText(Component.translatable("avies-waypoints.config.search.empty"), 0xFFA0A0A0);
		}
	}

	private static boolean matches(ConfigEntry entry, String query) {
		Component tooltip = entry.tooltip();
		return entry.name().getString().toLowerCase(Locale.ROOT).contains(query)
			|| tooltip != null && tooltip.getString().toLowerCase(Locale.ROOT).contains(query);
	}

	private void reset() {
		for (Option<?> option : WaypointsConfig.OPTIONS) {
			resetPending(option);
		}
		this.optionList.refresh();
	}

	static <T> void resetPending(Option<T> option) {
		option.setPending(option.getDefault());
	}

	private void discard() {
		WaypointsConfig.discard();
		this.optionList.refresh();
		this.showStatus(Component.translatable("avies-waypoints.config.discarded"));
	}

	private void save() {
		if (WaypointsConfig.isDirty()) {
			WaypointsConfig.commit();
			this.showStatus(Component.translatable("avies-waypoints.config.saved").withStyle(ChatFormatting.GREEN));
		}
		this.optionList.refresh();
	}

	private void showStatus(Component status) {
		this.status = status;
		this.statusUntil = Util.getMillis() + STATUS_MILLIS;
	}

	/** Results of actions are longer and may arrive after a file dialog was closed. */
	void showResult(Component result) {
		this.status = result;
		this.statusUntil = Util.getMillis() + RESULT_MILLIS;
	}

	@Override
	public void onFilesDrop(List<Path> files) {
		if (!files.isEmpty()) {
			TransferActions.importFrom(files.getFirst(), this::showResult);
		}
	}

	@Override
	public void onClose() {
		if (!WaypointsConfig.isDirty()) {
			this.close();
			return;
		}
		this.minecraft.gui.setScreen(new ConfirmScreen(save -> {
			if (save) {
				WaypointsConfig.commit();
			} else {
				WaypointsConfig.discard();
			}
			this.close();
		}, Component.translatable("avies-waypoints.config.unsaved.title"), Component.translatable("avies-waypoints.config.unsaved.message"),
			Component.translatable("avies-waypoints.config.save"), Component.translatable("avies-waypoints.config.discard")));
	}

	private void close() {
		this.minecraft.gui.setScreen(this.parent);
	}

	void startCapture(KeyOption option) {
		this.capturing = option;
		this.optionList.refresh();
	}

	boolean isCapturing(KeyOption option) {
		return this.capturing == option;
	}

	private void finishCapture(KeyOption option, InputConstants.Key key) {
		this.capturing = null;
		option.setPending(key);
		this.optionList.refresh();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.capturing != null) {
			this.finishCapture(this.capturing, event.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(event));
			return true;
		}
		if (event.hasControlDownWithQuirk() && event.shortcutKey() == 'f') {
			this.setFocused(this.searchBox);
			return true;
		}
		if (event.hasControlDownWithQuirk() && event.shortcutKey() == 's') {
			this.save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.capturing != null) {
			this.finishCapture(this.capturing, InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, this.listX, TOP, this.listWidth, this.panelHeight);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, this.contentX, TOP, this.contentWidth, this.panelHeight);
		if (this.status != null && Util.getMillis() >= this.statusUntil) {
			this.status = null;
		}
		int statusX = this.status == null ? this.width : this.contentX + this.contentWidth - this.font.width(this.status);
		if (statusX > (this.width + this.font.width(this.title)) / 2 + GAP) {
			graphics.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
			if (this.status != null) {
				graphics.text(this.font, this.status, statusX, 8, 0xFFFFFFFF, true);
			}
		} else {
			// Too long to fit next to the title
			FormattedCharSequence text = clip(this.font, this.status, this.width - MARGIN * 2);
			graphics.text(this.font, text, (this.width - this.font.width(text)) / 2, 8, 0xFFFFFFFF, true);
		}

		Component heading = this.search.isBlank() ? this.section.name() : Component.translatable("avies-waypoints.config.search.results");
		int headingWidth = this.contentWidth - this.searchBox.getWidth() - 20;
		graphics.text(this.font, clip(this.font, heading.copy().withStyle(ChatFormatting.BOLD), headingWidth), this.contentX + 7, TOP + 9, ACCENT, true);
		graphics.fill(this.contentX + 4, TOP + HEADER - 2, this.contentX + this.contentWidth - 4, TOP + HEADER - 1, 0x40FFFFFF);

		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	static FormattedCharSequence clip(Font font, Component text, int width) {
		if (font.width(text) <= width) {
			return text.getVisualOrderText();
		}
		String clipped = font.plainSubstrByWidth(text.getString(), Math.max(0, width - font.width("...")));
		return Component.literal(clipped + "...").withStyle(text.getStyle()).getVisualOrderText();
	}
}
