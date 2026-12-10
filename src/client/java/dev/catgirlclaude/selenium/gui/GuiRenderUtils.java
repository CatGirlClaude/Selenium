package dev.catgirlclaude.selenium.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Custom vector-primitive rendering helpers for rounded frames, drop shadows,
 * smooth easing, color interpolation, and Jade aurora gradients via {@link GuiGraphicsExtractor}.
 */
public final class GuiRenderUtils {
	private GuiRenderUtils() {}

	public static float clamp01(float v) {
		return Math.max(0.0f, Math.min(1.0f, v));
	}

	public static float easeOutCubic(float t) {
		float inv = 1.0f - clamp01(t);
		return 1.0f - inv * inv * inv;
	}

	public static float approach(float current, float target, float speed, float dtSeconds) {
		if (Math.abs(target - current) < 0.001f) {
			return target;
		}
		float factor = 1.0f - (float) Math.exp(-speed * Math.max(0.0f, dtSeconds));
		return current + (target - current) * factor;
	}

	public static int withAlpha(int argb, int alphaByte) {
		return (argb & 0x00FFFFFF) | ((Math.max(0, Math.min(255, alphaByte)) & 0xFF) << 24);
	}

	public static int scaleAlpha(int argb, float alphaScale) {
		int a = (argb >>> 24) & 0xFF;
		int scaled = Math.max(0, Math.min(255, Math.round(a * clamp01(alphaScale))));
		return (scaled << 24) | (argb & 0x00FFFFFF);
	}

	public static int lerpColor(int c1, int c2, float t) {
		float k = clamp01(t);
		int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
		int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
		int a = Math.round(a1 + (a2 - a1) * k);
		int r = Math.round(r1 + (r2 - r1) * k);
		int g = Math.round(g1 + (g2 - g1) * k);
		int b = Math.round(b1 + (b2 - b1) * k);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/**
	 * Fills a rounded rectangle using horizontal pixel spans (supports radius 0..4).
	 */
	public static void fillRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int radius = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (radius == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		// Middle body
		g.fill(x, y + radius, x + w, y + h - radius, color);
		// Top & bottom rounded caps
		for (int dy = 0; dy < radius; dy++) {
			int inset = cornerInset(radius, dy);
			int x1 = x + inset;
			int x2 = x + w - inset;
			if (x2 > x1) {
				g.fill(x1, y + dy, x2, y + dy + 1, color);
				g.fill(x1, y + h - 1 - dy, x2, y + h - dy, color);
			}
		}
	}

	/**
	 * Fills a rectangle whose top corners are rounded and bottom corners are square.
	 */
	public static void fillRoundedTopRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0 || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int radius = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (radius == 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		g.fill(x, y + radius, x + w, y + h, color);
		for (int dy = 0; dy < radius; dy++) {
			int inset = cornerInset(radius, dy);
			int x1 = x + inset;
			int x2 = x + w - inset;
			if (x2 > x1) {
				g.fill(x1, y + dy, x2, y + dy + 1, color);
			}
		}
	}

	/**
	 * Draws a crisp 1px rounded outline around the given bounds.
	 */
	public static void drawRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		if (w <= 1 || h <= 1 || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int radius = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (radius == 0) {
			g.outline(x, y, w, h, color);
			return;
		}
		// Side vertical edges
		if (h > radius * 2) {
			g.fill(x, y + radius, x + 1, y + h - radius, color);
			g.fill(x + w - 1, y + radius, x + w, y + h - radius, color);
		}
		// Top & bottom straight segments + corner pixels
		int prevInset = cornerInset(radius, 0);
		g.fill(x + prevInset, y, x + w - prevInset, y + 1, color);
		g.fill(x + prevInset, y + h - 1, x + w - prevInset, y + h, color);

		for (int dy = 1; dy < radius; dy++) {
			int inset = cornerInset(radius, dy);
			int span = Math.max(1, prevInset - inset);
			// Left top & bottom corner pixels
			g.fill(x + inset, y + dy, x + inset + span, y + dy + 1, color);
			g.fill(x + inset, y + h - 1 - dy, x + inset + span, y + h - dy, color);
			// Right top & bottom corner pixels
			g.fill(x + w - inset - span, y + dy, x + w - inset, y + dy + 1, color);
			g.fill(x + w - inset - span, y + h - 1 - dy, x + w - inset, y + h - dy, color);
			prevInset = inset;
		}
	}

	/**
	 * Draws a soft multi-layered drop shadow behind a floating panel or card.
	 */
	public static void drawShadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, float alphaScale) {
		int[] alphas = {16, 26, 38};
		for (int i = 0; i < alphas.length; i++) {
			int pad = alphas.length - i;
			int col = scaleAlpha((alphas[i] << 24), alphaScale);
			fillRoundedRect(g, x - pad, y - pad + 2, w + pad * 2, h + pad * 2, r + pad, col);
		}
	}

	/**
	 * Draws a horizontal gradient rectangle using segmented slices (compatible with Blaze3D/Vulkan).
	 */
	public static void fillHorizontalGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int leftColor, int rightColor) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int steps = Math.max(1, Math.min(w, 24));
		for (int i = 0; i < steps; i++) {
			int x1 = x + (w * i) / steps;
			int x2 = x + (w * (i + 1)) / steps;
			if (x2 > x1) {
				float t = steps == 1 ? 0.5f : (float) i / (float) (steps - 1);
				g.fill(x1, y, x2, y + h, lerpColor(leftColor, rightColor, t));
			}
		}
	}

	/**
	 * Draws an animated Jade aurora shimmer bar that sweeps across a thin divider.
	 */
	public static void drawAuroraBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int baseColor, int glowColor, double timeSec) {
		if (w <= 0 || h <= 0) {
			return;
		}
		int steps = Math.max(1, Math.min(w, 28));
		double waveCenter = (timeSec * 0.55) % 1.6 - 0.3;
		for (int i = 0; i < steps; i++) {
			int x1 = x + (w * i) / steps;
			int x2 = x + (w * (i + 1)) / steps;
			if (x2 > x1) {
				double norm = (double) i / (double) Math.max(1, steps - 1);
				double dist = Math.abs(norm - waveCenter);
				float pulse = (float) Math.max(0.0, 1.0 - dist / 0.28);
				pulse = pulse * pulse * (3.0f - 2.0f * pulse);
				g.fill(x1, y, x2, y + h, lerpColor(baseColor, glowColor, pulse));
			}
		}
	}

	/**
	 * Draws a crisp 7x7 faceted Jade gem icon (for SkyBlock category).
	 */
	public static void drawGemIcon(GuiGraphicsExtractor g, int x, int y, int accent, int highlight) {
		g.fill(x + 2, y, x + 5, y + 1, highlight);
		g.fill(x + 1, y + 1, x + 6, y + 2, accent);
		g.fill(x, y + 2, x + 7, y + 4, accent);
		g.fill(x + 2, y + 2, x + 4, y + 3, highlight);
		g.fill(x + 1, y + 4, x + 6, y + 5, scaleAlpha(accent, 0.85f));
		g.fill(x + 2, y + 5, x + 5, y + 6, scaleAlpha(accent, 0.7f));
		g.fill(x + 3, y + 6, x + 4, y + 7, scaleAlpha(accent, 0.55f));
	}

	/**
	 * Draws a crisp 7x7 sliders/tuning icon (for Client category).
	 */
	public static void drawSlidersIcon(GuiGraphicsExtractor g, int x, int y, int accent, int highlight) {
		g.fill(x, y + 1, x + 7, y + 2, scaleAlpha(accent, 0.55f));
		g.fill(x + 4, y, x + 6, y + 3, highlight);

		g.fill(x, y + 3, x + 7, y + 4, scaleAlpha(accent, 0.55f));
		g.fill(x + 1, y + 2, x + 3, y + 5, accent);

		g.fill(x, y + 5, x + 7, y + 6, scaleAlpha(accent, 0.55f));
		g.fill(x + 3, y + 4, x + 5, y + 7, highlight);
	}

	/**
	 * Draws a compact chevron pointing right (progress=0) or down (progress=1).
	 */
	public static void drawChevron(GuiGraphicsExtractor g, int cx, int cy, float openProgress, int color) {
		if (openProgress >= 0.5f) {
			// Downward chevron (5x3)
			g.fill(cx - 2, cy - 1, cx - 1, cy, color);
			g.fill(cx + 1, cy - 1, cx + 2, cy, color);
			g.fill(cx - 1, cy, cx + 2, cy + 1, color);
			g.fill(cx, cy + 1, cx + 1, cy + 2, color);
		} else {
			// Rightward chevron (3x5)
			g.fill(cx - 1, cy - 2, cx, cy - 1, color);
			g.fill(cx - 1, cy + 1, cx, cy + 2, color);
			g.fill(cx, cy - 1, cx + 1, cy + 2, color);
			g.fill(cx + 1, cy, cx + 2, cy + 1, color);
		}
	}

	/**
	 * Draws a crisp 7x7 star icon (filled when favorited, hollow outline when unfavorited).
	 */
	public static void drawStarIcon(GuiGraphicsExtractor g, int x, int y, boolean filled, int color) {
		if (filled) {
			g.fill(x + 3, y, x + 4, y + 7, color);
			g.fill(x + 2, y + 2, x + 5, y + 5, color);
			g.fill(x, y + 2, x + 7, y + 3, color);
			g.fill(x + 1, y + 3, x + 6, y + 4, color);
			g.fill(x + 1, y + 5, x + 2, y + 7, color);
			g.fill(x + 5, y + 5, x + 6, y + 7, color);
		} else {
			// Subtle hollow star silhouette
			g.fill(x + 3, y, x + 4, y + 2, color);
			g.fill(x, y + 2, x + 2, y + 3, color);
			g.fill(x + 5, y + 2, x + 7, y + 3, color);
			g.fill(x + 1, y + 3, x + 2, y + 4, color);
			g.fill(x + 5, y + 3, x + 6, y + 4, color);
			g.fill(x + 1, y + 5, x + 2, y + 6, color);
			g.fill(x + 5, y + 5, x + 6, y + 6, color);
			g.fill(x + 2, y + 4, x + 5, y + 5, scaleAlpha(color, 0.5f));
		}
	}

	/**
	 * Draws a crisp 7x7 magnifying glass icon for the search prompt.
	 */
	public static void drawSearchIcon(GuiGraphicsExtractor g, int x, int y, int color) {
		g.fill(x + 1, y, x + 4, y + 1, color);
		g.fill(x, y + 1, x + 1, y + 4, color);
		g.fill(x + 4, y + 1, x + 5, y + 4, color);
		g.fill(x + 1, y + 4, x + 4, y + 5, color);
		g.fill(x + 4, y + 4, x + 5, y + 5, color);
		g.fill(x + 5, y + 5, x + 7, y + 7, color);
	}

	/**
	 * Draws a 4-point pixel sparkle centered at (cx, cy).
	 */
	public static void drawSparkle(GuiGraphicsExtractor g, int cx, int cy, int color) {
		g.fill(cx, cy - 1, cx + 1, cy + 2, color);
		g.fill(cx - 1, cy, cx + 2, cy + 1, color);
	}

	private static int cornerInset(int radius, int dy) {
		// Smooth discrete quarter-circle inset for small radii (1..4)
		double d = radius - 0.5 - dy;
		double rSq = (radius - 0.25) * (radius - 0.25);
		double dx = Math.sqrt(Math.max(0.0, rSq - d * d));
		return Math.max(0, radius - (int) Math.round(dx));
	}
}
