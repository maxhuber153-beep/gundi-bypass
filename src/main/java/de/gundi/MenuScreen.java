package de.gundi;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Nur Oberfläche: Die Schalter merken sich an/aus, lösen aber nichts im Spiel aus. */
public class MenuScreen extends Screen {
	// Das Menü wird auf 640 x 360 entworfen und in echten Bildschirmpixeln gezeichnet.
	private static final int BASE_W = 640;
	private static final int BASE_H = 360;
	/** Wie viel vom Fenster das Menü höchstens einnimmt. */
	private static final float SIZE = 0.72f;
	private static final Style FONT = Style.EMPTY.withFont(
			new FontDescription.Resource(Identifier.fromNamespaceAndPath("gundi", "menu")));

	private static final String[] TABS = {"BYPASS", "FINDER", "VISUALS", "MISC", "MACROS", "OPTION"};
	private static final String[][] MODULES = {
			{"SpeedMine", "AutoMine", "AutoFarm"},
			{"Slot 1", "Slot 2", "Slot 3", "Slot 4"},
			{"Fullbright", "Zoom", "Zeit ändern", "Low Fire"},
			{"Toggle Sprint", "Toggle Sneak", "Keystrokes", "CPS"},
			{"Makro 1", "Makro 2", "Makro 3", "Makro 4"},
			{"Themes", "Keybinds", "Configs", "HUD-Editor"}
	};

	// Farbthemen: Akzent, Glas oben, Glas unten, Karte, Rand, Nebentext
	private static final String[] THEME_NAMES = {"Lila", "Sakura", "Frost"};
	private static final int[][] THEMES = {
			{0xFF8B5CF6, 0xB83A2E62, 0xC4181130, 0x1EFFFFFF, 0xD0A78BFA, 0xFFD3CCEE},
			{0xFFD9639F, 0xB85A2A46, 0xC42A0E1E, 0x1EFFFFFF, 0xD0FFB3D9, 0xFFF6DBEA},
			{0xFF6B7390, 0xB8303442, 0xC40C0E14, 0x1EFFFFFF, 0xC0F2F4FF, 0xFFE2E6F5}
	};
	private static final int WHITE = 0xFFFFFFFF;

	private static int theme = 0;
	private static int tab = 0;
	private static int selected = 0;
	private static final Set<String> enabled = new HashSet<>();

	private static int color(int slot) {
		return THEMES[theme][slot];
	}

	public MenuScreen() {
		super(Component.literal("Gundi Bypass"));
	}

	// Umrechnung von Entwurfs-Koordinaten in Bildschirmpixel
	private float gui = 1f;
	private float k = 1f;
	private float originX;
	private float originY;

	private void measure() {
		gui = (float) minecraft.getWindow().getGuiScale();
		float screenW = width * gui;
		float screenH = height * gui;
		k = Math.min(screenW / BASE_W, screenH / BASE_H) * SIZE;
		originX = (screenW - BASE_W * k) / 2f;
		originY = (screenH - BASE_H * k) / 2f;
	}

	private int px(float x) {
		return Math.round(originX + x * k);
	}

	private int py(float y) {
		return Math.round(originY + y * k);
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
		g.pose().pushMatrix();
		g.pose().scale(1f / gui, 1f / gui);

		// Kopfleiste mit Spielername
		panel(g, 150, 10, 340, 32, 16);
		text(g, "GUNDI BYPASS", 168, 21, WHITE);
		String name = minecraft.getUser().getName();
		float chip = textWidth(name) + 34;
		float chipX = 482 - chip;
		box(g, chipX, 15, chip, 22, 11, color(3));
		box(g, chipX + 7, 20, 12, 12, 4, 0xFF7DD3FC);
		text(g, name, chipX + 24, 21, WHITE);

		// Modulkarten
		panel(g, 55, 50, 365, 250, 20);
		text(g, TABS[tab], 72, 65, WHITE);
		for (int i = 0; i < MODULES[tab].length; i++) {
			int x = cardX(i);
			int y = cardY(i);
			boolean on = enabled.contains(key(i));
			box(g, x, y, 162, 86, 14, color(3));
			border(g, x, y, 162, 86, 14, i == selected ? color(4) : 0x38FFFFFF);
			text(g, MODULES[tab][i], x + 12, y + 62, WHITE);
			if (isThemeCard(i)) {
				text(g, THEME_NAMES[theme], x + 12, y + 14, color(5));
				continue;
			}
			// Schalter
			box(g, x + 120, y + 10, 30, 16, 8, on ? color(0) : 0x70000000);
			box(g, x + (on ? 136 : 122), y + 12, 12, 12, 6, WHITE);
		}

		// Infofeld rechts
		panel(g, 430, 50, 155, 250, 20);
		text(g, MODULES[tab][selected], 446, 65, WHITE);
		String status = isThemeCard(selected) ? THEME_NAMES[theme]
				: enabled.contains(key(selected)) ? "Eingeschaltet" : "Ausgeschaltet";
		text(g, status, 446, 84, color(5));
		text(g, "Nur Menü,", 446, 260, color(5));
		text(g, "ohne Funktion", 446, 274, color(5));

		// Leiste unten
		panel(g, 110, 312, 420, 36, 18);
		for (int i = 0; i < TABS.length; i++) {
			int x = 114 + i * 69;
			if (i == tab) {
				box(g, x, 316, 67, 28, 14, color(0));
				border(g, x, 316, 67, 28, 14, 0x70FFFFFF);
			}
			text(g, TABS[i], x + 33.5f - textWidth(TABS[i]) / 2f, 324, WHITE);
		}

		g.pose().popMatrix();
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		measure();
		double x = (event.x() * gui - originX) / k;
		double y = (event.y() * gui - originY) / k;

		for (int i = 0; i < TABS.length; i++) {
			if (inside(x, y, 114 + i * 69, 316, 67, 28)) {
				tab = i;
				selected = 0;
				return true;
			}
		}
		for (int i = 0; i < MODULES[tab].length; i++) {
			if (inside(x, y, cardX(i), cardY(i), 162, 86)) {
				selected = i;
				if (isThemeCard(i)) {
					theme = (theme + 1) % THEMES.length;
					return true;
				}
				if (inside(x, y, cardX(i) + 118, cardY(i) + 6, 36, 24) && !enabled.remove(key(i))) {
					enabled.add(key(i));
				}
				return true;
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

	private static boolean isThemeCard(int i) {
		return tab == 5 && i == 0;
	}

	private static int cardX(int i) {
		return 70 + (i % 2) * 173;
	}

	private static int cardY(int i) {
		return 86 + (i / 2) * 97;
	}

	private static String key(int i) {
		return tab + ":" + i;
	}

	private static boolean inside(double px, double py, int x, int y, int w, int h) {
		return px >= x && px < x + w && py >= y && py < y + h;
	}

	private void panel(GuiGraphics g, float x, float y, float w, float h, float r) {
		int left = px(x);
		int top = py(y);
		int width = px(x + w) - left;
		int height = py(y + h) - top;
		int radius = Math.round(r * k);
		Smooth.glow(g, left, top, width, height, radius, Math.round(8 * k), (color(4) & 0xFFFFFF) | 0x60000000);
		Smooth.fill(g, left, top, width, height, radius, color(2));
		// Glanz an der Oberkante
		int line = Math.max(1, Math.round(0.8f * k));
		g.fill(left + radius, top + line, left + width - radius, top + line + 1, 0x40FFFFFF);
		Smooth.outline(g, left, top, width, height, radius, Math.max(1, Math.round(0.8f * k)), color(4));
	}

	private void box(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		Smooth.fill(g, px(x), py(y), px(x + w) - px(x), py(y + h) - py(y), r * k, color);
	}

	private void border(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
		Smooth.outline(g, px(x), py(y), px(x + w) - px(x), py(y + h) - py(y), r * k, Math.max(1, Math.round(0.6f * k)), color);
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
