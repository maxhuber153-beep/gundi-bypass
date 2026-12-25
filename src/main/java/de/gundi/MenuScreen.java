package de.gundi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Nur Oberfläche: Die Modulschalter merken sich an/aus, lösen aber nichts im Spiel aus. */
public class MenuScreen extends Screen {
	// Das Menü wird auf 640 x 360 entworfen und in echten Bildschirmpixeln gezeichnet.
	private static final int BASE_W = 640;
	private static final int BASE_H = 360;
	private static final float[] SIZES = {0.6f, 0.72f, 0.86f};
	private static final int[] GLASS_ALPHA = {0x88, 0xC0, 0xEC};
	private static final Style FONT = Style.EMPTY.withFont(
			new FontDescription.Resource(Identifier.fromNamespaceAndPath("gundi", "menu")));

	private static final Icon[] ICONS = Icon.values();
	private static final String[] TABS = {"BYPASS", "FINDER", "VISUALS", "MISC", "MACROS", "OPTION"};
	private static final int OPTION = 5;
	/** Je Modul: Name und Beschreibung. */
	private static final String[][][] MODULES = {
			{{"SpeedMine", "Ohne Funktion"}, {"AutoMine", "Ohne Funktion"}, {"AutoFarm", "Ohne Funktion"}},
			{{"Slot 1", "Leerer Platz"}, {"Slot 2", "Leerer Platz"}, {"Slot 3", "Leerer Platz"}, {"Slot 4", "Leerer Platz"}},
			{{"Fullbright", "Ohne Funktion"}, {"Zoom", "Ohne Funktion"}, {"Zeit ändern", "Ohne Funktion"}, {"Low Fire", "Ohne Funktion"}},
			{{"Toggle Sprint", "Ohne Funktion"}, {"Toggle Sneak", "Ohne Funktion"}, {"Keystrokes", "Ohne Funktion"}, {"CPS", "Ohne Funktion"}},
			{{"Makro 1", "Nicht belegt"}, {"Makro 2", "Nicht belegt"}, {"Makro 3", "Nicht belegt"}, {"Makro 4", "Nicht belegt"}}
	};
	// Je Farbe: Akzent, Glas (ohne Deckkraft), Rand, Nebentext, Schrift auf Akzent
	private static final int[][] THEMES = {
			{0xFF8B5CF6, 0x221840, 0xD0A78BFA, 0xFFD3CCEE, 0xFFFFFFFF},
			{0xFFFFB3D9, 0x35121F, 0xD0FFB3D9, 0xFFF6DBEA, 0xFF2A0E1E},
			{0xFFF2F4FF, 0x141722, 0xC0F2F4FF, 0xFFE2E6F5, 0xFF0C0E14}
	};
	private static final int WHITE = 0xFFFFFFFF;

	private static int tab = 0;
	private static int selected = 0;
	private static final Set<String> enabled = new HashSet<>();

	private record Area(float x, float y, float w, float h, Runnable action) {
	}

	private final List<Area> areas = new ArrayList<>();
	private final Map<String, Float> animations = new HashMap<>();
	private float pillX = -1;
	private long lastFrame = System.nanoTime();
	private float step;
	private float mx;
	private float my;

	// Umrechnung von Entwurfs-Koordinaten in Bildschirmpixel
	private float gui = 1f;
	private float k = 1f;
	private float originX;
	private float originY;

	public MenuScreen() {
		super(Component.literal("Gundi Bypass"));
	}

	private void measure() {
		gui = (float) minecraft.getWindow().getGuiScale();
		float screenW = width * gui;
		float screenH = height * gui;
		k = Math.min(screenW / BASE_W, screenH / BASE_H) * SIZES[Settings.get(1)];
		originX = (screenW - BASE_W * k) / 2f;
		originY = (screenH - BASE_H * k) / 2f;
	}

	private int px(float x) {
		return Math.round(originX + x * k);
	}

	private int py(float y) {
		return Math.round(originY + y * k);
	}

	private static int color(int slot) {
		return THEMES[Settings.get(0)][slot];
	}

	/** Kein abgedunkelter oder unscharfer Hintergrund: Man sieht das Spiel. */
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		measure();
		mx = (mouseX * gui - originX) / k;
		my = (mouseY * gui - originY) / k;
		long now = System.nanoTime();
		step = Math.min(1f, (now - lastFrame) / 1_000_000_000f * 14f);
		lastFrame = now;
		areas.clear();

		g.pose().pushMatrix();
		g.pose().scale(1f / gui, 1f / gui);

		header(g);
		boolean info = Settings.get(5) == 0;
		float left = info ? 55 : 137;
		panel(g, left, 50, 365, 250, 20);
		text(g, TABS[tab], left + 17, 63, WHITE);
		if (tab == OPTION) {
			options(g, left);
		} else {
			modules(g, left);
		}
		if (info) {
			infoPanel(g);
		}
		dock(g);

		g.pose().popMatrix();
		super.render(g, mouseX, mouseY, delta);
	}

	private void header(GuiGraphics g) {
		panel(g, 150, 10, 340, 32, 16);
		text(g, "GUNDI BYPASS", 168, 21, WHITE);
		if (Settings.get(4) == 0) {
			String name = minecraft.getUser().getName();
			float chip = textWidth(name) + 34;
			float x = 482 - chip;
			box(g, x, 15, chip, 22, 11, 0x26FFFFFF);
			box(g, x + 7, 20, 12, 12, 4, 0xFF7DD3FC);
			text(g, name, x + 24, 21, WHITE);
		}
	}

	private void modules(GuiGraphics g, float left) {
		for (int i = 0; i < MODULES[tab].length; i++) {
			float x = left + 15 + (i % 2) * 173;
			float y = 86 + (i / 2) * 103;
			String id = tab + ":" + i;
			boolean on = enabled.contains(id);
			float hover = animate("hover" + id, over(x, y, 162, 94) ? 1f : 0f);
			float slide = animate("switch" + id, on ? 1f : 0f);

			box(g, x, y, 162, 94, 16, alpha(0xFFFFFF, 0x18 + Math.round(hover * 0x16)));
			border(g, x, y, 162, 94, 16, i == selected ? color(2) : alpha(0xFFFFFF, 0x30 + Math.round(hover * 0x40)));
			// Symbol
			box(g, x + 10, y + 10, 30, 30, 10, on ? color(0) : 0x2EFFFFFF);
			icon(g, ICONS[tab], x + 16, y + 16, 18, on ? color(4) : WHITE);
			// Schalter
			box(g, x + 114, y + 14, 38, 20, 10, mix(0x80000000, color(0), slide));
			box(g, x + 117 + slide * 18, y + 17, 14, 14, 7, mix(WHITE, color(4), slide));

			text(g, MODULES[tab][i][0], x + 12, y + 56, WHITE);
			text(g, MODULES[tab][i][1], x + 12, y + 73, color(3));

			final int index = i;
			areas.add(new Area(x, y, 162, 94, () -> selected = index));
			areas.add(new Area(x + 110, y + 8, 46, 32, () -> {
				selected = index;
				if (!enabled.remove(id)) {
					enabled.add(id);
				}
			}));
		}
	}

	private void options(GuiGraphics g, float left) {
		for (int row = 0; row < Settings.NAMES.length; row++) {
			float y = 84 + row * 34;
			String[] choices = Settings.CHOICES[row];
			text(g, Settings.NAMES[row], left + 17, y + 8, WHITE);
			float start = left + 112;
			float part = 238f / choices.length;
			box(g, start, y, 238, 27, 13.5f, 0x50000000);
			float slide = animate("option" + row, Settings.get(row));
			box(g, start + 2 + slide * part, y + 2, part - 4, 23, 11.5f, color(0));
			for (int c = 0; c < choices.length; c++) {
				float x = start + c * part;
				boolean active = Settings.get(row) == c;
				if (!active && over(x, y, part, 27)) {
					box(g, x + 2, y + 2, part - 4, 23, 11.5f, 0x22FFFFFF);
				}
				text(g, choices[c], x + part / 2 - textWidth(choices[c]) / 2, y + 8, active ? color(4) : WHITE);
				final int setting = row;
				final int value = c;
				areas.add(new Area(x, y, part, 27, () -> Settings.set(setting, value)));
			}
		}
	}

	private void infoPanel(GuiGraphics g) {
		panel(g, 430, 50, 155, 250, 20);
		if (tab == OPTION) {
			text(g, "Einstellungen", 446, 63, WHITE);
			text(g, "werden gespeichert", 446, 82, color(3));
			text(g, "Taste:", 446, 112, color(3));
			text(g, GundiClient.openKey.getTranslatedKeyMessage().getString(), 446, 128, WHITE);
			button(g, "Zurücksetzen", 442, 260, 131, 28, Settings::reset);
			return;
		}
		String id = tab + ":" + selected;
		text(g, MODULES[tab][selected][0], 446, 63, WHITE);
		text(g, enabled.contains(id) ? "Eingeschaltet" : "Ausgeschaltet", 446, 82, color(3));
		text(g, "Nur Menü,", 446, 112, color(3));
		text(g, "ohne Funktion", 446, 128, color(3));
		button(g, "Alle aus", 442, 260, 131, 28, () -> enabled.removeIf(e -> e.startsWith(tab + ":")));
	}

	private void button(GuiGraphics g, String label, float x, float y, float w, float h, Runnable action) {
		float hover = animate("button" + label, over(x, y, w, h) ? 1f : 0f);
		box(g, x, y, w, h, h / 2, mix(0x24FFFFFF, color(0), hover));
		border(g, x, y, w, h, h / 2, color(2));
		text(g, label, x + w / 2 - textWidth(label) / 2, y + h / 2 - 5, mix(WHITE, color(4), hover));
		areas.add(new Area(x, y, w, h, action));
	}

	private void dock(GuiGraphics g) {
		panel(g, 110, 306, 420, 48, 24);
		float target = 114 + tab * 69;
		pillX = pillX < 0 ? target : pillX + (target - pillX) * step;
		box(g, pillX, 310, 67, 40, 20, color(0));
		for (int i = 0; i < TABS.length; i++) {
			float x = 114 + i * 69;
			boolean active = i == tab;
			if (!active && over(x, 310, 67, 40)) {
				box(g, x, 310, 67, 40, 20, 0x22FFFFFF);
			}
			int tint = active ? color(4) : WHITE;
			icon(g, ICONS[i], x + 25.5f, 314, 16, tint);
			text(g, TABS[i], x + 33.5f - textWidth(TABS[i]) / 2, 335, tint);
			final int index = i;
			areas.add(new Area(x, 310, 67, 40, () -> {
				tab = index;
				selected = 0;
			}));
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			measure();
			double x = (event.x() * gui - originX) / k;
			double y = (event.y() * gui - originY) / k;
			// Rückwärts, damit kleine Flächen (Schalter) vor der Karte darunter zählen
			for (int i = areas.size() - 1; i >= 0; i--) {
				Area a = areas.get(i);
				if (x >= a.x && x < a.x + a.w && y >= a.y && y < a.y + a.h) {
					a.action.run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (GundiClient.openKey.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	private boolean over(float x, float y, float w, float h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private float animate(String id, float target) {
		float value = animations.getOrDefault(id, target);
		value += (target - value) * step;
		animations.put(id, value);
		return value;
	}

	private static int alpha(int rgb, int a) {
		return (a << 24) | (rgb & 0xFFFFFF);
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

	private void panel(GuiGraphics g, float x, float y, float w, float h, float r) {
		int left = px(x);
		int top = py(y);
		int width = px(x + w) - left;
		int height = py(y + h) - top;
		int radius = Math.round(r * k);
		if (Settings.get(3) == 0) {
			Smooth.glow(g, left, top, width, height, radius, Math.round(8 * k), alpha(color(2), 0x60));
		}
		Smooth.fill(g, left, top, width, height, radius, alpha(color(1), GLASS_ALPHA[Settings.get(2)]));
		int line = Math.max(1, Math.round(0.8f * k));
		g.fill(left + radius, top + line, left + width - radius, top + line + 1, 0x40FFFFFF);
		Smooth.outline(g, left, top, width, height, radius, line, color(2));
	}

	private void box(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		Smooth.fill(g, px(x), py(y), px(x + w) - px(x), py(y + h) - py(y), r * k, color);
	}

	private void border(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		Smooth.outline(g, px(x), py(y), px(x + w) - px(x), py(y + h) - py(y), r * k, Math.max(1, Math.round(0.6f * k)), color);
	}

	private void icon(GuiGraphics g, Icon icon, float x, float y, float size, int color) {
		Smooth.icon(g, icon, px(x), py(y), Math.round(size * k), color);
	}

	private float textWidth(String value) {
		return font.width(Component.literal(value).withStyle(FONT));
	}

	private void text(GuiGraphics g, String value, float x, float y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(px(x), py(y));
		g.pose().scale(k, k);
		g.drawString(font, Component.literal(value).withStyle(FONT), 0, 0, color, false);
		g.pose().popMatrix();
	}
}
