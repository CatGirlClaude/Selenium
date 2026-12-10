package dev.catgirlclaude.selenium.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String id, String name, String description, String defaultValue, List<String> modes) {
		super(id, name, description, defaultValue);
		this.modes = List.copyOf(modes);
	}

	public List<String> getModes() {
		return modes;
	}

	public void cycle(boolean backwards) {
		if (modes.isEmpty()) {
			return;
		}
		int idx = modes.indexOf(getValue());
		if (idx < 0) {
			idx = 0;
		}
		int next = backwards
				? (idx - 1 + modes.size()) % modes.size()
				: (idx + 1) % modes.size();
		setValue(modes.get(next));
	}

	@Override
	protected String coerce(String rawValue) {
		if (rawValue != null && modes.contains(rawValue)) {
			return rawValue;
		}
		return defaultValue;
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
