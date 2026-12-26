package com.scottydoes.craftpanion.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.scottydoes.craftpanion.CraftPanionMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CraftPanionConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("craftpanion.json");

	private static CraftPanionConfig instance = new CraftPanionConfig();

	// Halved expedition base durations (Minecraft day = 24,000 ticks)
	public int commonTicksPerStack = 12000;    // 0.5 day per full stack
	public int uncommonTicksPerStack = 24000;  // 1.0 day per full stack
	public int rareTicksPerStack = 36000;      // 1.5 days per full stack
	public int valuableTicksPerStack = 60000;  // 2.5 days per full stack
	public int minimumExpeditionTicks = 600;   // 30 seconds minimum

	public int maxWorkersPerPlayer = 0;        // 0 = unlimited
	public int maxGatherStacks = 4;
	public boolean workersInvulnerable = true;
	public boolean requireOwnerAccess = true;
	public boolean allowSampleItemGathering = true;
	public int releaseGraceTicks = 120;        // 6 seconds grace after releasing hostile workers

	public List<String> blacklistedSampleItems = new ArrayList<>(List.of(
			"minecraft:bedrock",
			"minecraft:command_block",
			"minecraft:repeating_command_block",
			"minecraft:chain_command_block",
			"minecraft:command_block_minecart",
			"minecraft:structure_block",
			"minecraft:structure_void",
			"minecraft:jigsaw",
			"minecraft:barrier",
			"minecraft:light",
			"minecraft:debug_stick",
			"minecraft:knowledge_book",
			"minecraft:spawner",
			"minecraft:trial_spawner",
			"minecraft:vault",
			"minecraft:end_portal_frame",
			"minecraft:reinforced_deepslate",
			"minecraft:budding_amethyst",
			"minecraft:dragon_egg",
			"minecraft:nether_star",
			"minecraft:beacon",
			"minecraft:elytra",
			"minecraft:totem_of_undying",
			"minecraft:heavy_core",
			"minecraft:heart_of_the_sea",
			"minecraft:conduit",
			"minecraft:enchanted_golden_apple",
			"minecraft:netherite_block",
			"minecraft:netherite_ingot"
	));

	public static CraftPanionConfig get() {
		return instance;
	}

	public static void load() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				CraftPanionConfig loaded = GSON.fromJson(reader, CraftPanionConfig.class);
				if (loaded != null) {
					if (loaded.blacklistedSampleItems == null) {
						loaded.blacklistedSampleItems = new ArrayList<>();
					}
					loaded.commonTicksPerStack = Math.max(200, loaded.commonTicksPerStack);
					loaded.uncommonTicksPerStack = Math.max(200, loaded.uncommonTicksPerStack);
					loaded.rareTicksPerStack = Math.max(200, loaded.rareTicksPerStack);
					loaded.valuableTicksPerStack = Math.max(200, loaded.valuableTicksPerStack);
					loaded.minimumExpeditionTicks = Math.max(100, loaded.minimumExpeditionTicks);
					loaded.maxGatherStacks = Math.max(1, Math.min(16, loaded.maxGatherStacks));
					instance = loaded;
				}
			} catch (Exception e) {
				CraftPanionMod.LOGGER.error("Failed to read CraftPanion config, using defaults", e);
			}
		}
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			CraftPanionMod.LOGGER.error("Failed to save CraftPanion config", e);
		}
	}
}
