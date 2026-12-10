package dev.catgirlclaude.selenium.gui;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.config.ConfigManager;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.ModuleManager;
import dev.catgirlclaude.selenium.module.impl.ClickGuiModule;
import dev.catgirlclaude.selenium.module.impl.PromisingShovelModule;
import dev.catgirlclaude.selenium.util.TextUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Animated Jade-themed ClickGUI screen with drifting motes, live title preview card,
 * smooth open scaling, and custom Jade tooltips.
 */
public class ClickGuiScreen extends Screen {
	private static final int MOTE_COUNT = 26;

	private final List<ClickGuiPanel> panels = new ArrayList<>();
	private final List<JadeMote> motes = new ArrayList<>();
	private final long openedNanos = System.nanoTime();
	private long lastFrameNanos = System.nanoTime();

	private String activeTooltip = null;
	private float tooltipAlpha = 0.0f;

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

		Random rng = new Random(0x5E1E41L);
		for (int i = 0; i < MOTE_COUNT; i++) {
			motes.add(new JadeMote(
					rng.nextFloat(),
					rng.nextFloat(),
					0.018f + rng.nextFloat() * 0.032f,
					rng.nextFloat() * (float) (Math.PI * 2.0),
					0.25f + rng.nextFloat() * 0.55f,
					rng.nextFloat() > 0.65f ? 2 : 1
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
		// Dark obsidian scrim + subtle Jade bottom mist gradient
		g.fill(0, 0, this.width, this.height, 0x5E050907);
		g.fillGradient(0, this.height / 2, this.width, this.height, 0x00000000, 0x440D3324);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, Math.max(0.0005f, (now - lastFrameNanos) / 1_000_000_000.0f));
		lastFrameNanos = now;
		double timeSec = (now - openedNanos) / 1_000_000_000.0;
		float openT = GuiRenderUtils.easeOutCubic(Math.min(1.0f, (float) (timeSec / 0.17)));

		super.extractRenderState(g, mouseX, mouseY, partialTick);

		ClickGuiModule guiModule = SeleniumClient.getModuleManager().getClickGuiModule();
		int accent = guiModule.getAccentColor();
		int highlight = guiModule.getHighlightColor();
		int border = guiModule.getBorderColor();

		// Ambient drifting Jade motes behind panels
		if (guiModule.isParticlesEnabled()) {
			renderMotes(g, dt, timeSec, accent, highlight, openT);
		}

		// Open scale + fade animation around screen center
		float scale = 0.94f + 0.06f * openT;
		boolean scaled = openT < 0.998f;
		if (scaled) {
			g.pose().pushMatrix();
			g.pose().scaleAround(scale, scale, this.width / 2.0f, this.height / 2.0f);
		}

		String hoveredDesc = null;
		for (ClickGuiPanel panel : panels) {
			panel.render(g, this.font, mouseX, mouseY, guiModule, dt, timeSec, openT);
			if (panel.getHoveredDescription() != null) {
				hoveredDesc = panel.getHoveredDescription();
			}
		}

		if (guiModule.isLiveTitlePreview() && this.width >= 520) {
			renderLiveTitlePreviewCard(g, accent, highlight, border, timeSec, openT);
		}

		if (scaled) {
			g.pose().popMatrix();
		}

		// Sleek bottom-left brand pill
		renderFooterBadge(g, accent, highlight, border, timeSec, openT);

		// Custom Jade animated tooltip near cursor
		if (hoveredDesc != null && !hoveredDesc.isEmpty()) {
			activeTooltip = hoveredDesc;
			tooltipAlpha = GuiRenderUtils.approach(tooltipAlpha, 1.0f, 18.0f, dt);
		} else {
			tooltipAlpha = GuiRenderUtils.approach(tooltipAlpha, 0.0f, 20.0f, dt);
		}
		if (activeTooltip != null && tooltipAlpha > 0.04f) {
			renderCustomTooltip(g, activeTooltip, mouseX, mouseY, accent, border, tooltipAlpha * openT);
		}
	}

	private void renderMotes(GuiGraphicsExtractor g, float dt, double timeSec, int accent, int highlight, float openT) {
		for (JadeMote mote : motes) {
			mote.yNorm -= mote.speed * dt;
			if (mote.yNorm < -0.04f) {
				mote.yNorm = 1.04f;
			}
			float sway = (float) Math.sin(timeSec * 0.9 + mote.phase) * 0.012f;
			int px = Math.round((mote.xNorm + sway) * this.width);
			int py = Math.round(mote.yNorm * this.height);
			float pulse = (float) (0.55 + 0.45 * Math.sin(timeSec * 2.1 + mote.phase));
			float alpha = mote.alpha * pulse * openT;

			int col = GuiRenderUtils.scaleAlpha(GuiRenderUtils.lerpColor(accent, highlight, pulse), alpha);
			g.fill(px, py, px + mote.size, py + mote.size, col);
			if (mote.size > 1) {
				g.fill(px - 1, py - 1, px + mote.size + 1, py + mote.size + 1,
						GuiRenderUtils.scaleAlpha(accent, alpha * 0.28f));
			}
		}
	}

	private void renderLiveTitlePreviewCard(
			GuiGraphicsExtractor g,
			int accent,
			int highlight,
			int border,
			double timeSec,
			float openT
	) {
		PromisingShovelModule shovel = SeleniumClient.getModuleManager().getPromisingShovelModule();
		int cardW = 186;
		int cardH = 60;
		int cx = this.width - cardW - 14;
		int cy = 14;

		GuiRenderUtils.drawShadow(g, cx, cy, cardW, cardH, 3, openT);
		GuiRenderUtils.fillRoundedRect(g, cx, cy, cardW, cardH, 3, GuiRenderUtils.scaleAlpha(0xE6080D0B, openT));
		GuiRenderUtils.fillRoundedTopRect(g, cx, cy, cardW, 15, 3, GuiRenderUtils.scaleAlpha(0xF512231C, openT));
		GuiRenderUtils.drawAuroraBar(g, cx + 1, cy + 14, cardW - 2, 1,
				GuiRenderUtils.scaleAlpha(accent, openT * 0.85f),
				GuiRenderUtils.scaleAlpha(highlight, openT),
				timeSec + 0.7);

		g.text(this.font, "Title Preview", cx + 6, cy + 4, GuiRenderUtils.scaleAlpha(0xFFECFDF5, openT), true);
		String status = shovel.isEnabled() ? "ACTIVE" : "OFF";
		int statusCol = shovel.isEnabled() ? highlight : 0xFF60786D;
		g.text(this.font, status, cx + cardW - this.font.width(status) - 6, cy + 4,
				GuiRenderUtils.scaleAlpha(statusCol, openT), false);

		// Compute animated fadeIn -> stay -> fadeOut cycle in seconds
		float inSec = Math.max(0.0f, shovel.getFadeInTicks().getInt() / 20.0f);
		float staySec = Math.max(0.0f, shovel.getStayTicks().getInt() / 20.0f);
		float outSec = Math.max(0.0f, shovel.getFadeOutTicks().getInt() / 20.0f);
		float activeSec = Math.max(0.05f, inSec + staySec + outSec);
		float pauseSec = 0.5f;
		float totalCycle = activeSec + pauseSec;
		float cyclePos = (float) (timeSec % totalCycle);

		float titleAlpha;
		String phaseLabel;
		if (cyclePos < inSec && inSec > 0.0f) {
			titleAlpha = cyclePos / inSec;
			phaseLabel = "IN";
		} else if (cyclePos < inSec + staySec) {
			titleAlpha = 1.0f;
			phaseLabel = "STAY";
		} else if (cyclePos < activeSec && outSec > 0.0f) {
			titleAlpha = 1.0f - (cyclePos - inSec - staySec) / outSec;
			phaseLabel = "OUT";
		} else {
			titleAlpha = 0.0f;
			phaseLabel = "WAIT";
		}
		float effectiveAlpha = Math.max(0.08f, titleAlpha) * openT;

		String rawTitle = shovel.getTitleText().getValue();
		String rawSub = shovel.getSubtitleText().getValue();
		Component titleComp = rawTitle.isBlank() ? Component.literal(" ") : TextUtils.parseFormattedComponent(rawTitle);
		Component subComp = rawSub.isBlank() ? Component.empty() : TextUtils.parseFormattedComponent(rawSub);

		g.enableScissor(cx + 4, cy + 17, cx + cardW - 4, cy + cardH - 9);
		int titleY = rawSub.isBlank() ? cy + 28 : cy + 22;
		g.centeredText(this.font, titleComp, cx + cardW / 2, titleY, GuiRenderUtils.scaleAlpha(0xFFFFFFFF, effectiveAlpha));
		if (!rawSub.isBlank()) {
			g.centeredText(this.font, subComp, cx + cardW / 2, cy + 34, GuiRenderUtils.scaleAlpha(0xFFFFFFFF, effectiveAlpha));
		}
		g.disableScissor();

		// Bottom phase progress bar
		int barX = cx + 6;
		int barY = cy + cardH - 7;
		int barW = cardW - 12 - this.font.width(phaseLabel) - 5;
		g.fill(barX, barY + 2, barX + barW, barY + 4, GuiRenderUtils.scaleAlpha(0xFF13201B, openT));
		int fillW = Math.round(barW * Math.min(1.0f, cyclePos / activeSec));
		if (fillW > 0) {
			GuiRenderUtils.fillHorizontalGradient(g, barX, barY + 2, fillW, 2,
					GuiRenderUtils.scaleAlpha(accent, openT),
					GuiRenderUtils.scaleAlpha(highlight, openT));
		}
		g.text(this.font, phaseLabel, barX + barW + 5, barY - 1, GuiRenderUtils.scaleAlpha(0xFF6E8A7D, openT), false);

		GuiRenderUtils.drawRoundedOutline(g, cx, cy, cardW, cardH, 3, GuiRenderUtils.scaleAlpha(border, openT));
	}

	private void renderFooterBadge(GuiGraphicsExtractor g, int accent, int highlight, int border, double timeSec, float openT) {
		String brand = "SELENIUM";
		String hint = "  LMB Toggle  |  RMB Expand  |  Scroll Slider";
		int w = this.font.width(brand) + this.font.width(hint) + 12;
		int h = 15;
		int bx = 10;
		int by = this.height - h - 8;

		GuiRenderUtils.fillRoundedRect(g, bx, by, w, h, 3, GuiRenderUtils.scaleAlpha(0xCC080D0B, openT));
		GuiRenderUtils.drawRoundedOutline(g, bx, by, w, h, 3, GuiRenderUtils.scaleAlpha(border, openT * 0.8f));
		GuiRenderUtils.drawAuroraBar(g, bx + 2, by + h - 1, w - 4, 1,
				GuiRenderUtils.scaleAlpha(accent, openT * 0.7f),
				GuiRenderUtils.scaleAlpha(highlight, openT),
				timeSec);

		g.text(this.font, brand, bx + 6, by + 3, GuiRenderUtils.scaleAlpha(highlight, openT), true);
		g.text(this.font, hint, bx + 6 + this.font.width(brand), by + 3, GuiRenderUtils.scaleAlpha(0xFF7B9689, openT), false);
	}

	private void renderCustomTooltip(GuiGraphicsExtractor g, String text, int mouseX, int mouseY, int accent, int border, float alpha) {
		int padX = 6;
		int padY = 4;
		int tw = this.font.width(text) + padX * 2;
		int th = this.font.lineHeight + padY * 2;
		int tx = Math.min(this.width - tw - 6, mouseX + 10);
		int ty = Math.max(6, Math.min(this.height - th - 6, mouseY - th - 6));

		GuiRenderUtils.drawShadow(g, tx, ty, tw, th, 2, alpha);
		GuiRenderUtils.fillRoundedRect(g, tx, ty, tw, th, 2, GuiRenderUtils.scaleAlpha(0xEE080D0B, alpha));
		GuiRenderUtils.drawRoundedOutline(g, tx, ty, tw, th, 2, GuiRenderUtils.scaleAlpha(border, alpha));
		g.fill(tx + 2, ty + 2, tx + 3, ty + th - 2, GuiRenderUtils.scaleAlpha(accent, alpha));
		g.text(this.font, text, tx + padX + 1, ty + padY, GuiRenderUtils.scaleAlpha(0xFFECFDF5, alpha), false);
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

	private static final class JadeMote {
		final float xNorm;
		float yNorm;
		final float speed;
		final float phase;
		final float alpha;
		final int size;

		JadeMote(float xNorm, float yNorm, float speed, float phase, float alpha, int size) {
			this.xNorm = xNorm;
			this.yNorm = yNorm;
			this.speed = speed;
			this.phase = phase;
			this.alpha = alpha;
			this.size = size;
		}
	}
}
