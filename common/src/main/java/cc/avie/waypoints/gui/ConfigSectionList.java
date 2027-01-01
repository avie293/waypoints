package cc.avie.waypoints.gui;

import cc.avie.waypoints.config.ConfigEntry;
import cc.avie.waypoints.config.WaypointsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

class ConfigSectionList extends ObjectSelectionList<ConfigSectionList.Entry> {
	private static final int ROW_HEIGHT = 20;

	private final ConfigScreen screen;

	ConfigSectionList(Minecraft minecraft, ConfigScreen screen, int x, int y, int width, int height) {
		super(minecraft, width, height, y, ROW_HEIGHT);
		this.screen = screen;
		this.setX(x);
		this.centerListVertically = false;
		for (ConfigEntry.Section section : WaypointsConfig.SECTIONS) {
			this.addEntry(new Entry(section));
		}
	}

	/** Highlights the section without opening it. */
	void select(ConfigEntry.Section section) {
		for (Entry entry : this.children()) {
			if (entry.section == section) {
				super.setSelected(entry);
			}
		}
	}

	@Override
	public void setSelected(@Nullable Entry selected) {
		super.setSelected(selected);
		if (selected != null) {
			this.screen.selectSection(selected.section);
		}
	}

	@Override
	public int getRowWidth() {
		return this.width - 6;
	}

	@Override
	protected int scrollBarX() {
		return this.getRight() - 7;
	}

	@Override
	protected void extractListBackground(GuiGraphicsExtractor graphics) {
	}

	@Override
	protected void extractListSeparators(GuiGraphicsExtractor graphics) {
	}

	@Override
	protected void extractSelection(GuiGraphicsExtractor graphics, Entry entry, int outlineColor) {
		int x = entry.getX();
		int y = entry.getY();
		int right = x + entry.getWidth();
		int bottom = y + entry.getHeight();
		if (entry == this.getSelected()) {
			graphics.fill(x, y, right, bottom, ConfigScreen.ACCENT & 0xFFFFFF | 0x33000000);
			graphics.fill(x, y, x + 2, bottom, ConfigScreen.ACCENT);
		} else {
			graphics.fill(x, y, right, bottom, 0x20FFFFFF);
		}
	}

	class Entry extends ObjectSelectionList.Entry<Entry> {
		private final ConfigEntry.Section section;

		Entry(ConfigEntry.Section section) {
			this.section = section;
		}

		@Override
		public Component getNarration() {
			return Component.translatable("narrator.select", this.section.name());
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			Font font = ConfigSectionList.this.minecraft.font;
			int x = this.getX() + 6;
			int right = this.getX() + this.getWidth() - 2;
			boolean dirty = this.section.isDirty();
			graphics.text(font, ConfigScreen.clip(font, this.section.name(), right - x - (dirty ? 8 : 0)), x, this.getY() + (this.getHeight() - 8) / 2, 0xFFFFFFFF, true);
			if (dirty) {
				int dotY = this.getY() + this.getHeight() / 2 - 2;
				graphics.fill(right - 5, dotY, right - 1, dotY + 4, ConfigScreen.ACCENT);
			}
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			ConfigSectionList.this.setSelected(this);
			return true;
		}
	}
}
