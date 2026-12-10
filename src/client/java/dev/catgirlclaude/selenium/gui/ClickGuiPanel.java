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
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Compact draggable category panel inspired by Meteor Client & Autism-Client using a Jade palette.
 */
public class ClickGuiPanel {
	public static final int PANEL_WIDTH = 168;
	private static final int HEADER_HEIGHT = 16;
	private static final int MODULE_HEIGHT = 15;
	private static final int BOOLEAN_HEIGHT = 14;
	private static final int INT_HEIGHT = 21;
	private static final int STRING_HEIGHT = 26;
	private static final int MODE_HEIGHT = 14;
	private static final int ACTION_HEIGHT = 16;
	private static final int DRAWER_PAD_BOTTOM = 2;

	private static final int BG_WINDOW = 0xE80B0F0D;
	private static final int BG_HEADER = 0xF5101815;
	private static final int BG_HEADER_HOVER = 0xFF16221D;
	private static final int BG_ROW = 0xD00D1310;
	private static final int BG_ROW_HOVER = 0xEE141E1A;
	private static final int BG_DRAWER = 0xF2080C0A;
	private static final int BG_FIELD = 0xFF060908;
	private static final int HAIRLINE = 0x22FFFFFF;

	private static final int TEXT_PRIMARY = 0xFFECFDF5;
	private static final int TEXT_SECONDARY = 0xFF91ABA0;
	private static final int TEXT_MUTED = 0xFF60786D;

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
		int maxX = Math.max(4, screenWidth - PANEL_WIDTH - 4);
		int maxY = Math.max(4, screenHeight - HEADER_HEIGHT - 4);
		state.x = Math.max(4, Math.min(maxX, state.x));
		state.y = Math.max(4, Math.min(maxY, state.y));
	}

	public void render(GuiGraphicsExtractor g, Font font, int mouseX, int mouseY, ClickGuiModule guiModule, long tickCount) {
		this.hoveredDescription = null;
		int x = state.x;
		int y = state.y;
		int accent = guiModule.getAccentColor();
		int border = guiModule.getBorderColor();
		int activeRow = guiModule.getActiveRowColor();

		int totalHeight = HEADER_HEIGHT + (state.collapsed ? 0 : computeBodyHeight());

		// Compact outer frame + window background
		g.fill(x, y, x + PANEL_WIDTH, y + totalHeight, BG_WINDOW);
		g.outline(x - 1, y - 1, PANEL_WIDTH + 2, totalHeight + 2, border);

		// Header bar
		boolean headerHovered = isInRect(mouseX, mouseY, x, y, PANEL_WIDTH, HEADER_HEIGHT);
		g.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, headerHovered ? BG_HEADER_HOVER : BG_HEADER);
		g.fill(x, y + HEADER_HEIGHT - 1, x + PANEL_WIDTH, y + HEADER_HEIGHT, accent);

		g.text(font, category.getDisplayName(), x + 5, y + 3, TEXT_PRIMARY, true);
		String collapseIcon = state.collapsed ? "+" : "-";
		g.text(font, collapseIcon, x + PANEL_WIDTH - font.width(collapseIcon) - 5, y + 3, accent, false);

		if (state.collapsed) {
			return;
		}

		int curY = y + HEADER_HEIGHT;
		for (Module module : modules) {
			boolean modHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, MODULE_HEIGHT);
			if (modHovered) {
				hoveredDescription = module.getDescription();
			}

			int rowBg;
			if (module.isEnabled()) {
				rowBg = modHovered ? brighten(activeRow, 10) : activeRow;
			} else {
				rowBg = modHovered ? BG_ROW_HOVER : BG_ROW;
			}
			g.fill(x, curY, x + PANEL_WIDTH, curY + MODULE_HEIGHT, rowBg);

			// Meteor-style left accent bar for active modules
			if (module.isEnabled()) {
				g.fill(x, curY, x + 2, curY + MODULE_HEIGHT, accent);
			}

			int nameColor = module.isEnabled() ? TEXT_PRIMARY : TEXT_SECONDARY;
			g.text(font, module.getName(), x + 6, curY + 3, nameColor, false);

			if (!module.getSettings().isEmpty()) {
				String arrow = module.isExpanded() ? "v" : ">";
				g.text(font, arrow, x + PANEL_WIDTH - font.width(arrow) - 5, curY + 3, module.isEnabled() ? accent : TEXT_MUTED, false);
			}

			g.fill(x, curY + MODULE_HEIGHT - 1, x + PANEL_WIDTH, curY + MODULE_HEIGHT, HAIRLINE);
			curY += MODULE_HEIGHT;

			if (module.isExpanded() && !module.getSettings().isEmpty()) {
				int drawerStartY = curY;
				for (Setting<?> setting : module.getSettings()) {
					int sh = getSettingHeight(setting);
					boolean sHovered = isInRect(mouseX, mouseY, x, curY, PANEL_WIDTH, sh);
					if (sHovered) {
						hoveredDescription = setting.getDescription();
					}
					g.fill(x, curY, x + PANEL_WIDTH, curY + sh, BG_DRAWER);
					renderSetting(g, font, setting, x, curY, sh, mouseX, mouseY, accent, border, tickCount);
					curY += sh;
				}
				g.fill(x, curY, x + PANEL_WIDTH, curY + DRAWER_PAD_BOTTOM, BG_DRAWER);
				curY += DRAWER_PAD_BOTTOM;
				g.fill(x + 2, drawerStartY, x + 3, curY - 1, withAlpha(accent, 0x77));
				g.fill(x, curY - 1, x + PANEL_WIDTH, curY, HAIRLINE);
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
			int accent,
			int border,
			long tickCount
	) {
		int left = x + 6;
		int right = x + PANEL_WIDTH - 5;
		int innerW = right - left;

		if (setting instanceof BooleanSetting boolSetting) {
			g.text(font, boolSetting.getName(), left, y + 3, TEXT_PRIMARY, false);
			int boxSize = 8;
			int boxX = right - boxSize;
			int boxY = y + 3;
			boolean on = boolSetting.isEnabled();
			g.fill(boxX, boxY, boxX + boxSize, boxY + boxSize, on ? withAlpha(accent, 0x44) : BG_FIELD);
			g.outline(boxX, boxY, boxSize, boxSize, on ? accent : 0xFF2B3D35);
			if (on) {
				g.fill(boxX + 2, boxY + 2, boxX + boxSize - 2, boxY + boxSize - 2, accent);
			}
		} else if (setting instanceof IntSetting intSetting) {
			String valueStr = formatIntValue(intSetting);
			g.text(font, intSetting.getName(), left, y + 2, TEXT_PRIMARY, false);
			g.text(font, valueStr, right - font.width(valueStr), y + 2, accent, false);

			int trackY = y + 15;
			int trackH = 2;
			int fillW = (int) Math.round(innerW * intSetting.getNormalized());
			g.fill(left, trackY, right, trackY + trackH, 0xFF1A2621);
			if (fillW > 0) {
				g.fill(left, trackY, left + fillW, trackY + trackH, accent);
			}

			int handleW = 4;
			int handleH = 6;
			int handleX = Math.max(left, Math.min(right - handleW, left + fillW - handleW / 2));
			int handleY = trackY - 2;
			boolean sliderHover = isInRect(mouseX, mouseY, left - 2, y + 10, innerW + 4, 10) || draggingSlider == intSetting;
			g.fill(handleX, handleY, handleX + handleW, handleY + handleH, sliderHover ? 0xFFFFFFFF : accent);
		} else if (setting instanceof StringSetting strSetting) {
			String label = strSetting.getName();
			g.text(font, label, left, y + 2, TEXT_PRIMARY, false);

			// Compact live preview aligned right on the same header line
			String val = strSetting.getValue();
			int labelEnd = left + font.width(label) + 6;
			if (right > labelEnd + 16) {
				Component preview = val.isBlank()
						? Component.literal("empty")
						: TextUtils.parseFormattedComponent(val);
				int previewW = font.width(preview);
				int drawX = Math.max(labelEnd, right - previewW);
				g.enableScissor(labelEnd, y + 1, right, y + 11);
				g.text(font, preview, drawX, y + 2, val.isBlank() ? TEXT_MUTED : 0xFFFFFFFF, false);
				g.disableScissor();
			}

			int boxY = y + 12;
			int boxH = 12;
			boolean focused = focusedTextSetting == strSetting;
			g.fill(left, boxY, right, boxY + boxH, focused ? 0xFF0A110E : BG_FIELD);
			g.outline(left, boxY, innerW, boxH, focused ? accent : 0xFF1F3029);

			int pad = 3;
			int visibleWidth = innerW - pad * 2;
			if (focused) {
				cursorPos = Math.max(0, Math.min(val.length(), cursorPos));
				ensureCursorVisible(font, val, visibleWidth);
			} else {
				textScrollOffset = 0;
			}
			int startIdx = focused ? Math.min(textScrollOffset, val.length()) : 0;
			String clipped = font.plainSubstrByWidth(val.substring(startIdx), visibleWidth);

			g.enableScissor(left + 1, boxY + 1, right - 1, boxY + boxH - 1);
			if (focused && selectAll && !val.isEmpty()) {
				int selW = Math.min(visibleWidth, font.width(clipped));
				g.fill(left + pad, boxY + 1, left + pad + selW, boxY + boxH - 1, withAlpha(accent, 0x55));
			}
			g.text(font, clipped, left + pad, boxY + 2, TEXT_PRIMARY, false);

			if (focused && (tickCount / 10) % 2 == 0) {
				String beforeCursor = val.substring(startIdx, Math.max(startIdx, cursorPos));
				int caretX = left + pad + font.width(beforeCursor);
				g.fill(caretX, boxY + 2, caretX + 1, boxY + boxH - 2, accent);
			}
			g.disableScissor();
		} else if (setting instanceof ModeSetting modeSetting) {
			g.text(font, modeSetting.getName(), left, y + 3, TEXT_PRIMARY, false);
			String modeStr = modeSetting.getValue();
			g.text(font, modeStr, right - font.width(modeStr), y + 3, accent, false);
		} else if (setting instanceof ActionSetting actionSetting) {
			int btnY = y + 1;
			int btnH = height - 2;
			boolean hovered = isInRect(mouseX, mouseY, left, btnY, innerW, btnH);
			g.fill(left, btnY, right, btnY + btnH, hovered ? withAlpha(accent, 0x48) : withAlpha(accent, 0x22));
			g.outline(left, btnY, innerW, btnH, hovered ? accent : border);
			g.centeredText(font, actionSetting.getName(), left + innerW / 2, btnY + 3, TEXT_PRIMARY);
		}
	}

	public boolean mouseClicked(MouseButtonEvent event, Font font) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int x = state.x;
		int y = state.y;

		if (isInRect(mx, my, x, y, PANEL_WIDTH, HEADER_HEIGHT)) {
			clearFocus();
			if (button == 1 || mx >= x + PANEL_WIDTH - 16) {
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
				boolean clickedArrow = hasSettings && mx >= x + PANEL_WIDTH - 14;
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
				curY += DRAWER_PAD_BOTTOM;
			}
		}

		return false;
	}

	private void handleSettingClick(Setting<?> setting, MouseButtonEvent event, int x, int y, int height, Font font) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		int left = x + 6;
		int right = x + PANEL_WIDTH - 5;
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
			int boxY = y + 12;
			int boxH = 12;
			if (isInRect(mx, my, left, boxY, innerW, boxH)) {
				focusedTextSetting = strSetting;
				selectAll = false;
				String val = strSetting.getValue();
				int startIdx = Math.min(textScrollOffset, val.length());
				int relX = Math.max(0, (int) mx - (left + 3));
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

	public boolean mouseScrolled(double mx, double my, double scrollY, boolean shiftDown) {
		if (state.collapsed) {
			return false;
		}
		int x = state.x;
		int curY = state.y + HEADER_HEIGHT;
		for (Module module : modules) {
			curY += MODULE_HEIGHT;
			if (module.isExpanded() && !module.getSettings().isEmpty()) {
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
				curY += DRAWER_PAD_BOTTOM;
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

	private int computeBodyHeight() {
		int h = 0;
		for (Module module : modules) {
			h += MODULE_HEIGHT;
			if (module.isExpanded() && !module.getSettings().isEmpty()) {
				for (Setting<?> setting : module.getSettings()) {
					h += getSettingHeight(setting);
				}
				h += DRAWER_PAD_BOTTOM;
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
		return 14;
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

	private static int withAlpha(int argb, int alphaByte) {
		return (argb & 0x00FFFFFF) | ((alphaByte & 0xFF) << 24);
	}

	private static int brighten(int argb, int delta) {
		int a = (argb >>> 24) & 0xFF;
		int r = Math.min(255, ((argb >>> 16) & 0xFF) + delta);
		int g = Math.min(255, ((argb >>> 8) & 0xFF) + delta);
		int b = Math.min(255, (argb & 0xFF) + delta);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
