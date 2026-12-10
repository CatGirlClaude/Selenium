package com.catgirlclaude.selenium.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class StringSetting extends Setting<String> {
	private final int maxLength;

	public StringSetting(String id, String name, String description, String defaultValue, int maxLength) {
		super(id, name, description, defaultValue);
		this.maxLength = maxLength;
	}

	public int getMaxLength() {
		return maxLength;
	}

	@Override
	protected String coerce(String rawValue) {
		if (rawValue == null) {
			return defaultValue;
		}
		if (rawValue.length() > maxLength) {
			return rawValue.substring(0, maxLength);
		}
		return rawValue;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(getValue());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			setValue(element.getAsString());
		}
	}
}
