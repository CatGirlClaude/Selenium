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
 * Appearance, visual effects, and layout settings for the Selenium ClickGUI.
 */
public class ClickGuiModule extends Module {
	private final ModeSetting theme;
	private final BooleanSetting backgroundBlur;
	private final BooleanSetting particles;
	private final BooleanSetting liveTitlePreview;

	public ClickGuiModule() {
		super(
				"clickgui",
				"ClickGUI",
				"Customize ClickGUI Jade palette, backdrop effects, and panel layout.",
				Category.CLIENT,
				true,
				true,
				false
		);

		this.theme = addSetting(new ModeSetting(
				"theme",
				"Theme",
				"Jade color palette variant used by the ClickGUI.",
				"Jade",
				List.of("Jade", "Deep Jade", "Mint Jade", "Emerald")
		));

		this.backgroundBlur = addSetting(new BooleanSetting(
				"background_blur",
				"Blur",
				"Applies background blur behind the ClickGUI.",
				true
		));

		this.particles = addSetting(new BooleanSetting(
				"particles",
				"Jade Motes",
				"Renders drifting ambient Jade motes in the background.",
				true
		));

		this.liveTitlePreview = addSetting(new BooleanSetting(
				"live_preview",
				"Title Card",
				"Shows a live animated title preview card in the corner.",
				true
		));

		addSetting(new ActionSetting(
				"reset_layout",
				"Reset Layout",
				"Resets ClickGUI panel positions to default coordinates.",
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

	public int getHighlightColor() {
		return switch (theme.getValue()) {
			case "Deep Jade" -> 0xFF5EEAD4;
			case "Mint Jade" -> 0xFFA7F3D0;
			case "Emerald" -> 0xFF6EE7B7;
			default -> 0xFF7AF5C8;
		};
	}

	public int getBorderColor() {
		return switch (theme.getValue()) {
			case "Deep Jade" -> 0xCC18684B;
			case "Mint Jade" -> 0xCC2E9671;
			case "Emerald" -> 0xCC1F805C;
			default -> 0xCC227B5A;
		};
	}

	public int getActiveRowColor() {
		return switch (theme.getValue()) {
			case "Deep Jade" -> 0xCC112A20;
			case "Mint Jade" -> 0xCC18382D;
			case "Emerald" -> 0xCC142E24;
			default -> 0xCC143227;
		};
	}

	public boolean isBackgroundBlur() {
		return backgroundBlur.isEnabled();
	}

	public boolean isParticlesEnabled() {
		return particles.isEnabled();
	}

	public boolean isLiveTitlePreview() {
		return liveTitlePreview.isEnabled();
	}
}
