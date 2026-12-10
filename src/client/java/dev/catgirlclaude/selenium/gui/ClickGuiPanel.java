package dev.catgirlclaude.selenium.gui;

import dev.catgirlclaude.selenium.SeleniumClient;
import dev.catgirlclaude.selenium.config.ConfigManager.PanelState;
import dev.catgirlclaude.selenium.module.Category;
import dev.catgirlclaude.selenium.module.Module;
import dev.catgirlclaude.selenium.module.impl.ClickGuiModule;
import dev.catgirlclaude.selenium.module.setting.ActionSetting;
import dev.catgirlclaude.selenium.module.setting.BooleanSetting;
import dev.catgirlclaude.selenium.module.setting.IntSetting;
import dev.catgirlclaude.selenium.module.setting.ModeSetting;
import dev.catgirlclaude.selenium.module.setting.Setting;
import dev.catgirlclaude.selenium.module.setting.StringSetting;
import dev.catgirlclaude.selenium.util.TextUtils;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Animated, rounded, Jade-themed ClickGUI category panel with search filtering and favorite stars.
 */
public class ClickGuiPanel {
	public static final int PANEL_WIDTH = 172;
	private static final int CORNER_RADIUS = 3;
	private static final int HEADER_HEIGHT = 18;
	private static final int MODULE_HEIGHT = 16;
	private static final int EMPTY_HEIGHT = 16;
	private static final int BOOLEAN_HEIGHT = 15;
	private static final int INT_HEIGHT = 22;
	private static final int STRING_HEIGHT = 27;
	private static final int MODE_HEIGHT = 15;
	private static final int ACTION_HEIGHT = 17;
	private static final int DRAWER_PAD_BOTTOM = 3;
	private static final int BODY_PAD_BOTTOM = 2;

	private static final int BG_WINDOW = 0xE6080D0B;
	private static final int BG_HEADER_TOP = 0xF5142820;
	private static final int BG_HEADER_BOT = 0xF50B1410;
	private static final int BG_ROW = 0xAA0C1310;
	private static final int BG_ROW_HOVER = 0xDD15231D;
	private static final int BG_DRAWER = 0xEE070B09;
	private static final int BG_FIELD = 0xFF050807;
	private static final int BG_FIELD_FOCUSED = 0xFF09120E;

	private static final int TEXT_PRIMARY = 0xFFECFDF5;
	private static final int TEXT_SECONDARY = 0xFF8AA599;
	private static final int TEXT_MUTED = 0xFF566E63;

	private final String title;
	private final Category category;
	private final boolean favoritesOnly;
	private final List<Module> allModules;
	private final PanelState state;

	private final Map<Module, Float> enableAnims = new HashMap<>();
	private final Map<Module, Float> hoverAnims = new HashMap<>();
	private final Map<Module, Float> expandAnims = new HashMap<>();
	private final Map<Module, Float> favoriteAnims = new HashMap<>();
	private final Map<Setting<?>, Float> settingAnims = new HashMap<>();
	private final Map<Setting<?>, Float> settingHoverAnims = new HashMap<>();
	private float collapseAnim;

	private boolean draggingPanel = false;
	private int dragOffsetX = 0;
	private int dragOffsetY = 0;

	private IntSetting draggingSlider = null;
	private int draggingSliderX = 0;
	private int draggingSliderWidth = 1;

	private StringSetting focusedTextSetting = null;
	private int cursorPos = 0;
	private boolean selectAll = false;
	private int textScrollOffset = 0;

	private String hoveredDescription = null;

	public ClickGuiPanel(Category category, List<Module> modules, PanelState state) {
		this(category.getDisplayName(), category, false, modules, state);
	}

	public ClickGuiPanel(String title, Category category, boolean favoritesOnly, List<Module> modules, PanelState state) {
		this.title = title;
		this.category = category;
		this.favoritesOnly = favoritesOnly;
		this.allModules = modules;
		this.state = state;
		this.collapseAnim = state.collapsed ? 0.0f : 1.0f;

		for (Module module : modules) {
			enableAnims.put(module, module.isEnabled() ? 1.0f : 0.0f);
			hoverAnims.put(module, 0.0f);
			expandAnims.put(module, module.isExpanded() ? 1.0f : 0.0f);
			favoriteAnims.put(module, module.isFavorite() ? 1.0f : 0.0f);
			for (Setting<?> setting : module.getSettings()) {
				if (setting instanceof BooleanSetting b) {
					settingAnims.put(setting, b.isEnabled() ? 1.0f : 0.0f);
				} else if (setting instanceof IntSetting i) {
					settingAnims.put(setting, (float) i.getNormalized());
				} else {
					settingAnims.put(setting, 0.0f);
				}
				settingHoverAnims.put(setting, 0.0f);
			}
		}
	}

	public Category getCategory() {
		return category;
	}

	public String getHoveredDescription() {
		return hoveredDescription;
	}

	public boolean hasFocusedTextInput() {
		return focusedTextSetting != null;
	}

	public void clearFocus() {
		this.focusedTextSetting = null;
		this.selectAll = false;
	}

	public void clampToScreen(int screenWidth, int screenHeight) {
		int maxX = Math.max(6, screenWidth - PANEL_WIDTH - 6);
		int maxY = Math.max(28, screenHeight - HEADER_HEIGHT - 6);
		state.x = Math.max(6, Math.min(maxX, state.x));
		state.y = Math.max(28, Math.min(maxY, state.y));
	}

	private List<Module> getVisibleModules(String searchQuery) {
		List<Module> list = new ArrayList<>();
		for (Module module : allModules) {
			if (favoritesOnly && !module.isFavorite()) {
				continue;
			}
			if (module.matchesSearch(searchQuery)) {
				list.add(module);
			}
		}
		if (!favoritesOnly) {
			list.sort(Comparator.comparing(Module::isFavorite).reversed());
		}
		return list;
	}

	public void render(
			GuiGraphicsExtractor g,
			Font font,
			int mouseX,
			int mouseY,
			ClickGuiModule guiModule,
			String searchQuery,
			float dt,
			double timeSec,
			float screenAlpha
	) {
		this.hoveredDescription = null;
		int x = state.x;
		int y = state.y;

		int accent = guiModule.getAccentColor();
		int highlight = guiModule.getHighlightColor();
		int border = guiModule.getBorderColor();
		int activeRow = guiModule.getActiveRowColor();

		List<Module> visibleModules = getVisibleModules(searchQuery);
		collapseAnim = GuiRenderUtils.approach(collapseAnim, state.collapsed ? 0.0f : 1.0f, 16.0f, dt);

		int fullBodyHeight = computeAnimatedBodyHeight(visibleModules, dt);
		int visibleBodyHeight = Math.round(fullBodyHeight * collapseAnim);
		int totalHeight = HEADER_HEIGHT + visibleBodyHeight;

		GuiRenderUtils.drawShadow(g, x, y, PANEL_WIDTH, totalHeight, CORNER_RADIUS, screenAlpha);
		GuiRenderUtils.fillRoundedRect(
				g, x, y, PANEL_WIDTH, totalHeight, CORNER_RADIUS,
				GuiRenderUtils.scaleAlpha(BG_WINDOW, screenAlpha)
		);

		boolean headerHovered = isInRect(mouseX, mouseY, x, y, PANEL_WIDTH, HEADER_HEIGHT);
		int hTop = headerHovered ? GuiRenderUtils.lerpColor(BG_HEADER_TOP, accent, 0.14f) : BG_HEADER_TOP;
		int hBot = headerHovered ? GuiRenderUtils.lerpColor(BG_HEADER_BOT, accent, 0.08f) : BG_HEADER_BOT;
		if (visibleBodyHeight > 0) {
			GuiRenderUtils.fillRoundedTopRect(g, x, y, PANEL_WIDTH, HEADER_HEIGHT, CORNER_RADIUS, GuiRenderUtils.scaleAlpha(hTop, screenAlpha));
			g.fillGradient(x + 1, y + CORNER_RADIUS, x + PANEL_WIDTH - 1, y + HEADER_HEIGHT - 1,
					GuiRenderUtils.scaleAlpha(hTop, screenAlpha),
					GuiRenderUtils.scaleAlpha(hBot, screenAlpha));
		} else {
			GuiRenderUtils.fillRoundedRect(g, x, y, PANEL_WIDTH, HEADER_HEIGHT, CORNER_RADIUS, GuiRenderUtils.scaleAlpha(hTop, screenAlpha));
		}

		g.fill(x + CORNER_RADIUS, y + 1, x + PANEL_WIDTH - CORNER_RADIUS, y + 2, GuiRenderUtils.scaleAlpha(0x1CFFFFFF, screenAlpha));

		int iconX = x + 6;
		int iconY = y + 5;
		if (favoritesOnly) {
			GuiRenderUtils.drawStarIcon(g, iconX, iconY, true, GuiRenderUtils.scaleAlpha(highlight, screenAlpha));
		} else if (category == Category.SKYBLOCK) {
			GuiRenderUtils.drawGemIcon(g, iconX, iconY,
					GuiRenderUtils.scaleAlpha(accent, screenAlpha),
					GuiRenderUtils.scaleAlpha(highlight, screenAlpha));
		} else {
			GuiRenderUtils.drawSlidersIcon(g, iconX, iconY,
					GuiRenderUtils.scaleAlpha(accent, screenAlpha),
					GuiRenderUtils.scaleAlpha(highlight, screenAlpha));
		}

		g.text(font, title, x + 17, y + 4, GuiRenderUtils.scaleAlpha(TEXT_PRIMARY, screenAlpha), true);

		int chevColor = GuiRenderUtils.scaleAlpha(headerHovered ? highlight : accent, screenAlpha);
		GuiRenderUtils.drawChevron(g, x + PANEL_WIDTH - 9, y + HEADER_HEIGHT / 2, collapseAnim, chevColor);

		if (visibleBodyHeight > 0) {
			int offset = category != null ? category.ordinal() : 2;
			GuiRenderUtils.drawAuroraBar(
					g, x + 1, y + HEADER_HEIGHT - 1, PANEL_WIDTH - 2, 1,
					GuiRenderUtils.scaleAlpha(accent, screenAlpha * 0.85f),
					GuiRenderUtils.scaleAlpha(highlight, screenAlpha),
					timeSec + offset * 0.45
			);
		}

		if (visibleBodyHeight > 1) {
			g.enableScissor(x, y + HEADER_HEIGHT, x + PANEL_WIDTH, y + HEADER_HEIGHT + visibleBodyHeight);
			int curY = y + HEADER_HEIGHT;

			if (visibleModules.isEmpty()) {
				String emptyMsg = favoritesOnly ? "No favorites yet (click star)" : "No matching modules";
				g.fill(x + 1, curY, x + PANEL_WIDTH - 1, curY + EMPTY_HEIGHT, GuiRenderUtils.scaleAlpha(BG_ROW, screenAlpha));
				g.centeredText(font, emptyMsg, x + PANEL_WIDTH / 2, curY + 4, GuiRenderUtils.scaleAlpha(TEXT_MUTED, screenAlpha));
			} else {
				for (Module module : visibleModules) {
					boolean modHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, MODULE_HEIGHT);
					int starX = getStarX(module, x);
					int starY = curY + 4;
					boolean starHovered = isInRect(mouseX, mouseY, starX - 2, curY, 11, MODULE_HEIGHT);

					if (starHovered && visibleBodyHeight > 4) {
						hoveredDescription = module.isFavorite() ? "Remove from Favorites" : "Add to Favorites";
					} else if (modHovered && visibleBodyHeight > 4) {
						hoveredDescription = module.getDescription();
					}

					float eAnim = GuiRenderUtils.approach(enableAnims.getOrDefault(module, 0f), module.isEnabled() ? 1.0f : 0.0f, 15.0f, dt);
					float hAnim = GuiRenderUtils.approach(hoverAnims.getOrDefault(module, 0f), modHovered ? 1.0f : 0.0f, 16.0f, dt);
					float favAnim = GuiRenderUtils.approach(favoriteAnims.getOrDefault(module, 0f), module.isFavorite() ? 1.0f : 0.0f, 16.0f, dt);
					enableAnims.put(module, eAnim);
					hoverAnims.put(module, hAnim);
					favoriteAnims.put(module, favAnim);

					int baseRow = GuiRenderUtils.lerpColor(BG_ROW, BG_ROW_HOVER, hAnim);
					g.fill(x + 1, curY, x + PANEL_WIDTH - 1, curY + MODULE_HEIGHT, GuiRenderUtils.scaleAlpha(baseRow, screenAlpha));

					if (eAnim > 0.01f) {
						int sweepW = Math.max(1, Math.round((PANEL_WIDTH - 2) * GuiRenderUtils.easeOutCubic(eAnim)));
						int leftCol = GuiRenderUtils.scaleAlpha(GuiRenderUtils.withAlpha(accent, 0x3D), screenAlpha * eAnim);
						int rightCol = GuiRenderUtils.scaleAlpha(activeRow, screenAlpha * eAnim * 0.7f);
						GuiRenderUtils.fillHorizontalGradient(g, x + 1, curY, sweepW, MODULE_HEIGHT, leftCol, rightCol);

						int barHalf = Math.max(1, Math.round((MODULE_HEIGHT / 2.0f) * eAnim));
						int barCy = curY + MODULE_HEIGHT / 2;
						g.fill(x + 1, barCy - barHalf, x + 3, barCy + barHalf, GuiRenderUtils.scaleAlpha(highlight, screenAlpha * eAnim));
					}

					int textCol = GuiRenderUtils.lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, Math.max(eAnim, hAnim * 0.65f));
					int dotCol = GuiRenderUtils.lerpColor(0xFF2B3D35, highlight, eAnim);
					int dotY = curY + MODULE_HEIGHT / 2 - 1;
					g.fill(x + 6, dotY, x + 8, dotY + 2, GuiRenderUtils.scaleAlpha(dotCol, screenAlpha));
					if (eAnim > 0.25f) {
						g.fill(x + 5, dotY - 1, x + 9, dotY + 3, GuiRenderUtils.scaleAlpha(accent, screenAlpha * eAnim * 0.35f));
					}

					g.text(font, module.getName(), x + 12, curY + 4, GuiRenderUtils.scaleAlpha(textCol, screenAlpha), eAnim > 0.5f);

					// Favorite star button
					if (favAnim > 0.1f) {
						GuiRenderUtils.fillRoundedRect(g, starX - 1, starY - 1, 9, 9, 2,
								GuiRenderUtils.scaleAlpha(accent, screenAlpha * favAnim * 0.22f));
					}
					int starCol = GuiRenderUtils.lerpColor(
							starHovered ? highlight : 0xFF3E554B,
							highlight,
							favAnim
					);
					GuiRenderUtils.drawStarIcon(g, starX, starY, module.isFavorite() || favAnim > 0.5f,
							GuiRenderUtils.scaleAlpha(starCol, screenAlpha));

					if (!module.getSettings().isEmpty()) {
						float expAnim = expandAnims.getOrDefault(module, 0f);
						int arrowCol = GuiRenderUtils.lerpColor(TEXT_MUTED, highlight, Math.max(expAnim * 0.8f, hAnim));
						GuiRenderUtils.drawChevron(g, x + PANEL_WIDTH - 9, curY + MODULE_HEIGHT / 2, expAnim,
								GuiRenderUtils.scaleAlpha(arrowCol, screenAlpha));
					}

					g.fill(x + 2, curY + MODULE_HEIGHT - 1, x + PANEL_WIDTH - 2, curY + MODULE_HEIGHT,
							GuiRenderUtils.scaleAlpha(0x1C2CC98E, screenAlpha));
					curY += MODULE_HEIGHT;

					float expAnim = expandAnims.getOrDefault(module, 0f);
					if (expAnim > 0.01f && !module.getSettings().isEmpty()) {
						int fullDrawerH = computeFullDrawerHeight(module);
						int visibleDrawerH = Math.round(fullDrawerH * expAnim);
						if (visibleDrawerH > 0) {
							g.enableScissor(x + 1, curY, x + PANEL_WIDTH - 1, curY + visibleDrawerH);
							int drawerStartY = curY;

							g.fill(x + 1, curY, x + PANEL_WIDTH - 1, curY + fullDrawerH, GuiRenderUtils.scaleAlpha(BG_DRAWER, screenAlpha));
							g.fillGradient(x + 1, curY, x + PANEL_WIDTH - 1, curY + 4,
									GuiRenderUtils.scaleAlpha(0x40000000, screenAlpha), 0x00000000);

							for (Setting<?> setting : module.getSettings()) {
								int sh = getSettingHeight(setting);
								boolean sHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, sh) && visibleBodyHeight > 4;
								if (sHovered) {
									hoveredDescription = setting.getDescription();
								}
								float shAnim = GuiRenderUtils.approach(settingHoverAnims.getOrDefault(setting, 0f), sHovered ? 1.0f : 0.0f, 16.0f, dt);
								settingHoverAnims.put(setting, shAnim);

								if (shAnim > 0.01f) {
									g.fill(x + 3, curY, x + PANEL_WIDTH - 2, curY + sh,
											GuiRenderUtils.scaleAlpha(0x142CC98E, screenAlpha * shAnim));
								}

								renderSetting(g, font, setting, x, curY, sh, shAnim, accent, highlight, border, dt, timeSec, screenAlpha);
								curY += sh;
							}

							curY += DRAWER_PAD_BOTTOM;
							g.fill(x + 3, drawerStartY + 1, x + 4, curY - 2,
									GuiRenderUtils.scaleAlpha(accent, screenAlpha * 0.55f * expAnim));
							g.fill(x + 2, curY - 1, x + PANEL_WIDTH - 2, curY,
									GuiRenderUtils.scaleAlpha(0x222CC98E, screenAlpha));

							g.disableScissor();
							curY = drawerStartY + visibleDrawerH;
						}
					}
				}
			}
			g.disableScissor();
		}

		int activeBorder = draggingPanel ? highlight : (headerHovered ? GuiRenderUtils.lerpColor(border, highlight, 0.4f) : border);
		GuiRenderUtils.drawRoundedOutline(g, x, y, PANEL_WIDTH, totalHeight, CORNER_RADIUS,
				GuiRenderUtils.scaleAlpha(activeBorder, screenAlpha));
	}

	private void renderSetting(
			GuiGraphicsExtractor g,
			Font font,
			Setting<?> setting,
			int x,
			int y,
			int height,
			float hoverAnim,
			int accent,
			int highlight,
			int border,
			float dt,
			double timeSec,
			float screenAlpha
	) {
		int left = x + 7;
		int right = x + PANEL_WIDTH - 6;
		int innerW = right - left;

		if (setting instanceof BooleanSetting boolSetting) {
			float toggleAnim = GuiRenderUtils.approach(settingAnims.getOrDefault(setting, 0f), boolSetting.isEnabled() ? 1.0f : 0.0f, 18.0f, dt);
			settingAnims.put(setting, toggleAnim);

			int labelCol = GuiRenderUtils.lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, Math.max(toggleAnim * 0.85f, hoverAnim * 0.6f));
			g.text(font, boolSetting.getName(), left, y + 3, GuiRenderUtils.scaleAlpha(labelCol, screenAlpha), false);

			int pillW = 18;
			int pillH = 9;
			int pillX = right - pillW;
			int pillY = y + 3;
			int pillBg = GuiRenderUtils.lerpColor(0xFF131D19, GuiRenderUtils.withAlpha(accent, 0x66), toggleAnim);
			int pillBorder = GuiRenderUtils.lerpColor(0xFF283B33, highlight, Math.max(toggleAnim, hoverAnim * 0.4f));
			GuiRenderUtils.fillRoundedRect(g, pillX, pillY, pillW, pillH, 2, GuiRenderUtils.scaleAlpha(pillBg, screenAlpha));
			GuiRenderUtils.drawRoundedOutline(g, pillX, pillY, pillW, pillH, 2, GuiRenderUtils.scaleAlpha(pillBorder, screenAlpha));

			int knobSize = 5;
			int knobX = Math.round(pillX + 2 + (pillW - knobSize - 4) * toggleAnim);
			int knobCol = GuiRenderUtils.lerpColor(0xFF647D72, 0xFFFFFFFF, toggleAnim);
			GuiRenderUtils.fillRoundedRect(g, knobX, pillY + 2, knobSize, knobSize, 1, GuiRenderUtils.scaleAlpha(knobCol, screenAlpha));
		} else if (setting instanceof IntSetting intSetting) {
			float targetRatio = (float) intSetting.getNormalized();
			float sliderAnim = GuiRenderUtils.approach(settingAnims.getOrDefault(setting, targetRatio), targetRatio, 20.0f, dt);
			settingAnims.put(setting, sliderAnim);

			String valueStr = formatIntValue(intSetting);
			int labelCol = GuiRenderUtils.lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverAnim * 0.7f + (draggingSlider == intSetting ? 1.0f : 0.0f));
			g.text(font, intSetting.getName(), left, y + 2, GuiRenderUtils.scaleAlpha(labelCol, screenAlpha), false);
			g.text(font, valueStr, right - font.width(valueStr), y + 2, GuiRenderUtils.scaleAlpha(highlight, screenAlpha), false);

			int trackY = y + 15;
			int trackH = 3;
			GuiRenderUtils.fillRoundedRect(g, left, trackY, innerW, trackH, 1, GuiRenderUtils.scaleAlpha(0xFF121E19, screenAlpha));

			int fillW = Math.round(innerW * sliderAnim);
			if (fillW > 1) {
				GuiRenderUtils.fillHorizontalGradient(
						g, left, trackY, fillW, trackH,
						GuiRenderUtils.scaleAlpha(accent, screenAlpha),
						GuiRenderUtils.scaleAlpha(highlight, screenAlpha)
				);
			}

			boolean active = hoverAnim > 0.25f || draggingSlider == intSetting;
			int handleW = active ? 6 : 4;
			int handleH = active ? 7 : 6;
			int handleX = Math.max(left, Math.min(right - handleW, left + fillW - handleW / 2));
			int handleY = trackY - (handleH - trackH) / 2;
			int handleCol = draggingSlider == intSetting ? 0xFFFFFFFF : GuiRenderUtils.lerpColor(highlight, 0xFFFFFFFF, hoverAnim * 0.7f);
			GuiRenderUtils.fillRoundedRect(g, handleX, handleY, handleW, handleH, 1, GuiRenderUtils.scaleAlpha(handleCol, screenAlpha));
		} else if (setting instanceof StringSetting strSetting) {
			String label = strSetting.getName();
			boolean focused = focusedTextSetting == strSetting;
			int labelCol = GuiRenderUtils.lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, focused ? 1.0f : hoverAnim * 0.7f);
			g.text(font, label, left, y + 2, GuiRenderUtils.scaleAlpha(labelCol, screenAlpha), false);

			String val = strSetting.getValue();
			int labelEnd = left + font.width(label) + 6;
			if (right > labelEnd + 16) {
				Component preview = val.isBlank()
						? Component.literal("empty")
						: TextUtils.parseFormattedComponent(val);
				int previewW = font.width(preview);
				int drawX = Math.max(labelEnd, right - previewW);
				g.enableScissor(labelEnd, y + 1, right, y + 12);
				g.text(font, preview, drawX, y + 2, GuiRenderUtils.scaleAlpha(val.isBlank() ? TEXT_MUTED : 0xFFFFFFFF, screenAlpha), false);
				g.disableScissor();
			}

			int boxY = y + 13;
			int boxH = 12;
			int fieldBg = focused ? BG_FIELD_FOCUSED : BG_FIELD;
			int fieldBorder = focused ? highlight : GuiRenderUtils.lerpColor(0xFF1B2E26, accent, hoverAnim * 0.5f);
			GuiRenderUtils.fillRoundedRect(g, left, boxY, innerW, boxH, 2, GuiRenderUtils.scaleAlpha(fieldBg, screenAlpha));
			GuiRenderUtils.drawRoundedOutline(g, left, boxY, innerW, boxH, 2, GuiRenderUtils.scaleAlpha(fieldBorder, screenAlpha));

			int pad = 4;
			int visibleWidth = innerW - pad * 2;
			if (focused) {
				cursorPos = Math.max(0, Math.min(val.length(), cursorPos));
				ensureCursorVisible(font, val, visibleWidth);
			} else {
				textScrollOffset = 0;
			}
			int startIdx = focused ? Math.min(textScrollOffset, val.length()) : 0;
			String clipped = font.plainSubstrByWidth(val.substring(startIdx), visibleWidth);

			g.enableScissor(left + 2, boxY + 1, right - 2, boxY + boxH - 1);
			if (focused && selectAll && !val.isEmpty()) {
				int selW = Math.min(visibleWidth, font.width(clipped));
				g.fill(left + pad, boxY + 2, left + pad + selW, boxY + boxH - 2, GuiRenderUtils.scaleAlpha(accent, screenAlpha * 0.35f));
			}
			g.text(font, clipped, left + pad, boxY + 2, GuiRenderUtils.scaleAlpha(TEXT_PRIMARY, screenAlpha), false);

			if (focused) {
				float blink = (float) (0.5 + 0.5 * Math.sin(timeSec * 7.0));
				if (blink > 0.25f) {
					String beforeCursor = val.substring(startIdx, Math.max(startIdx, cursorPos));
					int caretX = left + pad + font.width(beforeCursor);
					g.fill(caretX, boxY + 2, caretX + 1, boxY + boxH - 2, GuiRenderUtils.scaleAlpha(highlight, screenAlpha * blink));
				}
			}
			g.disableScissor();
		} else if (setting instanceof ModeSetting modeSetting) {
			int labelCol = GuiRenderUtils.lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverAnim * 0.7f);
			g.text(font, modeSetting.getName(), left, y + 3, GuiRenderUtils.scaleAlpha(labelCol, screenAlpha), false);

			String modeStr = modeSetting.getValue();
			int pillW = font.width(modeStr) + 8;
			int pillH = 11;
			int pillX = right - pillW;
			int pillY = y + 2;
			int pillBg = GuiRenderUtils.lerpColor(0x282CC98E, 0x4C2CC98E, hoverAnim);
			int pillBorder = GuiRenderUtils.lerpColor(border, highlight, hoverAnim);
			GuiRenderUtils.fillRoundedRect(g, pillX, pillY, pillW, pillH, 2, GuiRenderUtils.scaleAlpha(pillBg, screenAlpha));
			GuiRenderUtils.drawRoundedOutline(g, pillX, pillY, pillW, pillH, 2, GuiRenderUtils.scaleAlpha(pillBorder, screenAlpha));
			g.text(font, modeStr, pillX + 4, y + 3, GuiRenderUtils.scaleAlpha(highlight, screenAlpha), false);
		} else if (setting instanceof ActionSetting actionSetting) {
			int btnY = y + 1;
			int btnH = height - 2;
			int leftCol = GuiRenderUtils.lerpColor(GuiRenderUtils.withAlpha(accent, 0x30), GuiRenderUtils.withAlpha(accent, 0x62), hoverAnim);
			int rightCol = GuiRenderUtils.lerpColor(GuiRenderUtils.withAlpha(accent, 0x1A), GuiRenderUtils.withAlpha(highlight, 0x42), hoverAnim);
			GuiRenderUtils.fillRoundedRect(g, left, btnY, innerW, btnH, 2, GuiRenderUtils.scaleAlpha(leftCol, screenAlpha));
			GuiRenderUtils.fillHorizontalGradient(g, left + 1, btnY + 1, innerW - 2, btnH - 2,
					GuiRenderUtils.scaleAlpha(leftCol, screenAlpha),
					GuiRenderUtils.scaleAlpha(rightCol, screenAlpha));
			GuiRenderUtils.drawRoundedOutline(g, left, btnY, innerW, btnH, 2,
					GuiRenderUtils.scaleAlpha(GuiRenderUtils.lerpColor(border, highlight, hoverAnim), screenAlpha));
			g.centeredText(font, actionSetting.getName(), left + innerW / 2, btnY + 3,
					GuiRenderUtils.scaleAlpha(TEXT_PRIMARY, screenAlpha));
		}
	}

	public boolean mouseClicked(MouseButtonEvent event, Font font, String searchQuery) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = state.x;
		int y = state.y;

		if (isInRect(mx, my, x, y, PANEL_WIDTH, HEADER_HEIGHT)) {
			clearFocus();
			if (button == 1 || mx >= x + PANEL_WIDTH - 18) {
				state.collapsed = !state.collapsed;
				SeleniumClient.getConfigManager().save();
				return true;
			}
			if (button == 0) {
				draggingPanel = true;
				dragOffsetX = (int) mx - state.x;
				dragOffsetY = (int) my - state.y;
				return true;
			}
			return true;
		}

		if (state.collapsed || collapseAnim < 0.35f) {
			return false;
		}

		List<Module> visibleModules = getVisibleModules(searchQuery);
		int curY = y + HEADER_HEIGHT;
		for (Module module : visibleModules) {
			if (isInRect(mx, my, x, curY, PANEL_WIDTH, MODULE_HEIGHT)) {
				clearFocus();
				int starX = getStarX(module, x);
				boolean clickedStar = button == 0 && isInRect(mx, my, starX - 2, curY, 11, MODULE_HEIGHT);
				boolean hasSettings = !module.getSettings().isEmpty();
				boolean clickedArrow = hasSettings && mx >= x + PANEL_WIDTH - 16;

				if (clickedStar || button == 2) {
					module.toggleFavorite();
					SeleniumClient.getConfigManager().save();
				} else if (button == 1 || clickedArrow || (!module.isToggleable() && button == 0)) {
					if (hasSettings) {
						module.toggleExpanded();
						SeleniumClient.getConfigManager().save();
					}
				} else if (button == 0 && module.isToggleable()) {
					module.toggle();
					SeleniumClient.getConfigManager().save();
				}
				return true;
			}
			curY += MODULE_HEIGHT;

			float expAnim = expandAnims.getOrDefault(module, module.isExpanded() ? 1.0f : 0.0f);
			if (expAnim > 0.35f && !module.getSettings().isEmpty()) {
				int drawerStart = curY;
				if (module.isExpanded()) {
					for (Setting<?> setting : module.getSettings()) {
						int sh = getSettingHeight(setting);
						if (isInRect(mx, my, x, curY, PANEL_WIDTH, sh)) {
							handleSettingClick(setting, event, x, curY, sh, font);
							return true;
						}
						curY += sh;
					}
				}
				curY = drawerStart + Math.round(computeFullDrawerHeight(module) * expAnim);
			}
		}

		return false;
	}

	private void handleSettingClick(Setting<?> setting, MouseButtonEvent event, int x, int y, int height, Font font) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int left = x + 7;
		int right = x + PANEL_WIDTH - 6;
		int innerW = right - left;

		if (!(setting instanceof StringSetting)) {
			clearFocus();
		}

		if (setting instanceof BooleanSetting boolSetting && button == 0) {
			boolSetting.toggle();
			SeleniumClient.getConfigManager().save();
		} else if (setting instanceof IntSetting intSetting && button == 0) {
			draggingSlider = intSetting;
			draggingSliderX = left;
			draggingSliderWidth = Math.max(1, innerW);
			intSetting.setFromNormalized((mx - left) / (double) draggingSliderWidth);
		} else if (setting instanceof StringSetting strSetting && button == 0) {
			int boxY = y + 13;
			int boxH = 12;
			if (isInRect(mx, my, left, boxY, innerW, boxH)) {
				focusedTextSetting = strSetting;
				selectAll = false;
				String val = strSetting.getValue();
				int startIdx = Math.min(textScrollOffset, val.length());
				int relX = Math.max(0, (int) mx - (left + 4));
				String before = font.plainSubstrByWidth(val.substring(startIdx), relX);
				cursorPos = Math.min(val.length(), startIdx + before.length());
			} else {
				clearFocus();
			}
		} else if (setting instanceof ModeSetting modeSetting) {
			modeSetting.cycle(button == 1);
			SeleniumClient.getConfigManager().save();
		} else if (setting instanceof ActionSetting actionSetting && button == 0) {
			int btnY = y + 1;
			int btnH = height - 2;
			if (isInRect(mx, my, left, btnY, innerW, btnH)) {
				actionSetting.trigger();
			}
		}
	}

	public boolean mouseScrolled(double mx, double my, double scrollY, boolean shiftDown, String searchQuery) {
		if (state.collapsed || collapseAnim < 0.5f) {
			return false;
		}
		List<Module> visibleModules = getVisibleModules(searchQuery);
		int x = state.x;
		int curY = state.y + HEADER_HEIGHT;
		for (Module module : visibleModules) {
			curY += MODULE_HEIGHT;
			float expAnim = expandAnims.getOrDefault(module, module.isExpanded() ? 1.0f : 0.0f);
			if (module.isExpanded() && expAnim > 0.5f && !module.getSettings().isEmpty()) {
				int drawerStart = curY;
				for (Setting<?> setting : module.getSettings()) {
					int sh = getSettingHeight(setting);
					if (setting instanceof IntSetting intSetting && isInRect(mx, my, x, curY, PANEL_WIDTH, sh)) {
						int dir = scrollY > 0 ? 1 : -1;
						int step = shiftDown ? 5 : 1;
						intSetting.setValue(intSetting.getInt() + dir * step);
						SeleniumClient.getConfigManager().save();
						return true;
					}
					curY += sh;
				}
				curY = drawerStart + Math.round(computeFullDrawerHeight(module) * expAnim);
			}
		}
		return false;
	}

	public boolean mouseDragged(MouseButtonEvent event, int screenWidth, int screenHeight) {
		if (draggingPanel) {
			state.x = (int) event.x() - dragOffsetX;
			state.y = (int) event.y() - dragOffsetY;
			clampToScreen(screenWidth, screenHeight);
			return true;
		}
		if (draggingSlider != null) {
			draggingSlider.setFromNormalized((event.x() - draggingSliderX) / (double) draggingSliderWidth);
			return true;
		}
		return false;
	}

	public boolean mouseReleased(MouseButtonEvent event) {
		boolean changed = draggingPanel || draggingSlider != null;
		draggingPanel = false;
		draggingSlider = null;
		if (changed) {
			SeleniumClient.getConfigManager().save();
		}
		return changed;
	}

	public boolean keyPressed(KeyEvent event, Minecraft mc) {
		if (focusedTextSetting == null) {
			return false;
		}
		int key = event.key();
		String val = focusedTextSetting.getValue();
		cursorPos = Math.max(0, Math.min(val.length(), cursorPos));

		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_ESCAPE) {
			clearFocus();
			SeleniumClient.getConfigManager().save();
			return true;
		}

		if (event.hasControlDown()) {
			if (key == InputConstants.KEY_A) {
				selectAll = true;
				cursorPos = val.length();
				return true;
			}
			if (key == InputConstants.KEY_C) {
				mc.keyboardHandler.setClipboard(val);
				return true;
			}
			if (key == InputConstants.KEY_V) {
				String clip = mc.keyboardHandler.getClipboard();
				if (clip != null && !clip.isEmpty()) {
					insertAtCursor(clip);
				}
				return true;
			}
		}

		if (key == InputConstants.KEY_BACKSPACE) {
			if (selectAll) {
				focusedTextSetting.setValue("");
				cursorPos = 0;
				selectAll = false;
				textScrollOffset = 0;
				SeleniumClient.getConfigManager().save();
			} else if (cursorPos > 0) {
				String next = val.substring(0, cursorPos - 1) + val.substring(cursorPos);
				focusedTextSetting.setValue(next);
				cursorPos--;
				if (textScrollOffset > cursorPos) {
					textScrollOffset = cursorPos;
				}
				SeleniumClient.getConfigManager().save();
			}
			return true;
		}

		if (key == InputConstants.KEY_DELETE) {
			if (selectAll) {
				focusedTextSetting.setValue("");
				cursorPos = 0;
				selectAll = false;
				textScrollOffset = 0;
				SeleniumClient.getConfigManager().save();
			} else if (cursorPos < val.length()) {
				String next = val.substring(0, cursorPos) + val.substring(cursorPos + 1);
				focusedTextSetting.setValue(next);
				SeleniumClient.getConfigManager().save();
			}
			return true;
		}

		if (key == InputConstants.KEY_LEFT) {
			selectAll = false;
			if (cursorPos > 0) {
				cursorPos--;
			}
			return true;
		}

		if (key == InputConstants.KEY_RIGHT) {
			selectAll = false;
			if (cursorPos < val.length()) {
				cursorPos++;
			}
			return true;
		}

		if (key == InputConstants.KEY_HOME) {
			selectAll = false;
			cursorPos = 0;
			textScrollOffset = 0;
			return true;
		}

		if (key == InputConstants.KEY_END) {
			selectAll = false;
			cursorPos = val.length();
			return true;
		}

		return true;
	}

	public boolean charTyped(CharacterEvent event) {
		if (focusedTextSetting == null) {
			return false;
		}
		if (event.isAllowedChatCharacter()) {
			insertAtCursor(event.codepointAsString());
			return true;
		}
		return false;
	}

	private void insertAtCursor(String text) {
		if (focusedTextSetting == null || text == null || text.isEmpty()) {
			return;
		}
		String sanitized = text.replace("\n", "").replace("\r", "");
		String current = selectAll ? "" : focusedTextSetting.getValue();
		int pos = selectAll ? 0 : Math.max(0, Math.min(current.length(), cursorPos));
		String combined = current.substring(0, pos) + sanitized + current.substring(pos);
		focusedTextSetting.setValue(combined);
		cursorPos = Math.min(focusedTextSetting.getValue().length(), pos + sanitized.length());
		selectAll = false;
		SeleniumClient.getConfigManager().save();
	}

	private void ensureCursorVisible(Font font, String val, int visibleWidth) {
		if (cursorPos < textScrollOffset) {
			textScrollOffset = cursorPos;
		}
		while (textScrollOffset < cursorPos && font.width(val.substring(textScrollOffset, cursorPos)) > visibleWidth - 4) {
			textScrollOffset++;
		}
	}

	private int computeAnimatedBodyHeight(List<Module> visibleModules, float dt) {
		if (visibleModules.isEmpty()) {
			return EMPTY_HEIGHT + BODY_PAD_BOTTOM;
		}
		int h = 0;
		for (Module module : visibleModules) {
			h += MODULE_HEIGHT;
			if (!module.getSettings().isEmpty()) {
				float expAnim = GuiRenderUtils.approach(
						expandAnims.getOrDefault(module, module.isExpanded() ? 1.0f : 0.0f),
						module.isExpanded() ? 1.0f : 0.0f,
						16.0f,
						dt
				);
				expandAnims.put(module, expAnim);
				if (expAnim > 0.01f) {
					h += Math.round(computeFullDrawerHeight(module) * expAnim);
				}
			}
		}
		return h + BODY_PAD_BOTTOM;
	}

	private int computeFullDrawerHeight(Module module) {
		int h = 0;
		for (Setting<?> setting : module.getSettings()) {
			h += getSettingHeight(setting);
		}
		return h + DRAWER_PAD_BOTTOM;
	}

	private int getSettingHeight(Setting<?> setting) {
		if (setting instanceof BooleanSetting) return BOOLEAN_HEIGHT;
		if (setting instanceof IntSetting) return INT_HEIGHT;
		if (setting instanceof StringSetting) return STRING_HEIGHT;
		if (setting instanceof ModeSetting) return MODE_HEIGHT;
		if (setting instanceof ActionSetting) return ACTION_HEIGHT;
		return 15;
	}

	private static int getStarX(Module module, int panelX) {
		return module.getSettings().isEmpty() ? panelX + PANEL_WIDTH - 13 : panelX + PANEL_WIDTH - 24;
	}

	private static String formatIntValue(IntSetting setting) {
		int val = setting.getInt();
		if ("t".equals(setting.getUnit())) {
			return String.format("%dt (%.1fs)", val, val / 20.0);
		}
		return val + setting.getUnit();
	}

	private static boolean isInRect(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
