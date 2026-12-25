package de.gundi;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Zeichnet abgerundete Flächen in echten Bildschirmpixeln mit geglätteten Kanten,
 * damit die Ecken nicht stufig aussehen.
 */
final class Smooth {
	private Smooth() {
	}

	/** Gefüllte, abgerundete Fläche mit senkrechtem Farbverlauf. */
	static void fill(GuiGraphics g, int x, int y, int w, int h, float r, int top, int bottom) {
		r = Math.min(r, Math.min(w, h) / 2f);
		for (int row = 0; row < h; row++) {
			float in = inset(row, h, r);
			span(g, x + in, x + w - in, y + row, mix(top, bottom, h <= 1 ? 0f : row / (float) (h - 1)));
		}
	}

	/** Rand der Breite t, oben in der Farbe top, unten in bottom. */
	static void outline(GuiGraphics g, int x, int y, int w, int h, float r, float t, int top, int bottom) {
		r = Math.min(r, Math.min(w, h) / 2f);
		for (int row = 0; row < h; row++) {
			int color = mix(top, bottom, h <= 1 ? 0f : row / (float) (h - 1));
			float outer = inset(row, h, r);
			float innerRow = row - t;
			float innerH = h - 2 * t;
			if (innerRow < 0 || innerRow > innerH - 1) {
				span(g, x + outer, x + w - outer, y + row, color);
				continue;
			}
			float inner = t + inset(innerRow, innerH, Math.max(0f, r - t));
			span(g, x + outer, x + inner, y + row, color);
			span(g, x + w - inner, x + w - outer, y + row, color);
		}
	}

	/** Weiches Leuchten um eine Fläche. */
	static void glow(GuiGraphics g, int x, int y, int w, int h, float r, int size, int rgb) {
		for (int i = size; i >= 1; i--) {
			float strength = 1f - (i - 1) / (float) size;
			int alpha = Math.round(46 * strength * strength);
			int color = (alpha << 24) | (rgb & 0xFFFFFF);
			outline(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, 1f, color, color);
		}
	}

	private static float inset(float row, float h, float r) {
		float center = row + 0.5f;
		float dy;
		if (center < r) {
			dy = r - center;
		} else if (center > h - r) {
			dy = center - (h - r);
		} else {
			return 0f;
		}
		return r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
	}

	/** Eine Pixelzeile von a bis b; angeschnittene Pixel werden entsprechend durchsichtiger. */
	private static void span(GuiGraphics g, float a, float b, int y, int color) {
		if (b <= a) {
			return;
		}
		int first = (int) Math.floor(a);
		int last = (int) Math.floor(b);
		if (first == last) {
			pixel(g, first, first + 1, y, color, b - a);
			return;
		}
		int fullStart = (int) Math.ceil(a);
		if (fullStart > first) {
			pixel(g, first, fullStart, y, color, fullStart - a);
		}
		if (last > fullStart) {
			g.fill(fullStart, y, last, y + 1, color);
		}
		if (b > last) {
			pixel(g, last, last + 1, y, color, b - last);
		}
	}

	private static void pixel(GuiGraphics g, int x0, int x1, int y, int color, float coverage) {
		int alpha = Math.round(((color >>> 24) & 0xFF) * coverage);
		if (alpha > 0) {
			g.fill(x0, y, x1, y + 1, (alpha << 24) | (color & 0xFFFFFF));
		}
	}

	private static int mix(int a, int b, float t) {
		int result = 0;
		for (int shift = 0; shift <= 24; shift += 8) {
			int from = (a >>> shift) & 0xFF;
			int to = (b >>> shift) & 0xFF;
			result |= Math.round(from + (to - from) * t) << shift;
		}
		return result;
	}
}
