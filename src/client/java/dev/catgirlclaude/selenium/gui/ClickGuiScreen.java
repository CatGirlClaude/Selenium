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
 * Compact Jade-themed ClickGUI screen for Selenium.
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
		g.fill(0, 0, this.width, this.height, 0x58060A08);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);

		ClickGuiModule guiModule = SeleniumClient.getModuleManager().getClickGuiModule();
		int accent = guiModule.getAccentColor();

		String hoveredDesc = null;
		for (ClickGuiPanel panel : panels) {
			panel.render(g, this.font, mouseX, mouseY, guiModule, tickCount);
			if (panel.getHoveredDescription() != null) {
				hoveredDesc = panel.getHoveredDescription();
			}
		}

		// Subtle compact footer watermark in bottom-left
		String brand = "Selenium";
		String controls = "  LMB Toggle | RMB Settings | Scroll Adjust";
		int footerY = this.height - 13;
		g.text(this.font, brand, 6, footerY, accent, true);
		g.text(this.font, controls, 6 + this.font.width(brand), footerY, 0xFF60786D, false);

		if (hoveredDesc != null && !hoveredDesc.isEmpty()) {
			g.setTooltipForNextFrame(this.font, Component.literal(hoveredDesc), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = panels.size() - 1; i >= 0; i--) {
			ClickGuiPanel panel = panels.get(i);
			if (panel.mouseClicked(event, this.font)) {
				for (ClickGuiPanel other : panels) {
					if (other != panel) {
						other.clearFocus();
					}
				}
				panels.remove(i);
				panels.add(panel);
				return true;
			}
		}

		for (ClickGuiPanel panel : panels) {
			panel.clearFocus();
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		boolean shiftDown = this.minecraft != null && this.minecraft.hasShiftDown();
		for (int i = panels.size() - 1; i >= 0; i--) {
			if (panels.get(i).mouseScrolled(mouseX, mouseY, scrollY, shiftDown)) {
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
