package cc.avie.waypoints.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class EnumOption<E extends Enum<E>> extends Option<E> {
	public EnumOption(String key, E defaultValue) {
		super(key, defaultValue);
	}

	@Override
	public EnumOption<E> dependsOn(BooleanOption parent) {
		super.dependsOn(parent);
		return this;
	}

	public void cyclePending() {
		E[] values = this.getDefault().getDeclaringClass().getEnumConstants();
		this.setPending(values[(this.getPending().ordinal() + 1) % values.length]);
	}

	@Override
	public Component valueText(E value) {
		return Component.translatable(this.translationKey() + "." + value.name().toLowerCase(Locale.ROOT));
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.get().name());
	}

	@Override
	public void fromJson(JsonElement json) {
		this.set(Enum.valueOf(this.getDefault().getDeclaringClass(), json.getAsString()));
	}
}
