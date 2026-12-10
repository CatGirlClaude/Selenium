package dev.catgirlclaude.selenium.gui;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.config.ConfigManager;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.ModuleManager;
import dev.catgirlclaude.selenium.module.impl.ClickGuiModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Main ClickGUI screen for Selenium.
 */
public class ClickGuiScreen extends Screen {
	private final List<ClickGuiPanel> panels = new ArrayList<>();
	private long tickCount = 0;

	public ClickGuiScreen() {
		super(Component.literal("Selenium ClickGUI"));
		ModuleManager moduleManager = SeleniumClient.getModuleManager();
		ConfigManager configManager = SeleniumClient.getConfigManager();
		for (Category category : Category.values()) {
			panels.add(new ClickGuiPanel(
					category,
					moduleManager.getModulesByCategory(category),
					configManager.getPanelState(category)
			));
		}
	}

	@Override
	protected void init() {
		super.init();
		for (ClickGuiPanel panel : panels) {
			panel.clampToScreen(this.width, this.height);
		}
	}

	@Override
	public void tick() {
		super.tick();
		tickCount++;
	}

	public void resetPanelPositions() {
		SeleniumClient.getConfigManager().resetPanelLayouts();
		for (ClickGuiPanel panel : panels) {
			panel.clampToScreen(this.width, this.height);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		ClickGuiModule guiModule = SeleniumClient.getModuleManager().getClickGuiModule();
		if (guiModule.isBackgroundBlur()) {
			this.extractBlurredBackground(g);
		}
		g.fill(0, 0, this.width, this.height, 0x68090B12);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);

		int accent = SeleniumClient.getModuleManager().getClickGuiModule().getAccentColor();

		// Top bar
		g.fill(0, 0, this.width, 22, 0xE00D1018);
		g.fill(0, 21, this.width, 22, accent);
		g.text(this.font, "SELENIUM", 10, 7, accent, true);
		g.text(this.font, "Hypixel SkyBlock 26.2", 14 + this.font.width("SELENIUM"), 7, 0xFF9CA3AF, false);

		String hint = "Drag headers | LClick: Toggle | RClick: Expand | ESC: Close";
		int hintW = this.font.width(hint);
		if (this.width > hintW + 180) {
			g.text(this.font, hint, this.width - hintW - 10, 7, 0xFF6B7280, false);
		}

		// Render panels in list order (top-most is last)
		String hoveredDesc = null;
		for (ClickGuiPanel panel : panels) {
			panel.render(g, this.font, mouseX, mouseY, accent, tickCount);
			if (panel.getHoveredDescription() != null) {
				hoveredDesc = panel.getHoveredDescription();
			}
		}

		if (hoveredDesc != null && !hoveredDesc.isEmpty()) {
			g.setTooltipForNextFrame(this.font, Component.literal(hoveredDesc), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// Iterate front-to-back (end of list is top-most)
		for (int i = panels.size() - 1; i >= 0; i--) {
			ClickGuiPanel panel = panels.get(i);
			if (panel.mouseClicked(event, this.font)) {
				// Clear focus on other panels
				for (ClickGuiPanel other : panels) {
					if (other != panel) {
						other.clearFocus();
					}
				}
				// Bring clicked panel to front
				panels.remove(i);
				panels.add(panel);
				return true;
			}
		}

		// Clicked empty background -> unfocus any text input
		for (ClickGuiPanel panel : panels) {
			panel.clearFocus();
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		for (int i = panels.size() - 1; i >= 0; i--) {
			if (panels.get(i).mouseDragged(event, this.width, this.height)) {
				return true;
			}
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = false;
		for (int i = panels.size() - 1; i >= 0; i--) {
			if (panels.get(i).mouseReleased(event)) {
				handled = true;
			}
		}
		return handled || super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		for (int i = panels.size() - 1; i >= 0; i--) {
			if (panels.get(i).hasFocusedTextInput()) {
				return panels.get(i).keyPressed(event, this.minecraft);
			}
		}
		if (SeleniumClient.getOpenGuiKeyMapping().matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		for (int i = panels.size() - 1; i >= 0; i--) {
			if (panels.get(i).hasFocusedTextInput()) {
				return panels.get(i).charTyped(event);
			}
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		for (ClickGuiPanel panel : panels) {
			panel.clearFocus();
		}
		SeleniumClient.getConfigManager().save();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(null);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
