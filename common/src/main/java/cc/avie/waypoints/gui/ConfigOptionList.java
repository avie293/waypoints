package cc.avie.waypoints.gui;

import cc.avie.waypoints.config.BooleanOption;
import cc.avie.waypoints.config.ConfigEntry;
import cc.avie.waypoints.config.EnumOption;
import cc.avie.waypoints.config.KeyOption;
import cc.avie.waypoints.config.NumberOption;
import cc.avie.waypoints.config.Option;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

class ConfigOptionList extends ContainerObjectSelectionList<ConfigOptionList.Row> {
	private static final int ROW_HEIGHT = 24;
	private static final int TEXT_HEIGHT = 16;
	private static final int RESET_WIDTH = 20;
	private static final int TOOLTIP_WIDTH = 220;
	private static final int ERROR_COLOR = 0xFFFF5555;

	private final ConfigScreen screen;

	ConfigOptionList(Minecraft minecraft, ConfigScreen screen, int x, int y, int width, int height) {
		super(minecraft, width, height, y, ROW_HEIGHT);
		this.screen = screen;
		this.setX(x);
		this.centerListVertically = false;
	}

	void clear() {
		this.clearEntries();
	}

	void add(ConfigEntry entry) {
		switch (entry) {
			case Option<?> option -> this.addEntry(new OptionRow<>(option));
			case ConfigEntry.Action action -> this.addEntry(new ActionRow(action));
			default -> throw new IllegalArgumentException(entry.key());
		}
	}

	void addText(Component text, int color) {
		this.addEntry(new TextRow(text, color), TEXT_HEIGHT);
	}

	/** Shows the pending values after they changed outside of the controls. */
	void refresh() {
		this.children().forEach(Row::refresh);
	}

	@Override
	public int getRowWidth() {
		return this.width - 14;
	}

	@Override
	public int getRowLeft() {
		return this.getX() + 4;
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

	/** Other keys on the same key, except for conflicts between two defaults. */
	private static List<Component> conflicts(KeyOption option) {
		InputConstants.Key key = option.getPending();
		List<Component> conflicts = new ArrayList<>();
		boolean isDefault = key.equals(option.getDefault());
		if (!key.equals(InputConstants.UNKNOWN)) {
			for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
				if (other != option.getMapping() && other.saveString().equals(key.getName()) && !(isDefault && other.isDefault())) {
					conflicts.add(Component.translatable(other.getName()));
				}
			}
		}
		return conflicts;
	}

	private static List<FormattedCharSequence> entryTooltip(Font font, ConfigEntry entry) {
		List<FormattedCharSequence> lines = new ArrayList<>();
		lines.add(entry.name().getVisualOrderText());
		Component tooltip = entry.tooltip();
		if (tooltip != null) {
			lines.addAll(font.split(tooltip.copy().withStyle(ChatFormatting.GRAY), TOOLTIP_WIDTH));
		}
		return lines;
	}

	abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
		protected final List<AbstractWidget> widgets = new ArrayList<>();

		void refresh() {
		}

		protected int controlWidth() {
			return Math.clamp(this.getContentWidth() * 45L / 100, 80, 150);
		}

		protected void extractHover(GuiGraphicsExtractor graphics) {
			graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0x18FFFFFF);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return this.widgets;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return this.widgets;
		}
	}

	private final class OptionRow<T> extends Row {
		private final Option<T> option;
		private final AbstractWidget control;
		private final Button resetButton;

		OptionRow(Option<T> option) {
			this.option = option;
			this.control = this.createControl();
			this.resetButton = Button.builder(Component.literal("↺"), button -> {
				ConfigScreen.resetPending(option);
				this.refresh();
			}).size(RESET_WIDTH, 20).tooltip(Tooltip.create(Component.translatable("avies-waypoints.config.reset_option",
				option.valueText(option.getDefault()).copy().withStyle(ChatFormatting.YELLOW)))).build();
			this.widgets.add(this.control);
			this.widgets.add(this.resetButton);
			this.refresh();
		}

		private AbstractWidget createControl() {
			return switch (this.option) {
				case BooleanOption toggle -> this.button(() -> toggle.setPending(!toggle.getPending()));
				case EnumOption<?> choice -> this.button(choice::cyclePending);
				case KeyOption key -> this.button(() -> ConfigOptionList.this.screen.startCapture(key));
				case NumberOption<?> number when number.isSlider() -> new Slider(number);
				case NumberOption<?> number -> {
					EditBox box = new EditBox(ConfigOptionList.this.minecraft.font, 0, 0, 80, 18, this.option.name());
					box.setResponder(text -> box.setTextColor(number.parsePending(text) ? EditBox.DEFAULT_TEXT_COLOR : ERROR_COLOR));
					yield box;
				}
				default -> throw new IllegalArgumentException(this.option.key());
			};
		}

		private Button button(Runnable onPress) {
			return Button.builder(Component.empty(), button -> {
				onPress.run();
				this.refresh();
			}).build();
		}

		@Override
		void refresh() {
			switch (this.control) {
				case Slider slider -> slider.refresh();
				case EditBox box -> box.setValue(this.option.getPending().toString());
				default -> {
					this.control.setMessage(this.option.valueText(this.option.getPending()));
					if (this.option instanceof KeyOption key) {
						this.refreshKey(key);
					}
				}
			}
		}

		private void refreshKey(KeyOption key) {
			Component name = this.control.getMessage();
			List<Component> conflicts = conflicts(key);
			this.control.setTooltip(null);
			if (ConfigOptionList.this.screen.isCapturing(key)) {
				this.control.setMessage(Component.literal("> ")
					.append(name.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.UNDERLINE))
					.append(" <").withStyle(ChatFormatting.YELLOW));
			} else if (!conflicts.isEmpty()) {
				this.control.setMessage(Component.literal("[ ").append(name).append(" ]").withStyle(ChatFormatting.RED));
				this.control.setTooltip(Tooltip.create(Component.translatable("controls.keybinds.duplicateKeybinds",
					ComponentUtils.formatList(conflicts, Component.literal(", ")))));
			}
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			Font font = ConfigOptionList.this.minecraft.font;
			int left = this.getContentX();
			int right = this.getContentRight();
			int top = this.getY() + 2;
			int controlWidth = this.controlWidth();
			int controlX = right - RESET_WIDTH - 2 - controlWidth;
			boolean enabled = this.option.isEnabled();
			boolean dirty = this.option.isDirty();

			if (hovered) {
				this.extractHover(graphics);
			}
			if (dirty) {
				graphics.fill(left - 1, top + 3, left + 1, top + 17, ConfigScreen.ACCENT);
			}
			int color = !enabled ? 0xFF808080 : dirty ? 0xFFFFE08A : 0xFFFFFFFF;
			graphics.text(font, ConfigScreen.clip(font, this.option.name(), controlX - left - 8), left + 4, top + 6, color, true);

			this.control.active = enabled;
			if (this.control instanceof EditBox) {
				// Text fields look larger than buttons of the same size
				this.control.setRectangle(controlWidth - 2, 18, controlX + 1, top + 1);
			} else {
				this.control.setRectangle(controlWidth, 20, controlX, top);
			}
			this.resetButton.setPosition(right - RESET_WIDTH, top);
			this.resetButton.active = enabled && !this.option.getPending().equals(this.option.getDefault());
			this.control.extractRenderState(graphics, mouseX, mouseY, a);
			this.resetButton.extractRenderState(graphics, mouseX, mouseY, a);

			if (hovered && mouseX < controlX - 4) {
				graphics.setTooltipForNextFrame(font, this.tooltip(font, enabled), mouseX, mouseY);
			}
		}

		private List<FormattedCharSequence> tooltip(Font font, boolean enabled) {
			List<FormattedCharSequence> lines = entryTooltip(font, this.option);
			if (!enabled) {
				lines.addAll(font.split(Component.translatable("avies-waypoints.config.disabled").withStyle(ChatFormatting.DARK_GRAY), TOOLTIP_WIDTH));
			}
			Component defaultText = Component.literal(this.option.valueText(this.option.getDefault()).getString());
			lines.add(Component.translatable("avies-waypoints.config.default", defaultText).withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
			return lines;
		}
	}

	private static final class Slider extends AbstractSliderButton {
		private final NumberOption<?> option;

		Slider(NumberOption<?> option) {
			super(0, 0, 80, 20, Component.empty(), 0);
			this.option = option;
		}

		void refresh() {
			this.value = this.option.getSliderPosition();
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(pendingText(this.option));
		}

		@Override
		protected void applyValue() {
			this.option.setSliderPosition(this.value);
		}

		private static <T extends Number> Component pendingText(NumberOption<T> option) {
			return option.valueText(option.getPending());
		}
	}

	private final class ActionRow extends Row {
		private final ConfigEntry.Action action;
		private final Button button;

		ActionRow(ConfigEntry.Action action) {
			this.action = action;
			this.button = Button.builder(Component.translatable(action.translationKey() + ".button"), button -> action.action().accept(ConfigOptionList.this.screen::showResult)).build();
			this.widgets.add(this.button);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			Font font = ConfigOptionList.this.minecraft.font;
			int left = this.getContentX();
			int top = this.getY() + 2;
			int buttonWidth = this.controlWidth() + RESET_WIDTH + 2;
			int buttonX = this.getContentRight() - buttonWidth;
			if (hovered) {
				this.extractHover(graphics);
			}
			graphics.text(font, ConfigScreen.clip(font, this.action.name(), buttonX - left - 8), left + 4, top + 6, 0xFFFFFFFF, true);
			this.button.setRectangle(buttonWidth, 20, buttonX, top);
			this.button.extractRenderState(graphics, mouseX, mouseY, a);
			if (hovered && mouseX < buttonX - 4) {
				graphics.setTooltipForNextFrame(font, entryTooltip(font, this.action), mouseX, mouseY);
			}
		}
	}

	private final class TextRow extends Row {
		private final Component text;
		private final int color;

		TextRow(Component text, int color) {
			this.text = text;
			this.color = color;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
			graphics.text(ConfigOptionList.this.minecraft.font, this.text, this.getContentX() + 2, this.getY() + 5, this.color, true);
		}
	}
}
