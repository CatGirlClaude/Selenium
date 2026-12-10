package dev.catgirlclaude.selenium.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/**
 * Clickable action button inside a module's ClickGUI settings drawer.
 */
public class ActionSetting extends Setting<Boolean> {
	private final Runnable action;

	public ActionSetting(String id, String name, String description, Runnable action) {
		super(id, name, description, false);
		this.action = action;
	}

	public void trigger() {
		if (action != null) {
			action.run();
		}
	}

	@Override
	public JsonElement toJson() {
		return JsonNull.INSTANCE;
	}

	@Override
	public void fromJson(JsonElement element) {
		// Action buttons do not persist state.
	}
}
