package dev.vxnqr.assist.core;

public enum Category {
	BUILDING("Building"),
	MINING("Mining"),
	MOVEMENT("Movement"),
	COMBAT("Combat"),
	PLAYER("Player"),
	RENDER("Render");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
