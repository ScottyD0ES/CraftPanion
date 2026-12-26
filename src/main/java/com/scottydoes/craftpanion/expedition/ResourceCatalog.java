package com.scottydoes.craftpanion.expedition;

import com.scottydoes.craftpanion.config.CraftPanionConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResourceCatalog {
	public static final List<Item> PRESET_ITEMS = List.of(
			// Building & Basic Materials
			Items.COBBLESTONE,
			Items.STONE,
			Items.DEEPSLATE,
			Items.OAK_LOG,
			Items.SPRUCE_LOG,
			Items.BIRCH_LOG,
			Items.DIRT,
			Items.SAND,
			Items.GRAVEL,
			Items.CLAY_BALL,
			// Ores & Minerals
			Items.COAL,
			Items.RAW_COPPER,
			Items.RAW_IRON,
			Items.IRON_INGOT,
			Items.RAW_GOLD,
			Items.GOLD_INGOT,
			Items.REDSTONE,
			Items.LAPIS_LAZULI,
			Items.QUARTZ,
			Items.GLOWSTONE_DUST,
			// High-Value Resources
			Items.DIAMOND,
			Items.EMERALD,
			Items.AMETHYST_SHARD,
			Items.ANCIENT_DEBRIS,
			// Food & Mob Drops
			Items.BREAD,
			Items.COOKED_BEEF,
			Items.GOLDEN_CARROT,
			Items.APPLE,
			Items.WHEAT,
			Items.LEATHER,
			Items.STRING,
			Items.GUNPOWDER,
			Items.SLIME_BALL,
			Items.ENDER_PEARL,
			Items.BLAZE_ROD,
			Items.OBSIDIAN
	);

	private static final Map<Item, ResourceRarity> EXPLICIT_RARITIES = Map.ofEntries(
			// Common (0.5 day / stack)
			Map.entry(Items.COBBLESTONE, ResourceRarity.COMMON),
			Map.entry(Items.STONE, ResourceRarity.COMMON),
			Map.entry(Items.DEEPSLATE, ResourceRarity.COMMON),
			Map.entry(Items.COBBLED_DEEPSLATE, ResourceRarity.COMMON),
			Map.entry(Items.DIRT, ResourceRarity.COMMON),
			Map.entry(Items.SAND, ResourceRarity.COMMON),
			Map.entry(Items.RED_SAND, ResourceRarity.COMMON),
			Map.entry(Items.GRAVEL, ResourceRarity.COMMON),
			Map.entry(Items.CLAY_BALL, ResourceRarity.COMMON),
			Map.entry(Items.NETHERRACK, ResourceRarity.COMMON),
			Map.entry(Items.BASALT, ResourceRarity.COMMON),
			Map.entry(Items.BLACKSTONE, ResourceRarity.COMMON),
			Map.entry(Items.END_STONE, ResourceRarity.COMMON),
			Map.entry(Items.OAK_LOG, ResourceRarity.COMMON),
			Map.entry(Items.SPRUCE_LOG, ResourceRarity.COMMON),
			Map.entry(Items.BIRCH_LOG, ResourceRarity.COMMON),
			Map.entry(Items.JUNGLE_LOG, ResourceRarity.COMMON),
			Map.entry(Items.ACACIA_LOG, ResourceRarity.COMMON),
			Map.entry(Items.DARK_OAK_LOG, ResourceRarity.COMMON),
			Map.entry(Items.MANGROVE_LOG, ResourceRarity.COMMON),
			Map.entry(Items.CHERRY_LOG, ResourceRarity.COMMON),
			Map.entry(Items.BAMBOO, ResourceRarity.COMMON),
			Map.entry(Items.WHEAT, ResourceRarity.COMMON),
			Map.entry(Items.CARROT, ResourceRarity.COMMON),
			Map.entry(Items.POTATO, ResourceRarity.COMMON),
			Map.entry(Items.BEETROOT, ResourceRarity.COMMON),
			Map.entry(Items.SUGAR_CANE, ResourceRarity.COMMON),
			Map.entry(Items.APPLE, ResourceRarity.COMMON),
			Map.entry(Items.BREAD, ResourceRarity.COMMON),
			Map.entry(Items.FLINT, ResourceRarity.COMMON),
			Map.entry(Items.FEATHER, ResourceRarity.COMMON),
			Map.entry(Items.STRING, ResourceRarity.COMMON),
			Map.entry(Items.BONE, ResourceRarity.COMMON),
			// Uncommon (1.0 day / stack)
			Map.entry(Items.COAL, ResourceRarity.UNCOMMON),
			Map.entry(Items.CHARCOAL, ResourceRarity.UNCOMMON),
			Map.entry(Items.RAW_COPPER, ResourceRarity.UNCOMMON),
			Map.entry(Items.COPPER_INGOT, ResourceRarity.UNCOMMON),
			Map.entry(Items.RAW_IRON, ResourceRarity.UNCOMMON),
			Map.entry(Items.IRON_INGOT, ResourceRarity.UNCOMMON),
			Map.entry(Items.REDSTONE, ResourceRarity.UNCOMMON),
			Map.entry(Items.LAPIS_LAZULI, ResourceRarity.UNCOMMON),
			Map.entry(Items.QUARTZ, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_BEEF, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_PORKCHOP, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_CHICKEN, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_MUTTON, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_SALMON, ResourceRarity.UNCOMMON),
			Map.entry(Items.COOKED_COD, ResourceRarity.UNCOMMON),
			Map.entry(Items.LEATHER, ResourceRarity.UNCOMMON),
			Map.entry(Items.GUNPOWDER, ResourceRarity.UNCOMMON),
			Map.entry(Items.NETHER_WART, ResourceRarity.UNCOMMON),
			Map.entry(Items.HONEYCOMB, ResourceRarity.UNCOMMON),
			// Rare (1.5 days / stack)
			Map.entry(Items.RAW_GOLD, ResourceRarity.RARE),
			Map.entry(Items.GOLD_INGOT, ResourceRarity.RARE),
			Map.entry(Items.GOLDEN_CARROT, ResourceRarity.RARE),
			Map.entry(Items.GOLDEN_APPLE, ResourceRarity.RARE),
			Map.entry(Items.GLOWSTONE_DUST, ResourceRarity.RARE),
			Map.entry(Items.GLOWSTONE, ResourceRarity.RARE),
			Map.entry(Items.OBSIDIAN, ResourceRarity.RARE),
			Map.entry(Items.CRYING_OBSIDIAN, ResourceRarity.RARE),
			Map.entry(Items.SLIME_BALL, ResourceRarity.RARE),
			Map.entry(Items.ENDER_PEARL, ResourceRarity.RARE),
			Map.entry(Items.BLAZE_ROD, ResourceRarity.RARE),
			Map.entry(Items.BLAZE_POWDER, ResourceRarity.RARE),
			Map.entry(Items.GHAST_TEAR, ResourceRarity.RARE),
			Map.entry(Items.MAGMA_CREAM, ResourceRarity.RARE),
			Map.entry(Items.PRISMARINE_SHARD, ResourceRarity.RARE),
			Map.entry(Items.PRISMARINE_CRYSTALS, ResourceRarity.RARE),
			Map.entry(Items.PHANTOM_MEMBRANE, ResourceRarity.RARE),
			Map.entry(Items.AMETHYST_SHARD, ResourceRarity.RARE),
			// Valuable (2.5 days / stack)
			Map.entry(Items.DIAMOND, ResourceRarity.VALUABLE),
			Map.entry(Items.DIAMOND_BLOCK, ResourceRarity.VALUABLE),
			Map.entry(Items.EMERALD, ResourceRarity.VALUABLE),
			Map.entry(Items.EMERALD_BLOCK, ResourceRarity.VALUABLE),
			Map.entry(Items.ANCIENT_DEBRIS, ResourceRarity.VALUABLE),
			Map.entry(Items.NETHERITE_SCRAP, ResourceRarity.VALUABLE),
			Map.entry(Items.SHULKER_SHELL, ResourceRarity.VALUABLE),
			Map.entry(Items.ECHO_SHARD, ResourceRarity.VALUABLE),
			Map.entry(Items.NAUTILUS_SHELL, ResourceRarity.VALUABLE),
			Map.entry(Items.BREEZE_ROD, ResourceRarity.VALUABLE)
	);

	public static boolean isGatherable(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return false;
		}
		Item item = stack.getItem();
		if (item == Items.AIR || item instanceof SpawnEggItem) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		if (CraftPanionConfig.get().blacklistedSampleItems.contains(id.toString())) {
			return false;
		}
		// Reject containers (shulker boxes, bundles), durable tools/weapons/armor, written/enchanted books
		if (stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS)) {
			return false;
		}
		if (stack.has(DataComponents.MAX_DAMAGE) || stack.has(DataComponents.EQUIPPABLE)) {
			return false;
		}
		if (stack.has(DataComponents.STORED_ENCHANTMENTS) || stack.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
			return false;
		}
		if (stack.has(DataComponents.POTION_CONTENTS)) {
			return false;
		}
		// Allow all stackable resources/materials and all food items (even unstackable foods like stews/cakes)
		if (stack.getMaxStackSize() > 1 || stack.has(DataComponents.FOOD)) {
			return true;
		}
		return false;
	}

	public static ResourceRarity classify(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return ResourceRarity.COMMON;
		}
		Item item = stack.getItem();
		ResourceRarity explicit = EXPLICIT_RARITIES.get(item);
		if (explicit != null) {
			return explicit;
		}

		// High vanilla rarity tiers map to VALUABLE / RARE
		Rarity vanillaRarity = stack.getRarity();
		if (vanillaRarity == Rarity.EPIC || vanillaRarity == Rarity.RARE) {
			return ResourceRarity.VALUABLE;
		}
		if (vanillaRarity == Rarity.UNCOMMON) {
			return ResourceRarity.RARE;
		}

		String path = BuiltInRegistries.ITEM.getKey(item).getPath().toLowerCase(Locale.ROOT);
		if (path.contains("diamond") || path.contains("emerald") || path.contains("netherite")
				|| path.contains("debris") || path.contains("shulker") || path.contains("echo")
				|| path.contains("breeze") || path.contains("nautilus") || path.contains("wither")) {
			return ResourceRarity.VALUABLE;
		}
		if (path.contains("gold") || path.contains("obsidian") || path.contains("ender")
				|| path.contains("blaze") || path.contains("ghast") || path.contains("prismarine")
				|| path.contains("amethyst") || path.contains("glowstone") || path.contains("slime")
				|| path.contains("sculk") || path.contains("magma") || path.contains("membrane")
				|| path.contains("chorus") || path.contains("sponge") || path.contains("heart")) {
			return ResourceRarity.RARE;
		}
		if (path.contains("iron") || path.contains("copper") || path.contains("coal")
				|| path.contains("redstone") || path.contains("lapis") || path.contains("quartz")
				|| path.contains("cooked") || path.contains("steak") || path.contains("honey")
				|| path.contains("leather") || path.contains("gunpowder") || path.contains("wart")
				|| path.contains("ore") || path.contains("ingot") || path.contains("brick")
				|| path.contains("glass") || path.contains("wool") || path.contains("concrete")) {
			return ResourceRarity.UNCOMMON;
		}
		return ResourceRarity.COMMON;
	}

	public static long calculateDurationTicks(ItemStack stack, int count) {
		int maxStack = Math.max(1, stack.getMaxStackSize());
		int clampedCount = Math.max(1, Math.min(count, maxStack * CraftPanionConfig.get().maxGatherStacks));
		ResourceRarity rarity = classify(stack);
		double stackMultiplier = (double) clampedCount / (double) maxStack;
		long ticks = Math.round(rarity.ticksPerStack() * stackMultiplier);
		return Math.max(CraftPanionConfig.get().minimumExpeditionTicks, ticks);
	}

	public static List<ItemStack> buildRewardStacks(Item item, int totalCount) {
		int maxStack = Math.max(1, item.getDefaultMaxStackSize());
		int remaining = Math.max(1, totalCount);
		java.util.ArrayList<ItemStack> stacks = new java.util.ArrayList<>();
		while (remaining > 0) {
			int take = Math.min(remaining, maxStack);
			stacks.add(new ItemStack(item, take));
			remaining -= take;
		}
		return stacks;
	}

	public static String formatDuration(long ticks) {
		if (ticks <= 0) {
			return "Arriving now";
		}
		long totalSeconds = Math.max(1, ticks / 20L);
		if (ticks < 2400L) {
			if (totalSeconds < 60) {
				return totalSeconds + "s";
			}
			long mins = totalSeconds / 60;
			long secs = totalSeconds % 60;
			return secs > 0 ? mins + "m " + secs + "s" : mins + "m";
		}
		double mcDays = ticks / 24000.0;
		long mins = Math.max(1, Math.round(totalSeconds / 60.0));
		return String.format(Locale.ROOT, "%.2f MC days (~%dm)", mcDays, mins);
	}

	private ResourceCatalog() {
	}
}
