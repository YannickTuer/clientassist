package dev.vxnqr.assist.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.vxnqr.assist.AssistClient;
import net.fabricmc.loader.api.FabricLoader;

/** Saves keybinds, settings and (for features marked persist) the enabled state to config/clientassist.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private Config() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("clientassist.json");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) {
			return;
		}
		try (Reader r = Files.newBufferedReader(f)) {
			JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
			for (Feature m : FeatureManager.ALL) {
				if (!root.has(m.name)) {
					continue;
				}
				JsonObject o = root.getAsJsonObject(m.name);
				if (o.has("key")) {
					m.key = o.get("key").getAsInt();
				}
				if (o.has("settings")) {
					JsonObject so = o.getAsJsonObject("settings");
					for (Setting<?> s : m.settings) {
						if (so.has(s.name)) {
							try {
								s.load(so.get(s.name));
							} catch (RuntimeException e) {
								AssistClient.LOG.warn("Bad value for {}.{}, keeping default", m.name, s.name);
							}
						}
					}
				}
				if (m.persist && o.has("enabled")) {
					m.setEnabled(o.get("enabled").getAsBoolean());
				}
			}
		} catch (IOException | RuntimeException e) {
			AssistClient.LOG.error("Could not read {}", f, e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		for (Feature m : FeatureManager.ALL) {
			JsonObject o = new JsonObject();
			o.addProperty("key", m.key);
			o.addProperty("enabled", m.persist && m.isEnabled());
			JsonObject so = new JsonObject();
			for (Setting<?> s : m.settings) {
				so.add(s.name, s.save());
			}
			o.add("settings", so);
			root.add(m.name, o);
		}
		try (Writer w = Files.newBufferedWriter(file())) {
			GSON.toJson(root, w);
		} catch (IOException e) {
			AssistClient.LOG.error("Could not write config", e);
		}
	}
}
