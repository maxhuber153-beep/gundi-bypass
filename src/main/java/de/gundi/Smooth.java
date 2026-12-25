package de.gundi;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Abgerundete Flächen mit geglätteten Kanten. Die Ecken werden einmal als kleines
 * Bild erzeugt und danach nur noch wiederverwendet. So braucht eine Fläche nur
 * wenige Zeichenbefehle pro Bild.
 */
final class Smooth {
	private static final Map<String, Identifier> CACHE = new HashMap<>();

	private Smooth() {
	}

	/** Gefüllte, abgerundete Fläche. */
	static void fill(GuiGraphics g, int x, int y, int w, int h, float radius, int color) {
		int r = clamp(radius, w, h);
		if (r <= 0) {
			g.fill(x, y, x + w, y + h, color);
			return;
		}
		corners(g, disc(r, 0), x, y, w, h, r, color);
		g.fill(x + r, y, x + w - r, y + r, color);
		g.fill(x, y + r, x + w, y + h - r, color);
		g.fill(x + r, y + h - r, x + w - r, y + h, color);
	}

	/** Rand der Breite t. */
	static void outline(GuiGraphics g, int x, int y, int w, int h, float radius, int t, int color) {
		int r = Math.max(t, clamp(radius, w, h));
		corners(g, disc(r, t), x, y, w, h, r, color);
		g.fill(x + r, y, x + w - r, y + t, color);
		g.fill(x + r, y + h - t, x + w - r, y + h, color);
		g.fill(x, y + r, x + t, y + h - r, color);
		g.fill(x + w - t, y + r, x + w, y + h - r, color);
	}

	/** Weiches Leuchten außen um eine Fläche. */
	static void glow(GuiGraphics g, int x, int y, int w, int h, float radius, int size, int color) {
		int r = clamp(radius, w, h);
		if (size <= 0) {
			return;
		}
		int c = r + size;
		int tex = 2 * c;
		Identifier id = shadow(r, size);
		int left = x - size;
		int top = y - size;
		int right = x + w - r;
		int bottom = y + h - r;
		// Ecken
		g.blit(RenderPipelines.GUI_TEXTURED, id, left, top, 0, 0, c, c, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, right, top, c, 0, c, c, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, left, bottom, 0, c, c, c, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, right, bottom, c, c, c, c, tex, tex, color);
		// Seiten: eine 1 Pixel breite Spalte oder Zeile wird gestreckt
		int innerW = w - 2 * r;
		int innerH = h - 2 * r;
		if (innerW > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, id, x + r, top, c - 1, 0, innerW, size, 1, size, tex, tex, color);
			g.blit(RenderPipelines.GUI_TEXTURED, id, x + r, y + h, c - 1, tex - size, innerW, size, 1, size, tex, tex, color);
		}
		if (innerH > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, id, left, y + r, 0, c - 1, size, innerH, size, 1, tex, tex, color);
			g.blit(RenderPipelines.GUI_TEXTURED, id, x + w, y + r, tex - size, c - 1, size, innerH, size, 1, tex, tex, color);
		}
	}

	/** Strich-Symbol auf einem 24er-Raster, einmal pro Größe erzeugt. */
	static void icon(GuiGraphics g, Icon icon, int x, int y, int size, int color) {
		Identifier id = CACHE.computeIfAbsent("icon_" + icon.name().toLowerCase(Locale.ROOT) + "_" + size, name -> {
			NativeImage image = new NativeImage(size, size, false);
			double unit = size / 24.0;
			double half = Math.max(0.6, 0.95 * unit);
			for (int py = 0; py < size; py++) {
				for (int px = 0; px < size; px++) {
					double ux = (px + 0.5) / unit;
					double uy = (py + 0.5) / unit;
					image.setPixel(px, py, white(coverage(half - icon.distance(ux, uy) * unit)));
				}
			}
			return register(name, image);
		});
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, size, size, size, size, color);
	}

	private static int clamp(float radius, int w, int h) {
		return Math.min(Math.round(radius), Math.min(w, h) / 2);
	}

	private static void corners(GuiGraphics g, Identifier id, int x, int y, int w, int h, int r, int color) {
		int tex = 2 * r;
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, r, r, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x + w - r, y, r, 0, r, r, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y + h - r, 0, r, r, r, tex, tex, color);
		g.blit(RenderPipelines.GUI_TEXTURED, id, x + w - r, y + h - r, r, r, r, r, tex, tex, color);
	}

	/** Kreis mit Radius r; bei t &gt; 0 nur ein Ring der Breite t. */
	private static Identifier disc(int r, int t) {
		return CACHE.computeIfAbsent("disc_" + r + "_" + t, name -> {
			NativeImage image = new NativeImage(2 * r, 2 * r, false);
			for (int y = 0; y < 2 * r; y++) {
				for (int x = 0; x < 2 * r; x++) {
					double d = Math.hypot(x + 0.5 - r, y + 0.5 - r);
					double alpha = coverage(r - d);
					if (t > 0) {
						alpha -= coverage(r - t - d);
					}
					image.setPixel(x, y, white(alpha));
				}
			}
			return register(name, image);
		});
	}

	private static Identifier shadow(int r, int size) {
		return CACHE.computeIfAbsent("shadow_" + r + "_" + size, name -> {
			int c = r + size;
			NativeImage image = new NativeImage(2 * c, 2 * c, false);
			for (int y = 0; y < 2 * c; y++) {
				for (int x = 0; x < 2 * c; x++) {
					double outside = Math.hypot(x + 0.5 - c, y + 0.5 - c) - r;
					double fade = 1.0 - outside / size;
					double alpha = outside <= 0 || fade <= 0 ? 0 : fade * fade;
					image.setPixel(x, y, white(alpha));
				}
			}
			return register(name, image);
		});
	}

	private static double coverage(double distanceInside) {
		return Math.max(0, Math.min(1, distanceInside + 0.5));
	}

	private static int white(double alpha) {
		return ((int) Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | 0xFFFFFF;
	}

	private static Identifier register(String name, NativeImage image) {
		Identifier id = Identifier.fromNamespaceAndPath("gundi", "shape/" + name);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "gundi " + name, image));
		return id;
	}
}
