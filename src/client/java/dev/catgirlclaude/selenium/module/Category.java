package dev.catgirlclaude.selenium.module;

public enum Category {
	SKYBLOCK("SkyBlock"),
	CLIENT("Client");

	private final String displayName;

	Category(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}
}
