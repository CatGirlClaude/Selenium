package dev.catgirlclaude.selenium.module;

import dev.catgirlclaude.selenium.module.setting.Setting;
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
	private boolean favorite;

	protected Module(String id, String name, String description, Category category, boolean defaultEnabled, boolean defaultExpanded, boolean toggleable) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled;
		this.expanded = defaultExpanded;
		this.toggleable = toggleable;
		this.favorite = false;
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

	public boolean isFavorite() {
		return favorite;
	}

	public void setFavorite(boolean favorite) {
		this.favorite = favorite;
	}

	public void toggleFavorite() {
		this.favorite = !this.favorite;
	}

	public boolean matchesSearch(String query) {
		if (query == null || query.isBlank()) {
			return true;
		}
		String q = query.trim().toLowerCase(java.util.Locale.ROOT);
		if (name.toLowerCase(java.util.Locale.ROOT).contains(q)
				|| description.toLowerCase(java.util.Locale.ROOT).contains(q)
				|| category.getDisplayName().toLowerCase(java.util.Locale.ROOT).contains(q)) {
			return true;
		}
		for (Setting<?> setting : settings) {
			if (setting.getName().toLowerCase(java.util.Locale.ROOT).contains(q)) {
				return true;
			}
		}
		return false;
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
