package com.catgirlclaude.selenium.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class IntSetting extends Setting<Integer> {
	private final int min;
	private final int max;
	private final String unit;

	public IntSetting(String id, String name, String description, int defaultValue, int min, int max, String unit) {
		super(id, name, description, defaultValue);
		this.min = min;
		this.max = max;
		this.unit = unit == null ? "" : unit;
	}

	public int getMin() {
		return min;
	}

	public int getMax() {
		return max;
	}

	public String getUnit() {
		return unit;
	}

	public int getInt() {
		return getValue();
	}

	@Override
	protected Integer coerce(Integer rawValue) {
		if (rawValue == null) {
			return defaultValue;
		}
		return Math.max(min, Math.min(max, rawValue));
	}

	public double getNormalized() {
		if (max <= min) {
			return 0.0;
		}
		return (double) (getInt() - min) / (double) (max - min);
	}

	public void setFromNormalized(double ratio) {
		double clamped = Math.max(0.0, Math.min(1.0, ratio));
		int next = (int) Math.round(min + clamped * (max - min));
		setValue(next);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getInt());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			setValue(element.getAsInt());
		}
	}
}
