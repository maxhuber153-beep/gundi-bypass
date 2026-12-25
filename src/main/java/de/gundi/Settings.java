package de.gundi;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Menü-Einstellungen, gespeichert in config/gundi.properties. */
final class Settings {
	static final String[] NAMES = {"Farbe", "Größe", "Deckkraft", "Leuchten", "Spielername", "Infofeld"};
	static final String[][] CHOICES = {
			{"Lila", "Sakura", "Frost"},
			{"Klein", "Mittel", "Groß"},
			{"Leicht", "Mittel", "Stark"},
			{"An", "Aus"},
			{"Zeigen", "Verstecken"},
			{"An", "Aus"}
	};
	private static final int[] DEFAULTS = {0, 1, 1, 0, 0, 0};
	private static final int[] values = DEFAULTS.clone();
	private static boolean loaded;

	private Settings() {
	}

	static int get(int setting) {
		load();
		return values[setting];
	}

	static void set(int setting, int value) {
		load();
		values[setting] = value;
		save();
	}

	static void reset() {
		System.arraycopy(DEFAULTS, 0, values, 0, values.length);
		save();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("gundi.properties");
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (!Files.exists(file())) {
			return;
		}
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(file())) {
			properties.load(reader);
			for (int i = 0; i < values.length; i++) {
				int value = Integer.parseInt(properties.getProperty("s" + i, "" + DEFAULTS[i]));
				if (value >= 0 && value < CHOICES[i].length) {
					values[i] = value;
				}
			}
		} catch (IOException | IllegalArgumentException e) {
			System.err.println("[Gundi] Einstellungen nicht lesbar: " + e.getMessage());
		}
	}

	private static void save() {
		Properties properties = new Properties();
		for (int i = 0; i < values.length; i++) {
			properties.setProperty("s" + i, "" + values[i]);
		}
		try (Writer writer = Files.newBufferedWriter(file())) {
			properties.store(writer, "Gundi Bypass");
		} catch (IOException e) {
			System.err.println("[Gundi] Einstellungen nicht gespeichert: " + e.getMessage());
		}
	}
}
