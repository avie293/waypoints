package cc.avie.waypoints.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleFunction;
import java.util.function.Function;

/** A number, edited with a slider when it has a step and in a text field otherwise. */
public final class NumberOption<T extends Number> extends Option<T> {
	private final double min;
	private final double max;
	private final double step;
	private final DoubleFunction<T> fromDouble;
	private final Function<T, Component> text;

	private NumberOption(String key, T defaultValue, double min, double max, double step, DoubleFunction<T> fromDouble, Function<T, Component> text) {
		super(key, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
		this.fromDouble = fromDouble;
		this.text = text;
	}

	public static NumberOption<Integer> ofInt(String key, int defaultValue, int min, int max, int step, Function<Integer, Component> text) {
		return new NumberOption<>(key, defaultValue, min, max, step, value -> (int) Math.round(value), text);
	}

	/** Rounded to one decimal place. */
	public static NumberOption<Double> ofDouble(String key, double defaultValue, double min, double max, double step) {
		return new NumberOption<>(key, defaultValue, min, max, step, value -> Math.round(value * 10) / 10.0, value -> Component.literal(value.toString()));
	}

	@Override
	public NumberOption<T> dependsOn(BooleanOption parent) {
		super.dependsOn(parent);
		return this;
	}

	public boolean isSlider() {
		return this.step > 0;
	}

	/** Position of the pending value on the slider, from 0 to 1. */
	public double getSliderPosition() {
		return (this.getPending().doubleValue() - this.min) / (this.max - this.min);
	}

	public void setSliderPosition(double position) {
		double steps = Math.round(position * (this.max - this.min) / this.step);
		this.setPending(this.fromDouble.apply(Math.min(this.min + steps * this.step, this.max)));
	}

	/** False when the text is not a number in the range. */
	public boolean parsePending(String text) {
		try {
			double value = Double.parseDouble(text.trim());
			if (value >= this.min && value <= this.max) {
				this.setPending(this.fromDouble.apply(value));
				return true;
			}
		} catch (NumberFormatException ignored) {
		}
		return false;
	}

	@Override
	public Component valueText(T value) {
		return this.text.apply(value);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(this.get());
	}

	@Override
	public void fromJson(JsonElement json) {
		this.set(this.fromDouble.apply(Math.clamp(json.getAsDouble(), this.min, this.max)));
	}
}
