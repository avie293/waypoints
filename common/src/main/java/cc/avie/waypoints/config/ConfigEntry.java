package cc.avie.waypoints.config;

import cc.avie.waypoints.AviesWaypoints;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** A row in the config screen. */
public interface ConfigEntry {
	String key();

	default String translationKey() {
		return "config." + AviesWaypoints.MOD_ID + "." + this.key();
	}

	default Component name() {
		return Component.translatable(this.translationKey());
	}

	default @Nullable Component tooltip() {
		String key = this.translationKey() + ".tooltip";
		return Language.getInstance().has(key) ? Component.translatable(key) : null;
	}

	/** A button that runs something instead of changing a setting. The action passes its result to the consumer, possibly later. */
	record Action(String key, Consumer<Consumer<Component>> action) implements ConfigEntry {
	}

	record Section(String key, ConfigEntry... entries) {
		public Component name() {
			return Component.translatable("config." + AviesWaypoints.MOD_ID + ".section." + this.key);
		}

		public boolean isDirty() {
			for (ConfigEntry entry : this.entries) {
				if (entry instanceof Option<?> option && option.isDirty()) {
					return true;
				}
			}
			return false;
		}
	}
}
