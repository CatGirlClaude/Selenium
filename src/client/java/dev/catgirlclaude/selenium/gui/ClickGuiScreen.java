package dev.catgirlclaude.selenium.gui;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.config.ConfigManager;
import dev.catgirlclaude.selenium.config.ConfigManager.PanelState;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.ModuleManager;
import dev.catgirlclaude.selenium.module.impl.ClickGuiModule;
import com.mojang.blaze3d.platform.InputConstants;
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
 * Compact Jade-themed ClickGUI screen with section tabs, module favorites,
 * and an instant bottom-center magical search prompt.
 */
public class ClickGuiScreen extends Screen {
	private static final int MOTE_COUNT = 26;
	private static final int SEARCH_HEIGHT = 17;
	private static final int SECTION_BAR_Y = 8;
	private static final int SECTION_BAR_H = 16;

	private enum GuiSection {
		MODULES("Modules", "Browse and configure SkyBlock & client modules"),
		FAVORITES("Favorites", "Quick view of your starred favorite modules"),
		PRESETS("Config Presets", "Placeholder section for saving and switching config presets"),
		HUD("HUD", "Placeholder section for dragging and customizing HUD overlays");

		final String label;
		final String tooltip;

		GuiSection(String label, String tooltip) {
			this.label = label;
			this.tooltip = tooltip;
		}
	}

	private final List<ClickGuiPanel> panels = new ArrayList<>();
	private final ClickGuiPanel favoritesPanel;
	private final List<JadeMote> motes = new ArrayList<>();
	private final List<SearchChar> searchChars = new ArrayList<>();

	private final long openedNanos = System.nanoTime();
	private long lastFrameNanos = System.nanoTime();

	private GuiSection activeSection = GuiSection.MODULES;
	private float sectionHighlightX = -1.0f;
	private float sectionHighlightW = -1.0f;
	private float searchFocusAnim = 0.0f;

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

		this.favoritesPanel = new ClickGuiPanel(
				"Favorites",
				null,
				true,
				moduleManager.getModules(),
				new PanelState(14, 32, false)
		);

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
		favoritesPanel.clampToScreen(this.width, this.height);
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

		if (guiModule.isParticlesEnabled()) {
			renderMotes(g, dt, timeSec, accent, highlight, openT);
		}

		float scale = 0.94f + 0.06f * openT;
		boolean scaled = openT < 0.998f;
		if (scaled) {
			g.pose().pushMatrix();
			g.pose().scaleAround(scale, scale, this.width / 2.0f, this.height / 2.0f);
		}

		String hoveredDesc = renderSectionBar(g, mouseX, mouseY, accent, highlight, border, dt, timeSec, openT);
		String searchQuery = getSearchQuery();

		switch (activeSection) {
			case MODULES -> {
				for (ClickGuiPanel panel : panels) {
					panel.render(g, this.font, mouseX, mouseY, guiModule, searchQuery, dt, timeSec, openT);
					if (panel.getHoveredDescription() != null) {
						hoveredDesc = panel.getHoveredDescription();
					}
				}
			}
			case FAVORITES -> {
				favoritesPanel.render(g, this.font, mouseX, mouseY, guiModule, searchQuery, dt, timeSec, openT);
				if (favoritesPanel.getHoveredDescription() != null) {
					hoveredDesc = favoritesPanel.getHoveredDescription();
				}
			}
			case PRESETS -> renderPlaceholderSection(
					g,
					"Config Presets",
					"Save, switch, and share Hypixel SkyBlock module presets.",
					List.of("Default  (config/selenium.json)", "Mining / Powder", "Slayer / Diana"),
					accent,
					highlight,
					border,
					timeSec,
					openT
			);
			case HUD -> renderPlaceholderSection(
					g,
					"HUD Editor",
					"Drag, scale, and configure on-screen SkyBlock overlays.",
					List.of("Shovel Block Counter", "Compact Alert Banner", "Active Timers"),
					accent,
					highlight,
					border,
					timeSec,
					openT
			);
		}

		// Magical bottom-center search prompt
		String searchHover = renderSearchPrompt(g, mouseX, mouseY, accent, highlight, border, dt, now, timeSec, openT);
		if (searchHover != null) {
			hoveredDesc = searchHover;
		}

		if (scaled) {
			g.pose().popMatrix();
		}

		renderFooterBadge(g, accent, highlight, border, timeSec, openT);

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

	private String renderSectionBar(
			GuiGraphicsExtractor g,
			int mouseX,
			int mouseY,
			int accent,
			int highlight,
			int border,
			float dt,
			double timeSec,
			float openT
	) {
		int[] tabWidths = new int[GuiSection.values().length];
		int totalW = 4;
		for (int i = 0; i < GuiSection.values().length; i++) {
			tabWidths[i] = this.font.width(GuiSection.values()[i].label) + 12;
			totalW += tabWidths[i] + (i < GuiSection.values().length - 1 ? 2 : 0);
		}
		totalW += 4;

		int barX = (this.width - totalW) / 2;
		int barY = SECTION_BAR_Y;

		GuiRenderUtils.drawShadow(g, barX, barY, totalW, SECTION_BAR_H, 3, openT);
		GuiRenderUtils.fillRoundedRect(g, barX, barY, totalW, SECTION_BAR_H, 3, GuiRenderUtils.scaleAlpha(0xE6080D0B, openT));
		GuiRenderUtils.drawRoundedOutline(g, barX, barY, totalW, SECTION_BAR_H, 3, GuiRenderUtils.scaleAlpha(border, openT));

		// Find active tab target bounds
		int curX = barX + 4;
		int targetX = curX;
		int targetW = tabWidths[0];
		for (int i = 0; i < GuiSection.values().length; i++) {
			if (GuiSection.values()[i] == activeSection) {
				targetX = curX;
				targetW = tabWidths[i];
				break;
			}
			curX += tabWidths[i] + 2;
		}
		if (sectionHighlightX < 0) {
			sectionHighlightX = targetX;
			sectionHighlightW = targetW;
		} else {
			sectionHighlightX = GuiRenderUtils.approach(sectionHighlightX, targetX, 20.0f, dt);
			sectionHighlightW = GuiRenderUtils.approach(sectionHighlightW, targetW, 20.0f, dt);
		}

		// Sliding active Jade tab pill
		int pillX = Math.round(sectionHighlightX);
		int pillW = Math.round(sectionHighlightW);
		GuiRenderUtils.fillRoundedRect(g, pillX, barY + 2, pillW, SECTION_BAR_H - 4, 2,
				GuiRenderUtils.scaleAlpha(GuiRenderUtils.withAlpha(accent, 0x38), openT));
		GuiRenderUtils.drawRoundedOutline(g, pillX, barY + 2, pillW, SECTION_BAR_H - 4, 2,
				GuiRenderUtils.scaleAlpha(accent, openT * 0.75f));
		GuiRenderUtils.drawAuroraBar(g, pillX + 2, barY + SECTION_BAR_H - 2, Math.max(1, pillW - 4), 1,
				GuiRenderUtils.scaleAlpha(accent, openT),
				GuiRenderUtils.scaleAlpha(highlight, openT),
				timeSec);

		String hoveredTooltip = null;
		curX = barX + 4;
		for (int i = 0; i < GuiSection.values().length; i++) {
			GuiSection sec = GuiSection.values()[i];
			int tw = tabWidths[i];
			boolean hovered = mouseX >= curX && mouseX < curX + tw && mouseY >= barY && mouseY < barY + SECTION_BAR_H;
			if (hovered) {
				hoveredTooltip = sec.tooltip;
			}
			boolean active = sec == activeSection;
			int textCol = active ? 0xFFECFDF5 : (hovered ? highlight : 0xFF8AA599);
			g.centeredText(this.font, sec.label, curX + tw / 2, barY + 4, GuiRenderUtils.scaleAlpha(textCol, openT));
			curX += tw + 2;
		}

		return hoveredTooltip;
	}

	private void renderPlaceholderSection(
			GuiGraphicsExtractor g,
			String title,
			String subtitle,
			List<String> previewItems,
			int accent,
			int highlight,
			int border,
			double timeSec,
			float openT
	) {
		int cardW = 248;
		int cardH = 38 + previewItems.size() * 16 + 10;
		int cx = (this.width - cardW) / 2;
		int cy = 44;

		GuiRenderUtils.drawShadow(g, cx, cy, cardW, cardH, 3, openT);
		GuiRenderUtils.fillRoundedRect(g, cx, cy, cardW, cardH, 3, GuiRenderUtils.scaleAlpha(0xE6080D0B, openT));
		GuiRenderUtils.fillRoundedTopRect(g, cx, cy, cardW, 18, 3, GuiRenderUtils.scaleAlpha(0xF512231C, openT));
		GuiRenderUtils.drawAuroraBar(g, cx + 1, cy + 17, cardW - 2, 1,
				GuiRenderUtils.scaleAlpha(accent, openT * 0.85f),
				GuiRenderUtils.scaleAlpha(highlight, openT),
				timeSec + 0.3);

		g.text(this.font, title, cx + 8, cy + 5, GuiRenderUtils.scaleAlpha(0xFFECFDF5, openT), true);
		String badge = "COMING SOON";
		int bw = this.font.width(badge) + 8;
		int bx = cx + cardW - bw - 6;
		GuiRenderUtils.fillRoundedRect(g, bx, cy + 3, bw, 11, 2, GuiRenderUtils.scaleAlpha(GuiRenderUtils.withAlpha(accent, 0x2E), openT));
		GuiRenderUtils.drawRoundedOutline(g, bx, cy + 3, bw, 11, 2, GuiRenderUtils.scaleAlpha(border, openT));
		g.text(this.font, badge, bx + 4, cy + 4, GuiRenderUtils.scaleAlpha(highlight, openT), false);

		g.text(this.font, subtitle, cx + 8, cy + 23, GuiRenderUtils.scaleAlpha(0xFF8AA599, openT), false);

		int itemY = cy + 38;
		for (String item : previewItems) {
			GuiRenderUtils.fillRoundedRect(g, cx + 8, itemY, cardW - 16, 13, 2, GuiRenderUtils.scaleAlpha(0xAA0C1411, openT));
			GuiRenderUtils.drawRoundedOutline(g, cx + 8, itemY, cardW - 16, 13, 2, GuiRenderUtils.scaleAlpha(0x551F4B3B, openT));
			g.fill(cx + 12, itemY + 5, cx + 14, itemY + 8, GuiRenderUtils.scaleAlpha(accent, openT * 0.55f));
			g.text(this.font, item, cx + 18, itemY + 2, GuiRenderUtils.scaleAlpha(0xFF6D877B, openT), false);
			itemY += 16;
		}

		GuiRenderUtils.drawRoundedOutline(g, cx, cy, cardW, cardH, 3, GuiRenderUtils.scaleAlpha(border, openT));
	}

	private String renderSearchPrompt(
			GuiGraphicsExtractor g,
			int mouseX,
			int mouseY,
			int accent,
			int highlight,
			int border,
			float dt,
			long now,
			double timeSec,
			float openT
	) {
		String query = getSearchQuery();
		boolean hasText = !query.isEmpty();
		boolean panelFocused = anyPanelHasFocusedInput();

		int textWidth = this.font.width(query);
		int boxW = Math.max(176, Math.min(260, textWidth + 46));
		int boxX = (this.width - boxW) / 2;
		int boxY = this.height - SEARCH_HEIGHT - 9;

		boolean hovered = mouseX >= boxX && mouseX < boxX + boxW && mouseY >= boxY && mouseY < boxY + SEARCH_HEIGHT;
		float targetFocus = (hasText || (hovered && !panelFocused)) ? 1.0f : 0.0f;
		searchFocusAnim = GuiRenderUtils.approach(searchFocusAnim, targetFocus, 14.0f, dt);

		// Subtle floating shadow + translucent obsidian-jade pill
		GuiRenderUtils.drawShadow(g, boxX, boxY, boxW, SEARCH_HEIGHT, 3, openT * (0.65f + 0.35f * searchFocusAnim));
		int bg = GuiRenderUtils.lerpColor(0xB8070C0A, 0xE60A120F, searchFocusAnim);
		GuiRenderUtils.fillRoundedRect(g, boxX, boxY, boxW, SEARCH_HEIGHT, 3, GuiRenderUtils.scaleAlpha(bg, openT));

		// Subtle border that glows gently when typing
		int idleBorder = GuiRenderUtils.scaleAlpha(border, 0.48f);
		int activeBorder = GuiRenderUtils.lerpColor(border, highlight, 0.45f);
		int finalBorder = GuiRenderUtils.lerpColor(idleBorder, activeBorder, searchFocusAnim);
		GuiRenderUtils.drawRoundedOutline(g, boxX, boxY, boxW, SEARCH_HEIGHT, 3, GuiRenderUtils.scaleAlpha(finalBorder, openT));

		if (searchFocusAnim > 0.05f) {
			GuiRenderUtils.drawAuroraBar(
					g, boxX + 3, boxY + SEARCH_HEIGHT - 1, boxW - 6, 1,
					GuiRenderUtils.scaleAlpha(accent, openT * 0.45f * searchFocusAnim),
					GuiRenderUtils.scaleAlpha(highlight, openT * 0.85f * searchFocusAnim),
					timeSec * 1.15
			);
		}

		// Search icon
		int iconCol = GuiRenderUtils.lerpColor(0xFF566E63, highlight, searchFocusAnim);
		GuiRenderUtils.drawSearchIcon(g, boxX + 6, boxY + 5, GuiRenderUtils.scaleAlpha(iconCol, openT));

		int textAreaLeft = boxX + 17;
		int textAreaRight = boxX + boxW - (hasText ? 16 : 6);
		int maxVisibleW = Math.max(20, textAreaRight - textAreaLeft);

		g.enableScissor(textAreaLeft, boxY + 1, textAreaRight, boxY + SEARCH_HEIGHT - 1);
		if (!hasText) {
			String placeholder = panelFocused ? "Search..." : "Type to search...";
			float pulse = (float) (0.72 + 0.28 * Math.sin(timeSec * 2.2));
			g.text(this.font, placeholder, textAreaLeft, boxY + 4,
					GuiRenderUtils.scaleAlpha(0xFF60786D, openT * pulse), false);
		} else {
			// Scroll horizontally if query is wider than visible box
			int scrollPx = Math.max(0, textWidth - (maxVisibleW - 4));
			int curX = textAreaLeft - scrollPx;

			for (SearchChar sc : searchChars) {
				String chStr = String.valueOf(sc.ch);
				int cw = this.font.width(chStr);
				double ageSec = (now - sc.addedNanos) / 1_000_000_000.0;
				float appearT = ageSec >= 0.18 ? 1.0f : GuiRenderUtils.easeOutCubic((float) (ageSec / 0.18));

				int yLift = Math.round((1.0f - appearT) * 3.0f);
				int charCol = GuiRenderUtils.lerpColor(highlight, 0xFFECFDF5, appearT);
				g.text(this.font, chStr, curX, boxY + 4 + yLift,
						GuiRenderUtils.scaleAlpha(charCol, openT * appearT), appearT > 0.4f);

				// Brief magical Jade sparkle above newly appeared letter
				if (ageSec < 0.16) {
					float sparkAlpha = (float) (1.0 - ageSec / 0.16);
					GuiRenderUtils.drawSparkle(g, curX + cw / 2, boxY + 2 + yLift,
							GuiRenderUtils.scaleAlpha(highlight, openT * sparkAlpha));
				}

				curX += cw;
			}

			// Subtle blinking Jade caret
			if (!panelFocused) {
				float blink = (float) (0.45 + 0.55 * Math.sin(timeSec * 7.0));
				g.fill(curX + 1, boxY + 4, curX + 2, boxY + SEARCH_HEIGHT - 4,
						GuiRenderUtils.scaleAlpha(highlight, openT * blink));
			}
		}
		g.disableScissor();

		if (hasText) {
			int clearX = boxX + boxW - 12;
			boolean clearHover = mouseX >= clearX - 2 && mouseX < boxX + boxW && mouseY >= boxY && mouseY < boxY + SEARCH_HEIGHT;
			g.text(this.font, "x", clearX, boxY + 4,
					GuiRenderUtils.scaleAlpha(clearHover ? highlight : 0xFF6B8579, openT), false);
			if (clearHover) {
				return "Clear search (ESC)";
			}
		}

		return null;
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

	private void renderFooterBadge(GuiGraphicsExtractor g, int accent, int highlight, int border, double timeSec, float openT) {
		String brand = "SELENIUM";
		String hint = "  LMB Toggle  |  RMB Settings  |  Star Favorite";
		int w = this.font.width(brand) + this.font.width(hint) + 12;
		int searchBoxX = (this.width - 180) / 2;
		if (w + 18 >= searchBoxX) {
			hint = "";
			w = this.font.width(brand) + 12;
			if (w + 18 >= searchBoxX) {
				return;
			}
		}

		int h = 15;
		int bx = 10;
		int by = this.height - h - 9;

		GuiRenderUtils.fillRoundedRect(g, bx, by, w, h, 3, GuiRenderUtils.scaleAlpha(0xCC080D0B, openT));
		GuiRenderUtils.drawRoundedOutline(g, bx, by, w, h, 3, GuiRenderUtils.scaleAlpha(border, openT * 0.75f));
		GuiRenderUtils.drawAuroraBar(g, bx + 2, by + h - 1, w - 4, 1,
				GuiRenderUtils.scaleAlpha(accent, openT * 0.65f),
				GuiRenderUtils.scaleAlpha(highlight, openT),
				timeSec);

		g.text(this.font, brand, bx + 6, by + 3, GuiRenderUtils.scaleAlpha(highlight, openT), true);
		if (!hint.isEmpty()) {
			g.text(this.font, hint, bx + 6 + this.font.width(brand), by + 3, GuiRenderUtils.scaleAlpha(0xFF7B9689, openT), false);
		}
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
		double mx = event.x();
		double my = event.y();

		// Check top-center section tabs
		int[] tabWidths = new int[GuiSection.values().length];
		int totalW = 4;
		for (int i = 0; i < GuiSection.values().length; i++) {
			tabWidths[i] = this.font.width(GuiSection.values()[i].label) + 12;
			totalW += tabWidths[i] + (i < GuiSection.values().length - 1 ? 2 : 0);
		}
		totalW += 4;
		int barX = (this.width - totalW) / 2;
		if (mx >= barX && mx < barX + totalW && my >= SECTION_BAR_Y && my < SECTION_BAR_Y + SECTION_BAR_H) {
			clearAllPanelFocus();
			int curX = barX + 4;
			for (int i = 0; i < GuiSection.values().length; i++) {
				int tw = tabWidths[i];
				if (mx >= curX && mx < curX + tw) {
					activeSection = GuiSection.values()[i];
					return true;
				}
				curX += tw + 2;
			}
			return true;
		}

		// Check bottom-center search box click (unfocuses panel inputs / clears on 'x')
		String query = getSearchQuery();
		int boxW = Math.max(176, Math.min(260, this.font.width(query) + 46));
		int boxX = (this.width - boxW) / 2;
		int boxY = this.height - SEARCH_HEIGHT - 9;
		if (mx >= boxX && mx < boxX + boxW && my >= boxY && my < boxY + SEARCH_HEIGHT) {
			clearAllPanelFocus();
			if (!query.isEmpty() && mx >= boxX + boxW - 14) {
				searchChars.clear();
			}
			return true;
		}

		if (activeSection == GuiSection.MODULES) {
			for (int i = panels.size() - 1; i >= 0; i--) {
				ClickGuiPanel panel = panels.get(i);
				if (panel.mouseClicked(event, this.font, query)) {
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
		} else if (activeSection == GuiSection.FAVORITES) {
			if (favoritesPanel.mouseClicked(event, this.font, query)) {
				return true;
			}
		}

		clearAllPanelFocus();
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		boolean shiftDown = this.minecraft != null && this.minecraft.hasShiftDown();
		String query = getSearchQuery();
		if (activeSection == GuiSection.MODULES) {
			for (int i = panels.size() - 1; i >= 0; i--) {
				if (panels.get(i).mouseScrolled(mouseX, mouseY, scrollY, shiftDown, query)) {
					return true;
				}
			}
		} else if (activeSection == GuiSection.FAVORITES) {
			if (favoritesPanel.mouseScrolled(mouseX, mouseY, scrollY, shiftDown, query)) {
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (activeSection == GuiSection.MODULES) {
			for (int i = panels.size() - 1; i >= 0; i--) {
				if (panels.get(i).mouseDragged(event, this.width, this.height)) {
					return true;
				}
			}
		} else if (activeSection == GuiSection.FAVORITES) {
			if (favoritesPanel.mouseDragged(event, this.width, this.height)) {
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
		if (favoritesPanel.mouseReleased(event)) {
			handled = true;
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
		if (favoritesPanel.hasFocusedTextInput()) {
			return favoritesPanel.keyPressed(event, this.minecraft);
		}

		if (SeleniumClient.getOpenGuiKeyMapping().matches(event)) {
			this.onClose();
			return true;
		}

		int key = event.key();
		if (key == InputConstants.KEY_BACKSPACE && !searchChars.isEmpty()) {
			if (event.hasControlDown()) {
				searchChars.clear();
			} else {
				searchChars.remove(searchChars.size() - 1);
			}
			return true;
		}
		if (key == InputConstants.KEY_ESCAPE && !searchChars.isEmpty()) {
			searchChars.clear();
			return true;
		}
		if (event.hasControlDown() && key == InputConstants.KEY_V && this.minecraft != null) {
			String clip = this.minecraft.keyboardHandler.getClipboard();
			if (clip != null && !clip.isEmpty()) {
				appendSearchText(clip);
				return true;
			}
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
		if (favoritesPanel.hasFocusedTextInput()) {
			return favoritesPanel.charTyped(event);
		}

		if (event.isAllowedChatCharacter()) {
			appendSearchText(event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}

	private void appendSearchText(String text) {
		if (text == null || text.isEmpty()) {
			return;
		}
		if (activeSection != GuiSection.MODULES && activeSection != GuiSection.FAVORITES) {
			activeSection = GuiSection.MODULES;
		}
		long now = System.nanoTime();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\n' || c == '\r' || searchChars.size() >= 48) {
				continue;
			}
			searchChars.add(new SearchChar(c, now));
		}
	}

	private String getSearchQuery() {
		if (searchChars.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(searchChars.size());
		for (SearchChar sc : searchChars) {
			sb.append(sc.ch);
		}
		return sb.toString();
	}

	private boolean anyPanelHasFocusedInput() {
		for (ClickGuiPanel panel : panels) {
			if (panel.hasFocusedTextInput()) {
				return true;
			}
		}
		return favoritesPanel.hasFocusedTextInput();
	}

	private void clearAllPanelFocus() {
		for (ClickGuiPanel panel : panels) {
			panel.clearFocus();
		}
		favoritesPanel.clearFocus();
	}

	@Override
	public void onClose() {
		clearAllPanelFocus();
		SeleniumClient.getConfigManager().save();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(null);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class SearchChar {
		final char ch;
		final long addedNanos;

		SearchChar(char ch, long addedNanos) {
			this.ch = ch;
			this.addedNanos = addedNanos;
		}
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
