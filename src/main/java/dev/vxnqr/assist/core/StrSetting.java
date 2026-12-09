package dev.vxnqr.assist.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class StrSetting extends Setting<String> {
	public StrSetting(String name, String def) {
		super(name, def);
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement e) {
		value = e.getAsString();
	}
}
