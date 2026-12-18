package cc.avie.waypoints.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class BooleanOption extends Option<Boolean> {
	public BooleanOption(String key, boolean defaultValue) {
		super(key, defaultValue);
	}

	@Override
	public BooleanOption dependsOn(BooleanOption parent) {
		super.dependsOn(parent);
		return this;
	}

	@Override
	public Component valueText(Boolean value) {
		return CommonComponents.optionStatus(value).copy().withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.get());
	}

	@Override
	public void fromJson(JsonElement json) {
		this.set(json.getAsBoolean());
	}
}
