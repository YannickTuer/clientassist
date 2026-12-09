package dev.vxnqr.assist.core;

public enum Category {
	BUILDING("Building"),
	MINING("Mining"),
	MOVEMENT("Movement"),
	RENDER("Render");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
