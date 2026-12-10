package dev.catgirlclaude.selenium.module.impl;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.gui.ClickGuiScreen;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.Module;
import dev.catgirlclaude.selenium.module.setting.ActionSetting;
import dev.catgirlclaude.selenium.module.setting.BooleanSetting;
import dev.catgirlclaude.selenium.module.setting.ModeSetting;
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
				"Customize ClickGUI appearance, Jade palette variant, and layout.",
				Category.CLIENT,
				true,
				true,
				false
		);

		this.theme = addSetting(new ModeSetting(
				"theme",
				"Theme",
				"Color palette used by the ClickGUI.",
				"Jade",
				List.of("Jade", "Deep Jade", "Mint Jade", "Emerald")
		));

		this.backgroundBlur = addSetting(new BooleanSetting(
				"background_blur",
				"Blur",
				"Applies subtle background blur behind the ClickGUI.",
				true
		));

		addSetting(new ActionSetting(
				"reset_layout",
				"Reset Layout",
				"Resets ClickGUI panel positions to default compact coordinates.",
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
			case "Deep Jade" -> 0xFF1FA876;
			case "Mint Jade" -> 0xFF4ADEA8;
			case "Emerald" -> 0xFF34D399;
			default -> 0xFF2CC98E;
		};
	}

	public int getBorderColor() {
		return switch (theme.getValue()) {
			case "Deep Jade" -> 0xCC166549;
			case "Mint Jade" -> 0xCC2C8B69;
			case "Emerald" -> 0xCC1D7A57;
			default -> 0xCC1E6F52;
		};
	}

	public int getActiveRowColor() {
		return switch (theme.getValue()) {
			case "Deep Jade" -> 0xFF10241C;
			case "Mint Jade" -> 0xFF163027;
			case "Emerald" -> 0xFF122920;
			default -> 0xFF132A22;
		};
	}

	public boolean isBackgroundBlur() {
		return backgroundBlur.isEnabled();
	}
}
