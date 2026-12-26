package com.scottydoes.craftpanion.worker;

import com.scottydoes.craftpanion.CraftPanionMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;

public final class CraftPanionAttachments {
	public static final AttachmentType<WorkerData> WORKER_DATA = AttachmentRegistry.createPersistent(
			Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "worker_data"),
			WorkerData.CODEC
	);

	public static final AttachmentType<Long> RELEASE_GRACE_UNTIL = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "release_grace_until")
	);

	public static void init() {
		// Triggers static registration during mod initialization
	}

	private CraftPanionAttachments() {
	}
}
