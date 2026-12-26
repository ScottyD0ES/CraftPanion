package com.scottydoes.craftpanion.worker;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum ReturnTarget implements StringRepresentable {
	PLAYER("player", "Return to Me"),
	MARKED_LOCATION("marked", "Marked Location"),
	HOME_BED("home_bed", "Home (Last Bed)");

	public static final Codec<ReturnTarget> CODEC = StringRepresentable.fromEnum(ReturnTarget::values);

	private final String id;
	private final String displayName;

	ReturnTarget(String id, String displayName) {
		this.id = id;
		this.displayName = displayName;
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public ReturnTarget next() {
		ReturnTarget[] all = values();
		return all[(this.ordinal() + 1) % all.length];
	}

	public static ReturnTarget byName(String name) {
		for (ReturnTarget target : values()) {
			if (target.id.equalsIgnoreCase(name)) {
				return target;
			}
		}
		return PLAYER;
	}
}
