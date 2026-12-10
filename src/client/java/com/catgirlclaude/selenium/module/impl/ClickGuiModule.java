package com.catgirlclaude.selenium.module.impl;

import com.catgirlclaude.selenium.SeleniumClient;
import com.catgirlclaude.selenium.gui.ClickGuiScreen;
import com.catgirlclaude.selenium.module.Category;
import com.catgirlclaude.selenium.module.Module;
import com.catgirlclaude.selenium.module.setting.ActionSetting;
import com.catgirlclaude.selenium.module.setting.BooleanSetting;
import com.catgirlclaude.selenium.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Appearance and layout settings for the Selenium ClickGUI.
 */
public class ClickGuiModule extends Module {
	private final ModeSetting theme;
	private final BooleanSetting backgroundBlur;

	public ClickGuiModule() {
		super(
				"clickgui",
				"ClickGUI",
				"Customize ClickGUI appearance, accent theme, and panel layout.",
				Category.CLIENT,
				true,
				true,
				false
		);

		this.theme = addSetting(new ModeSetting(
				"theme",
				"Accent Theme",
				"Accent color palette used throughout the ClickGUI.",
				"Selenium Cyan",
				List.of("Selenium Cyan", "Sakura Pink", "Amethyst", "Emerald", "Amber")
		));

		this.backgroundBlur = addSetting(new BooleanSetting(
				"background_blur",
				"Background Blur",
				"Applies Minecraft's background blur behind the ClickGUI.",
				true
		));

		addSetting(new ActionSetting(
				"reset_layout",
				"Reset Panel Layout",
				"Resets ClickGUI panel positions back to default coordinates.",
				() -> {
					if (Minecraft.getInstance().gui.screen() instanceof ClickGuiScreen screen) {
						screen.resetPanelPositions();
					}
					SeleniumClient.getConfigManager().resetPanelLayouts();
					SeleniumClient.getConfigManager().save();
				}
		));
	}

	public int getAccentColor() {
		return switch (theme.getValue()) {
			case "Sakura Pink" -> 0xFFF472B6;
			case "Amethyst" -> 0xFFA855F7;
			case "Emerald" -> 0xFF34D399;
			case "Amber" -> 0xFFFBBF24;
			default -> 0xFF38BDF8;
		};
	}

	public boolean isBackgroundBlur() {
		return backgroundBlur.isEnabled();
	}
}
