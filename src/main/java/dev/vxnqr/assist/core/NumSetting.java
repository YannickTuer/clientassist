package dev.vxnqr.assist.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumSetting extends Setting<Double> {
	public final double min, max, step;

	public NumSetting(String name, double def, double min, double max, double step) {
		super(name, def);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	@Override
	public void set(Double v) {
		double x = v;
		if (step > 0) {
			x = Math.round((x - min) / step) * step + min;
		}
		value = Math.max(min, Math.min(max, x));
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public float getFloat() {
		return value.floatValue();
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement e) {
		set(e.getAsDouble());
	}
}
