package dev.catgirlclaude.selenium.config;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.Module;
import dev.catgirlclaude.selenium.module.ModuleManager;
import dev.catgirlclaude.selenium.module.setting.ActionSetting;
import dev.catgirlclaude.selenium.module.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Persists module states, settings, and ClickGUI panel positions to config/selenium.json.
 */
public class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path configPath;
	private final ModuleManager moduleManager;
	private final Map<Category, PanelState> panelStates = new EnumMap<>(Category.class);

	public ConfigManager(ModuleManager moduleManager) {
		this.moduleManager = moduleManager;
		this.configPath = FabricLoader.getInstance().getConfigDir().resolve("selenium.json");
		resetPanelLayouts();
	}

	public void resetPanelLayouts() {
		int startX = 14;
		int startY = 32;
		int spacing = 176;
		int index = 0;
		for (Category category : Category.values()) {
			panelStates.put(category, new PanelState(startX + index * spacing, startY, false));
			index++;
		}
	}

	public PanelState getPanelState(Category category) {
		return panelStates.computeIfAbsent(category, c -> new PanelState(28, 44, false));
	}

	public void load() {
		if (!Files.exists(configPath)) {
			save();
			return;
		}
		try {
			String raw = Files.readString(configPath, StandardCharsets.UTF_8);
			JsonElement parsed = JsonParser.parseString(raw);
			if (!parsed.isJsonObject()) {
				return;
			}
			JsonObject root = parsed.getAsJsonObject();

			if (root.has("panels") && root.get("panels").isJsonObject()) {
				JsonObject panelsObj = root.getAsJsonObject("panels");
				for (Category category : Category.values()) {
					if (panelsObj.has(category.name()) && panelsObj.get(category.name()).isJsonObject()) {
						JsonObject pObj = panelsObj.getAsJsonObject(category.name());
						PanelState state = getPanelState(category);
						if (pObj.has("x")) state.x = pObj.get("x").getAsInt();
						if (pObj.has("y")) state.y = pObj.get("y").getAsInt();
						if (pObj.has("collapsed")) state.collapsed = pObj.get("collapsed").getAsBoolean();
					}
				}
			}

			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject modulesObj = root.getAsJsonObject("modules");
				for (Module module : moduleManager.getModules()) {
					if (!modulesObj.has(module.getId()) || !modulesObj.get(module.getId()).isJsonObject()) {
						continue;
					}
					JsonObject mObj = modulesObj.getAsJsonObject(module.getId());
					if (module.isToggleable() && mObj.has("enabled") && mObj.get("enabled").isJsonPrimitive()) {
						module.setEnabled(mObj.get("enabled").getAsBoolean());
					}
					if (mObj.has("expanded") && mObj.get("expanded").isJsonPrimitive()) {
						module.setExpanded(mObj.get("expanded").getAsBoolean());
					}
					if (mObj.has("favorite") && mObj.get("favorite").isJsonPrimitive()) {
						module.setFavorite(mObj.get("favorite").getAsBoolean());
					}
					if (mObj.has("settings") && mObj.get("settings").isJsonObject()) {
						JsonObject settingsObj = mObj.getAsJsonObject("settings");
						for (Setting<?> setting : module.getSettings()) {
							if (setting instanceof ActionSetting) {
								continue;
							}
							if (settingsObj.has(setting.getId())) {
								setting.fromJson(settingsObj.get(setting.getId()));
							}
						}
					}
				}
			}
		} catch (Exception e) {
			SeleniumClient.LOGGER.warn("Failed to load config from {}", configPath, e);
		}
	}

	public void save() {
		JsonObject root = new JsonObject();

		JsonObject panelsObj = new JsonObject();
		for (Category category : Category.values()) {
			PanelState state = getPanelState(category);
			JsonObject pObj = new JsonObject();
			pObj.addProperty("x", state.x);
			pObj.addProperty("y", state.y);
			pObj.addProperty("collapsed", state.collapsed);
			panelsObj.add(category.name(), pObj);
		}
		root.add("panels", panelsObj);

		JsonObject modulesObj = new JsonObject();
		for (Module module : moduleManager.getModules()) {
			JsonObject mObj = new JsonObject();
			if (module.isToggleable()) {
				mObj.addProperty("enabled", module.isEnabled());
			}
			mObj.addProperty("expanded", module.isExpanded());
			mObj.addProperty("favorite", module.isFavorite());
			JsonObject settingsObj = new JsonObject();
			for (Setting<?> setting : module.getSettings()) {
				if (setting instanceof ActionSetting) {
					continue;
				}
				settingsObj.add(setting.getId(), setting.toJson());
			}
			mObj.add("settings", settingsObj);
			modulesObj.add(module.getId(), mObj);
		}
		root.add("modules", modulesObj);

		try {
			Files.createDirectories(configPath.getParent());
			Files.writeString(configPath, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (IOException e) {
			SeleniumClient.LOGGER.warn("Failed to save config to {}", configPath, e);
		}
	}

	public static final class PanelState {
		public int x;
		public int y;
		public boolean collapsed;

		public PanelState(int x, int y, boolean collapsed) {
			this.x = x;
			this.y = y;
			this.collapsed = collapsed;
		}
	}
}
