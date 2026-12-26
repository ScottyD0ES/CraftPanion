package com.scottydoes.craftpanion.worker;

import com.scottydoes.craftpanion.CraftPanionMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class CraftPanionTags {
	public static final TagKey<EntityType<?>> RECRUITABLE_WORKERS = TagKey.create(
			Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "recruitable_workers")
	);

	private CraftPanionTags() {
	}
}
