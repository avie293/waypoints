package cc.avie.waypoints.config;

import com.google.gson.JsonElement;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A setting with its saved value and the pending value, which is edited in the config screen until it is saved. */
public abstract class Option<T> implements ConfigEntry {
	private final String key;
	private final T defaultValue;
	private T value;
	private T pending;
	private @Nullable BooleanOption parent;

	protected Option(String key, T defaultValue) {
		this.key = key;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
		this.pending = defaultValue;
	}

	@Override
	public String key() {
		return this.key;
	}

	public T get() {
		return this.value;
	}

	public void set(T value) {
		this.value = value;
		this.pending = value;
	}

	public T getDefault() {
		return this.defaultValue;
	}

	public T getPending() {
		return this.pending;
	}

	public void setPending(T pending) {
		this.pending = pending;
	}

	public boolean isDirty() {
		return !this.pending.equals(this.get());
	}

	public void commit() {
		this.set(this.pending);
	}

	public void discard() {
		this.pending = this.get();
	}

	/** Only enabled while the given option is on. */
	public Option<T> dependsOn(BooleanOption parent) {
		this.parent = parent;
		return this;
	}

	public boolean isEnabled() {
		return this.parent == null || this.parent.getPending();
	}

	public abstract Component valueText(T value);

	/** Null when the option is not stored in the config file. */
	public abstract @Nullable JsonElement toJson();

	/** Throws a {@link RuntimeException} when the value is invalid. */
	public abstract void fromJson(JsonElement json);
}
