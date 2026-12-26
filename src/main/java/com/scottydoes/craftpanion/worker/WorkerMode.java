package com.scottydoes.craftpanion.worker;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum WorkerMode implements StringRepresentable {
	FOLLOW("follow", "Following"),
	STAY("stay", "Staying"),
	GO_MARKED("go_marked", "Heading to Post"),
	GO_HOME("go_home", "Heading Home");

	public static final Codec<WorkerMode> CODEC = StringRepresentable.fromEnum(WorkerMode::values);

	private final String id;
	private final String displayName;

	WorkerMode(String id, String displayName) {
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

	public static WorkerMode byName(String name) {
		for (WorkerMode mode : values()) {
			if (mode.id.equalsIgnoreCase(name)) {
				return mode;
			}
		}
		return FOLLOW;
	}
}
