package com.scottydoes.craftpanion.expedition;

import com.scottydoes.craftpanion.config.CraftPanionConfig;

public enum ResourceRarity {
	COMMON("Common", 0xFFAAAAAA),
	UNCOMMON("Uncommon", 0xFF55FF55),
	RARE("Rare", 0xFF55FFFF),
	VALUABLE("Valuable", 0xFFFFAA00);

	private final String displayName;
	private final int color;

	ResourceRarity(String displayName, int color) {
		this.displayName = displayName;
		this.color = color;
	}

	public String getDisplayName() {
		return displayName;
	}

	public int getColor() {
		return color;
	}

	public int ticksPerStack() {
		CraftPanionConfig cfg = CraftPanionConfig.get();
		return switch (this) {
			case COMMON -> cfg.commonTicksPerStack;
			case UNCOMMON -> cfg.uncommonTicksPerStack;
			case RARE -> cfg.rareTicksPerStack;
			case VALUABLE -> cfg.valuableTicksPerStack;
		};
	}
}
