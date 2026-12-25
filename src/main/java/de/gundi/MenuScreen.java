package de.gundi;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Nur Oberfläche: Die Schalter merken sich an/aus, lösen aber nichts im Spiel aus. */
public class MenuScreen extends Screen {
	// Das Menü wird auf 640 x 360 gezeichnet und an die Fenstergröße angepasst.
	private static final int BASE_W = 640;
	private static final int BASE_H = 360;

	private static final String[] TABS = {"BYPASS", "FINDER", "VISUALS", "MISC", "MACROS", "OPTION"};
	private static final String[][] MODULES = {
			{"SpeedMine", "AutoMine", "AutoFarm"},
			{"Slot 1", "Slot 2", "Slot 3", "Slot 4"},
			{"Fullbright", "Zoom", "Zeit ändern", "Low Fire"},
			{"Toggle Sprint", "Toggle Sneak", "Keystrokes", "CPS"},
			{"Makro 1", "Makro 2", "Makro 3", "Makro 4"},
			{"Themes", "Keybinds", "Configs", "HUD-Editor"}
	};

	// Farbthemen: Akzent, Schrift auf Akzent, Fläche, Karte, Rand, Nebentext
	private static final String[] THEME_NAMES = {"Sakura", "Lila", "Frost"};
	private static final int[][] THEMES = {
			{0xFFFFB3D9, 0xFF2A0E1E, 0xC22A0E1E, 0x30E88BC0, 0x8CE88BC0, 0xFFF6DBEA},
			{0xFF8B5CF6, 0xFFFFFFFF, 0xC2181030, 0x308B5CF6, 0x8C8B5CF6, 0xFFE4DCFA},
			{0xFFF2F4FF, 0xFF0C0E14, 0xC20C0E14, 0x24FFFFFF, 0x60FFFFFF, 0xFFE2E6F5}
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

	private float scale() {
		return Math.min(width / (float) BASE_W, height / (float) BASE_H);
	}

	private float offsetX() {
		return (width - BASE_W * scale()) / 2f;
	}

	private float offsetY() {
		return (height - BASE_H * scale()) / 2f;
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
		g.pose().pushMatrix();
		g.pose().translate(offsetX(), offsetY());
		g.pose().scale(scale(), scale());

		// Kopfleiste mit Spielername
		panel(g, 150, 10, 340, 30, 15);
		g.drawString(font, "GUNDI BYPASS", 166, 21, color(0));
		String name = minecraft.getUser().getName();
		int chip = font.width(name) + 26;
		int chipX = 482 - chip;
		roundRect(g, chipX, 15, chip, 20, 10, color(3));
		g.fill(chipX + 7, 20, chipX + 17, 30, 0xFF7DD3FC);
		g.drawString(font, name, chipX + 21, 21, WHITE);

		// Modulkarten
		panel(g, 55, 50, 365, 250, 17);
		g.drawString(font, TABS[tab], 72, 66, WHITE);
		for (int i = 0; i < MODULES[tab].length; i++) {
			int x = cardX(i);
			int y = cardY(i);
			boolean on = enabled.contains(key(i));
			roundRect(g, x, y, 162, 86, 12, color(3));
			outline(g, x, y, 162, 86, 12, i == selected ? color(0) : color(4));
			g.drawString(font, MODULES[tab][i], x + 12, y + 64, WHITE);
			if (isThemeCard(i)) {
				g.drawString(font, THEME_NAMES[theme], x + 12, y + 14, color(0));
				continue;
			}
			// Schalter
			roundRect(g, x + 122, y + 10, 28, 16, 8, on ? color(0) : (color(2) | 0xFF000000));
			roundRect(g, x + (on ? 136 : 124), y + 12, 12, 12, 6, on ? color(1) : WHITE);
		}

		// Infofeld rechts
		panel(g, 430, 50, 155, 250, 17);
		g.drawString(font, MODULES[tab][selected], 446, 66, WHITE);
		g.drawString(font, isThemeCard(selected) ? THEME_NAMES[theme] : enabled.contains(key(selected)) ? "Eingeschaltet" : "Ausgeschaltet", 446, 82, color(5));
		g.drawString(font, "Nur Menü,", 446, 264, color(5));
		g.drawString(font, "ohne Funktion", 446, 276, color(5));

		// Leiste unten
		panel(g, 110, 312, 420, 36, 18);
		for (int i = 0; i < TABS.length; i++) {
			int x = 114 + i * 69;
			if (i == tab) {
				roundRect(g, x, 316, 67, 28, 14, color(0));
			}
			g.drawString(font, TABS[i], x + 34 - font.width(TABS[i]) / 2, 326, i == tab ? color(1) : WHITE, i != tab);
		}

		g.pose().popMatrix();
		super.render(g, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		double x = (event.x() - offsetX()) / scale();
		double y = (event.y() - offsetY()) / scale();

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

	private static void panel(GuiGraphics g, int x, int y, int w, int h, int r) {
		roundRect(g, x, y, w, h, r, color(2));
		outline(g, x, y, w, h, r, color(4));
	}

	private static int inset(int row, int r) {
		double dy = r - row - 0.5;
		return (int) Math.round(r - Math.sqrt(r * r - dy * dy));
	}

	private static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		for (int i = 0; i < r; i++) {
			int in = inset(i, r);
			g.fill(x + in, y + i, x + w - in, y + i + 1, color);
			g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
		}
		if (h > 2 * r) {
			g.fill(x, y + r, x + w, y + h - r, color);
		}
	}

	private static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		int previous = r;
		for (int i = 0; i < r; i++) {
			int in = inset(i, r);
			int end = Math.max(in + 1, previous);
			g.fill(x + in, y + i, x + end, y + i + 1, color);
			g.fill(x + w - end, y + i, x + w - in, y + i + 1, color);
			g.fill(x + in, y + h - i - 1, x + end, y + h - i, color);
			g.fill(x + w - end, y + h - i - 1, x + w - in, y + h - i, color);
			previous = in;
		}
		g.fill(x + r, y, x + w - r, y + 1, color);
		g.fill(x + r, y + h - 1, x + w - r, y + h, color);
		g.fill(x, y + r, x + 1, y + h - r, color);
		g.fill(x + w - 1, y + r, x + w, y + h - r, color);
	}
}
