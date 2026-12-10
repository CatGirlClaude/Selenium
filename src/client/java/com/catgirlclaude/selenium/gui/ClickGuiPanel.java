package com.catgirlclaude.selenium.gui;

import com.catgirlclaude.selenium.SeleniumClient;
import com.catgirlclaude.selenium.config.ConfigManager.PanelState;
import com.catgirlclaude.selenium.module.Category;
import com.catgirlclaude.selenium.module.Module;
import com.catgirlclaude.selenium.module.setting.ActionSetting;
import com.catgirlclaude.selenium.module.setting.BooleanSetting;
import com.catgirlclaude.selenium.module.setting.IntSetting;
import com.catgirlclaude.selenium.module.setting.ModeSetting;
import com.catgirlclaude.selenium.module.setting.Setting;
import com.catgirlclaude.selenium.module.setting.StringSetting;
import com.catgirlclaude.selenium.util.TextUtils;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A draggable category panel inside {@link ClickGuiScreen}.
 */
public class ClickGuiPanel {
	public static final int PANEL_WIDTH = 212;
	private static final int HEADER_HEIGHT = 24;
	private static final int MODULE_HEIGHT = 22;
	private static final int BOOLEAN_HEIGHT = 20;
	private static final int INT_HEIGHT = 30;
	private static final int STRING_HEIGHT = 44;
	private static final int MODE_HEIGHT = 20;
	private static final int ACTION_HEIGHT = 24;
	private static final int DRAWER_BOTTOM_PAD = 3;

	private final Category category;
	private final List<Module> modules;
	private final PanelState state;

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
		this.category = category;
		this.modules = modules;
		this.state = state;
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
		int maxX = Math.max(8, screenWidth - PANEL_WIDTH - 8);
		int maxY = Math.max(30, screenHeight - HEADER_HEIGHT - 8);
		state.x = Math.max(8, Math.min(maxX, state.x));
		state.y = Math.max(28, Math.min(maxY, state.y));
	}

	public void render(GuiGraphicsExtractor g, Font font, int mouseX, int mouseY, int accentColor, long tickCount) {
		this.hoveredDescription = null;
		int x = state.x;
		int y = state.y;

		int totalHeight = HEADER_HEIGHT + (state.collapsed ? 0 : computeBodyHeight());

		// Outer shadow / border
		g.fill(x - 1, y - 1, x + PANEL_WIDTH + 1, y + totalHeight + 1, 0xFF282D40);
		g.fill(x, y, x + PANEL_WIDTH, y + totalHeight, 0xEC12151F);

		// Header
		boolean headerHovered = isInRect(mouseX, mouseY, x, y, PANEL_WIDTH, HEADER_HEIGHT);
		g.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, headerHovered ? 0xFF1A1F30 : 0xFF161A28);
		g.fill(x, y + HEADER_HEIGHT - 2, x + PANEL_WIDTH, y + HEADER_HEIGHT, accentColor);

		g.text(font, category.getDisplayName(), x + 8, y + (HEADER_HEIGHT - 2 - font.lineHeight) / 2 + 1, 0xFFF3F4F6, true);
		String collapseLabel = state.collapsed ? "[+]" : "[-]";
		int collapseWidth = font.width(collapseLabel);
		g.text(font, collapseLabel, x + PANEL_WIDTH - collapseWidth - 8, y + (HEADER_HEIGHT - 2 - font.lineHeight) / 2 + 1, 0xFF9CA3AF, false);

		if (state.collapsed) {
			return;
		}

		int curY = y + HEADER_HEIGHT;
		for (Module module : modules) {
			boolean modHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, MODULE_HEIGHT);
			if (modHovered) {
				hoveredDescription = module.getDescription();
			}

			int rowBg = modHovered ? 0xFF1D2234 : 0xFF151927;
			g.fill(x, curY, x + PANEL_WIDTH, curY + MODULE_HEIGHT, rowBg);

			if (module.isEnabled()) {
				g.fill(x, curY, x + 3, curY + MODULE_HEIGHT, accentColor);
			}

			int nameColor = module.isEnabled() ? 0xFFFFFFFF : 0xFF9CA3AF;
			g.text(font, module.getName(), x + 8, curY + (MODULE_HEIGHT - font.lineHeight) / 2, nameColor, false);

			int rightEdge = x + PANEL_WIDTH - 7;
			if (!module.getSettings().isEmpty()) {
				String arrow = module.isExpanded() ? "v" : ">";
				int arrowW = font.width(arrow);
				rightEdge -= arrowW;
				g.text(font, arrow, rightEdge, curY + (MODULE_HEIGHT - font.lineHeight) / 2, 0xFF9CA3AF, false);
				rightEdge -= 6;
			}

			if (module.isToggleable()) {
				String badge = module.isEnabled() ? "ON" : "OFF";
				int badgeW = font.width(badge) + 8;
				int badgeX = rightEdge - badgeW;
				int badgeY = curY + 5;
				int badgeH = MODULE_HEIGHT - 10;
				int badgeBg = module.isEnabled() ? withAlpha(accentColor, 0x40) : 0xFF23283A;
				int badgeTextColor = module.isEnabled() ? accentColor : 0xFF6B7280;
				g.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, badgeBg);
				g.outline(badgeX, badgeY, badgeW, badgeH, module.isEnabled() ? accentColor : 0xFF333950);
				g.text(font, badge, badgeX + 4, curY + (MODULE_HEIGHT - font.lineHeight) / 2, badgeTextColor, false);
			}

			// Subtle divider
			g.fill(x, curY + MODULE_HEIGHT - 1, x + PANEL_WIDTH, curY + MODULE_HEIGHT, 0xFF1F2437);
			curY += MODULE_HEIGHT;

			if (module.isExpanded() && !module.getSettings().isEmpty()) {
				int drawerStartY = curY;
				for (Setting<?> setting : module.getSettings()) {
					int sh = getSettingHeight(setting);
					boolean sHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, sh);
					if (sHovered) {
						hoveredDescription = setting.getDescription();
					}
					g.fill(x, curY, x + PANEL_WIDTH, curY + sh, 0xFF0E111B);
					renderSetting(g, font, setting, x, curY, sh, mouseX, mouseY, accentColor, tickCount);
					curY += sh;
				}
				g.fill(x, curY, x + PANEL_WIDTH, curY + DRAWER_BOTTOM_PAD, 0xFF0E111B);
				curY += DRAWER_BOTTOM_PAD;
				// Left guide line for drawer
				g.fill(x + 4, drawerStartY, x + 5, curY - 2, withAlpha(accentColor, 0x80));
				g.fill(x, curY - 1, x + PANEL_WIDTH, curY, 0xFF1F2437);
			}
		}
	}

	private void renderSetting(
			GuiGraphicsExtractor g,
			Font font,
			Setting<?> setting,
			int x,
			int y,
			int height,
			int mouseX,
			int mouseY,
			int accentColor,
			long tickCount
	) {
		int left = x + 10;
		int right = x + PANEL_WIDTH - 8;
		int innerW = right - left;

		if (setting instanceof BooleanSetting boolSetting) {
			g.text(font, boolSetting.getName(), left, y + (height - font.lineHeight) / 2, 0xFFD1D5DB, false);
			int pillW = 24;
			int pillH = 11;
			int pillX = right - pillW;
			int pillY = y + (height - pillH) / 2;
			boolean on = boolSetting.isEnabled();
			g.fill(pillX, pillY, pillX + pillW, pillY + pillH, on ? withAlpha(accentColor, 0x66) : 0xFF23283A);
			g.outline(pillX, pillY, pillW, pillH, on ? accentColor : 0xFF394159);
			int knobX = on ? pillX + pillW - 9 : pillX + 2;
			g.fill(knobX, pillY + 2, knobX + 7, pillY + pillH - 2, on ? accentColor : 0xFF9CA3AF);
		} else if (setting instanceof IntSetting intSetting) {
			String valueStr = formatIntValue(intSetting);
			g.text(font, intSetting.getName(), left, y + 3, 0xFFD1D5DB, false);
			int valW = font.width(valueStr);
			g.text(font, valueStr, right - valW, y + 3, accentColor, false);

			int rowY = y + 15;
			int btnW = 13;
			int btnH = 11;

			// '-' button
			boolean minusHover = isInRect(mouseX, mouseY, left, rowY, btnW, btnH);
			g.fill(left, rowY, left + btnW, rowY + btnH, minusHover ? 0xFF262D42 : 0xFF1A1F2E);
			g.outline(left, rowY, btnW, btnH, 0xFF323952);
			g.centeredText(font, "-", left + btnW / 2, rowY + 2, 0xFFE5E7EB);

			// '+' button
			int plusX = right - btnW;
			boolean plusHover = isInRect(mouseX, mouseY, plusX, rowY, btnW, btnH);
			g.fill(plusX, rowY, plusX + btnW, rowY + btnH, plusHover ? 0xFF262D42 : 0xFF1A1F2E);
			g.outline(plusX, rowY, btnW, btnH, 0xFF323952);
			g.centeredText(font, "+", plusX + btnW / 2, rowY + 2, 0xFFE5E7EB);

			// Slider bar
			int sliderX = left + btnW + 4;
			int sliderW = plusX - 4 - sliderX;
			int trackY = rowY + 3;
			int trackH = 5;
			g.fill(sliderX, trackY, sliderX + sliderW, trackY + trackH, 0xFF1E2436);
			int fillW = (int) Math.round(sliderW * intSetting.getNormalized());
			if (fillW > 0) {
				g.fill(sliderX, trackY, sliderX + fillW, trackY + trackH, accentColor);
			}
			int knobX = Math.max(sliderX, Math.min(sliderX + sliderW - 3, sliderX + fillW - 1));
			g.fill(knobX, rowY + 1, knobX + 3, rowY + btnH - 1, 0xFFFFFFFF);
		} else if (setting instanceof StringSetting strSetting) {
			g.text(font, strSetting.getName(), left, y + 3, 0xFFD1D5DB, false);
			String hint = "& codes";
			g.text(font, hint, right - font.width(hint), y + 3, 0xFF6B7280, false);

			int boxY = y + 14;
			int boxH = 15;
			boolean focused = focusedTextSetting == strSetting;
			g.fill(left, boxY, right, boxY + boxH, 0xFF080A10);
			g.outline(left, boxY, innerW, boxH, focused ? accentColor : 0xFF2B3147);

			String val = strSetting.getValue();
			int textPad = 4;
			int visibleWidth = innerW - textPad * 2;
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
				g.fill(left + textPad, boxY + 2, left + textPad + selW, boxY + boxH - 2, withAlpha(accentColor, 0x55));
			}
			g.text(font, clipped, left + textPad, boxY + 3, 0xFFF3F4F6, false);

			if (focused && (tickCount / 10) % 2 == 0) {
				String beforeCursor = val.substring(startIdx, Math.max(startIdx, cursorPos));
				int caretX = left + textPad + font.width(beforeCursor);
				g.fill(caretX, boxY + 2, caretX + 1, boxY + boxH - 2, accentColor);
			}
			g.disableScissor();

			// Live formatted preview under text box
			Component preview = val.isBlank()
					? Component.literal("(empty)")
					: TextUtils.parseFormattedComponent(val);
			int previewY = boxY + boxH + 3;
			g.enableScissor(left, previewY, right, previewY + font.lineHeight + 1);
			g.text(font, preview, left + 1, previewY, val.isBlank() ? 0xFF6B7280 : 0xFFFFFFFF, true);
			g.disableScissor();
		} else if (setting instanceof ModeSetting modeSetting) {
			g.text(font, modeSetting.getName(), left, y + (height - font.lineHeight) / 2, 0xFFD1D5DB, false);
			String modeStr = modeSetting.getValue();
			int pillW = font.width(modeStr) + 8;
			int pillX = right - pillW;
			int pillY = y + 3;
			int pillH = height - 6;
			g.fill(pillX, pillY, pillX + pillW, pillY + pillH, withAlpha(accentColor, 0x33));
			g.outline(pillX, pillY, pillW, pillH, accentColor);
			g.text(font, modeStr, pillX + 4, y + (height - font.lineHeight) / 2, accentColor, false);
		} else if (setting instanceof ActionSetting actionSetting) {
			int btnY = y + 3;
			int btnH = height - 6;
			boolean hovered = isInRect(mouseX, mouseY, left, btnY, innerW, btnH);
			g.fill(left, btnY, right, btnY + btnH, hovered ? withAlpha(accentColor, 0x55) : withAlpha(accentColor, 0x26));
			g.outline(left, btnY, innerW, btnH, accentColor);
			g.centeredText(font, actionSetting.getName(), left + innerW / 2, btnY + (btnH - font.lineHeight) / 2 + 1, 0xFFFFFFFF);
		}
	}

	public boolean mouseClicked(MouseButtonEvent event, Font font) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = state.x;
		int y = state.y;

		// Header interaction
		if (isInRect(mx, my, x, y, PANEL_WIDTH, HEADER_HEIGHT)) {
			clearFocus();
			if (button == 1 || mx >= x + PANEL_WIDTH - 24) {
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

		if (state.collapsed) {
			return false;
		}

		int curY = y + HEADER_HEIGHT;
		for (Module module : modules) {
			if (isInRect(mx, my, x, curY, PANEL_WIDTH, MODULE_HEIGHT)) {
				clearFocus();
				boolean hasSettings = !module.getSettings().isEmpty();
				boolean clickedArrow = hasSettings && mx >= x + PANEL_WIDTH - 20 && mx <= x + PANEL_WIDTH;
				if (button == 1 || clickedArrow || (!module.isToggleable() && button == 0)) {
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

			if (module.isExpanded() && !module.getSettings().isEmpty()) {
				for (Setting<?> setting : module.getSettings()) {
					int sh = getSettingHeight(setting);
					if (isInRect(mx, my, x, curY, PANEL_WIDTH, sh)) {
						handleSettingClick(setting, event, x, curY, sh, font);
						return true;
					}
					curY += sh;
				}
				curY += DRAWER_BOTTOM_PAD;
			}
		}

		return false;
	}

	private void handleSettingClick(Setting<?> setting, MouseButtonEvent event, int x, int y, int height, Font font) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int left = x + 10;
		int right = x + PANEL_WIDTH - 8;

		if (!(setting instanceof StringSetting)) {
			clearFocus();
		}

		if (setting instanceof BooleanSetting boolSetting && button == 0) {
			boolSetting.toggle();
			SeleniumClient.getConfigManager().save();
		} else if (setting instanceof IntSetting intSetting && button == 0) {
			int rowY = y + 15;
			int btnW = 13;
			int btnH = 11;
			int plusX = right - btnW;
			int sliderX = left + btnW + 4;
			int sliderW = plusX - 4 - sliderX;
			int step = event.hasShiftDown() ? 5 : 1;

			if (isInRect(mx, my, left, rowY, btnW, btnH)) {
				intSetting.setValue(intSetting.getInt() - step);
				SeleniumClient.getConfigManager().save();
			} else if (isInRect(mx, my, plusX, rowY, btnW, btnH)) {
				intSetting.setValue(intSetting.getInt() + step);
				SeleniumClient.getConfigManager().save();
			} else if (mx >= sliderX - 2 && mx <= sliderX + sliderW + 2 && my >= rowY - 2 && my <= rowY + btnH + 2) {
				draggingSlider = intSetting;
				draggingSliderX = sliderX;
				draggingSliderWidth = Math.max(1, sliderW);
				intSetting.setFromNormalized((mx - sliderX) / (double) draggingSliderWidth);
			}
		} else if (setting instanceof StringSetting strSetting && button == 0) {
			int boxY = y + 14;
			int boxH = 15;
			if (isInRect(mx, my, left, boxY, right - left, boxH)) {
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
			int btnY = y + 3;
			int btnH = height - 6;
			if (isInRect(mx, my, left, btnY, right - left, btnH)) {
				actionSetting.trigger();
			}
		}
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

	private int computeBodyHeight() {
		int h = 0;
		for (Module module : modules) {
			h += MODULE_HEIGHT;
			if (module.isExpanded() && !module.getSettings().isEmpty()) {
				for (Setting<?> setting : module.getSettings()) {
					h += getSettingHeight(setting);
				}
				h += DRAWER_BOTTOM_PAD;
			}
		}
		return h;
	}

	private int getSettingHeight(Setting<?> setting) {
		if (setting instanceof BooleanSetting) return BOOLEAN_HEIGHT;
		if (setting instanceof IntSetting) return INT_HEIGHT;
		if (setting instanceof StringSetting) return STRING_HEIGHT;
		if (setting instanceof ModeSetting) return MODE_HEIGHT;
		if (setting instanceof ActionSetting) return ACTION_HEIGHT;
		return 20;
	}

	private static String formatIntValue(IntSetting setting) {
		int val = setting.getInt();
		if ("t".equals(setting.getUnit())) {
			return String.format("%dt (%.2fs)", val, val / 20.0);
		}
		return val + setting.getUnit();
	}

	private static boolean isInRect(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static int withAlpha(int argb, int alphaByte) {
		return (argb & 0x00FFFFFF) | ((alphaByte & 0xFF) << 24);
	}
}
