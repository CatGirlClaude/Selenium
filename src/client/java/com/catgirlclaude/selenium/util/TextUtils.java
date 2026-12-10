package com.catgirlclaude.selenium.util;

import net.minecraft.network.chat.Component;

/**
 * Formatting helpers for customizable user-entered text (supporting '&' color/style codes).
 */
public final class TextUtils {
	private static final String VALID_CODES = "0123456789abcdefklmnorABCDEFKLMNOR";

	private TextUtils() {}

	/**
	 * Converts '&' Minecraft color/formatting codes into section-sign ('§') codes.
	 * Use '&&' to emit a literal '&'.
	 */
	public static String translateColorCodes(String input) {
		if (input == null || input.isEmpty()) {
			return "";
		}
		StringBuilder out = new StringBuilder(input.length());
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			if (c == '&' && i + 1 < input.length()) {
				char next = input.charAt(i + 1);
				if (next == '&') {
					out.append('&');
					i++;
					continue;
				}
				if (VALID_CODES.indexOf(next) >= 0) {
					out.append('\u00A7').append(Character.toLowerCase(next));
					i++;
					continue;
				}
			}
			out.append(c);
		}
		return out.toString();
	}

	/**
	 * Parses a string with '&' formatting codes into a Minecraft {@link Component}.
	 */
	public static Component parseFormattedComponent(String input) {
		if (input == null || input.isBlank()) {
			return Component.empty();
		}
		return Component.literal(translateColorCodes(input));
	}
}
