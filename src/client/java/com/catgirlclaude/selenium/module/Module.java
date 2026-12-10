package com.catgirlclaude.selenium.module;

import com.catgirlclaude.selenium.module.setting.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;

public abstract class Module {
	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final boolean toggleable;
	private final List<Setting<?>> settings = new ArrayList<>();

	private boolean enabled;
	private boolean expanded;

	protected Module(String id, String name, String description, Category category, boolean defaultEnabled, boolean defaultExpanded, boolean toggleable) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled;
		this.expanded = defaultExpanded;
		this.toggleable = toggleable;
	}

	protected <S extends Setting<?>> S addSetting(S setting) {
		this.settings.add(setting);
		return setting;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public boolean isToggleable() {
		return toggleable;
	}

	public boolean isEnabled() {
		return !toggleable || enabled;
	}

	public void setEnabled(boolean enabled) {
		if (!toggleable || this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public void toggle() {
		if (toggleable) {
			setEnabled(!enabled);
		}
	}

	public boolean isExpanded() {
		return expanded;
	}

	public void setExpanded(boolean expanded) {
		this.expanded = expanded;
	}

	public void toggleExpanded() {
		this.expanded = !this.expanded;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public Setting<?> getSettingById(String id) {
		for (Setting<?> setting : settings) {
			if (setting.getId().equals(id)) {
				return setting;
			}
		}
		return null;
	}

	public void onEnable() {}

	public void onDisable() {}

	public void onTick(Minecraft mc) {}
}
