package com.scottydoes.craftpanion.item;

import com.scottydoes.craftpanion.CraftPanionMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

public final class CraftPanionItems {
	public static final Item RECRUITING_SEAL = register(
			"recruiting_seal",
			RecruitingSealItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
	);

	public static final Item WORKER_LEDGER = register(
			"worker_ledger",
			WorkerLedgerItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
	);

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		Identifier id = Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, name);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
			entries.accept(RECRUITING_SEAL);
			entries.accept(WORKER_LEDGER);
		});
	}

	private CraftPanionItems() {
	}
}
