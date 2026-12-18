package cc.avie.waypoints.config;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Edits a key mapping, which Minecraft stores itself. */
public final class KeyOption extends Option<InputConstants.Key> {
	private final KeyMapping mapping;

	public KeyOption(String key, KeyMapping mapping) {
		super(key, mapping.getDefaultKey());
		this.mapping = mapping;
	}

	public KeyMapping getMapping() {
		return this.mapping;
	}

	/** Not cached, the key can also be changed in the controls screen. */
	@Override
	public InputConstants.Key get() {
		return InputConstants.getKey(this.mapping.saveString());
	}

	@Override
	public void set(InputConstants.Key value) {
		super.set(value);
		this.mapping.setKey(value);
	}

	@Override
	public Component valueText(InputConstants.Key value) {
		return value.getDisplayName();
	}

	@Override
	public @Nullable JsonElement toJson() {
		return null;
	}

	@Override
	public void fromJson(JsonElement json) {
	}
}
