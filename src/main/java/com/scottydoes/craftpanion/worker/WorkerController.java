package com.scottydoes.craftpanion.worker;

import com.scottydoes.craftpanion.CraftPanionMod;
import com.scottydoes.craftpanion.config.CraftPanionConfig;
import com.scottydoes.craftpanion.expedition.ResourceCatalog;
import com.scottydoes.craftpanion.expedition.WorkerSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class WorkerController {
	private static final double FOLLOW_START_DIST_SQ = 12.25;  // 3.5 blocks
	private static final double FOLLOW_STOP_DIST_SQ = 6.25;    // 2.5 blocks
	private static final double TELEPORT_DIST_SQ = 484.0;      // 22 blocks
	private static final double TARGET_ARRIVE_DIST_SQ = 6.25;  // 2.5 blocks
	private static final double TARGET_TELEPORT_DIST_SQ = 1024.0; // 32 blocks

	private WorkerController() {
	}

	public static boolean isEligibleMob(Entity entity) {
		return entity instanceof Mob mob
				&& BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(mob.getType()).is(CraftPanionTags.RECRUITABLE_WORKERS);
	}

	public static boolean isWorker(Entity entity) {
		return entity instanceof Mob mob && mob.hasAttached(CraftPanionAttachments.WORKER_DATA);
	}

	public static Optional<WorkerData> getWorkerData(Mob mob) {
		return Optional.ofNullable(mob.getAttached(CraftPanionAttachments.WORKER_DATA));
	}

	public static boolean canManage(ServerPlayer player, WorkerData data) {
		if (!CraftPanionConfig.get().requireOwnerAccess) {
			return true;
		}
		return data.ownerUuid().equals(player.getUUID());
	}

	public static boolean isInReleaseGrace(Mob mob, LivingEntity potentialTarget) {
		if (potentialTarget == null || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		Long graceUntil = mob.getAttached(CraftPanionAttachments.RELEASE_GRACE_UNTIL);
		if (graceUntil == null) {
			return false;
		}
		long now = level.getLevelData().getGameTime();
		if (now >= graceUntil) {
			mob.removeAttached(CraftPanionAttachments.RELEASE_GRACE_UNTIL);
			return false;
		}
		return true;
	}

	public static String getBaseMobName(Mob mob, WorkerData data) {
		if (data.originalCustomName().isPresent() && !data.originalCustomName().get().isBlank()) {
			return data.originalCustomName().get();
		}
		return mob.getType().getDescription().getString();
	}

	public static void updateNameplate(Mob mob, WorkerData data) {
		String base = getBaseMobName(mob, data);
		String status = data.totalLootItems() > 0 ? "Loot Ready!" : data.mode().getDisplayName();
		Component label = Component.literal("[Worker] ").withStyle(ChatFormatting.GOLD)
				.append(Component.literal(base).withStyle(ChatFormatting.WHITE))
				.append(Component.literal(" (" + status + ")").withStyle(
						data.totalLootItems() > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY
				));
		mob.setCustomName(label);
		mob.setCustomNameVisible(true);
	}

	public static boolean recruit(ServerPlayer player, Mob mob) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		if (!isEligibleMob(mob)) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.not_eligible").withStyle(ChatFormatting.RED));
			return false;
		}
		Optional<WorkerData> existing = getWorkerData(mob);
		if (existing.isPresent()) {
			if (!canManage(player, existing.get())) {
				player.sendSystemMessage(Component.translatable("message.craftpanion.already_owned", getBaseMobName(mob, existing.get()))
						.withStyle(ChatFormatting.RED));
			}
			return false;
		}

		WorkerSavedData savedData = WorkerSavedData.get(level.getServer());
		int maxWorkers = CraftPanionConfig.get().maxWorkersPerPlayer;
		if (maxWorkers > 0 && savedData.countWorkersForOwner(player.getUUID()) >= maxWorkers) {
			player.sendSystemMessage(Component.literal("You already have the maximum number of workers (" + maxWorkers + ").")
					.withStyle(ChatFormatting.RED));
			return false;
		}

		Optional<String> origName = mob.hasCustomName() && mob.getCustomName() != null
				? Optional.of(mob.getCustomName().getString())
				: Optional.empty();
		boolean hadVisible = mob.isCustomNameVisible();

		WorkerData data = new WorkerData(
				UUID.randomUUID(),
				player.getUUID(),
				player.getName().getString(),
				WorkerMode.FOLLOW,
				Optional.of(GlobalPos.of(level.dimension(), mob.blockPosition())),
				origName,
				hadVisible,
				List.of()
		);

		mob.setAttached(CraftPanionAttachments.WORKER_DATA, data);
		mob.setPersistenceRequired();
		pacifyMob(mob);
		updateNameplate(mob, data);
		syncRecord(level.getServer(), mob, data);

		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 14, 0.4, 0.4, 0.4, 0.05);
		level.playSound(null, mob.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8f, 1.2f);

		player.sendSystemMessage(Component.translatable("message.craftpanion.recruited", getBaseMobName(mob, data))
				.withStyle(ChatFormatting.GREEN));
		return true;
	}

	public static void pacifyMob(Mob mob) {
		mob.setTarget(null);
		mob.setLastHurtByMob(null);
		mob.setLastHurtByPlayer((Player) null, 0);
		mob.setAggressive(false);
		mob.setHealth(mob.getMaxHealth());
		mob.clearFire();
		if (mob instanceof AbstractPiglin piglin) {
			piglin.setImmuneToZombification(true);
		}
	}

	public static void tickWorker(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty()) {
			return;
		}
		WorkerData data = opt.get();

		// Keep worker safe, pacified, and floating in water
		mob.setTarget(null);
		mob.setAggressive(false);
		if (mob.isOnFire()) {
			mob.clearFire();
		}
		if (mob.getHealth() < mob.getMaxHealth()) {
			mob.setHealth(mob.getMaxHealth());
		}
		if (mob instanceof AbstractPiglin piglin) {
			piglin.setImmuneToZombification(true);
		}
		if (mob.isInWater() && mob.getRandom().nextFloat() < 0.8f) {
			mob.getJumpControl().jump();
		}

		MinecraftServer server = level.getServer();
		ServerPlayer owner = server.getPlayerList().getPlayer(data.ownerUuid());

		// Sync position periodically to WorkerSavedData for the Ledger
		if (mob.tickCount % 40 == 0) {
			syncRecord(server, mob, data);
		}

		switch (data.mode()) {
			case STAY -> {
				mob.getNavigation().stop();
				if (owner != null && owner.level() == level && mob.distanceToSqr(owner) < 64.0) {
					mob.getLookControl().setLookAt(owner, 10.0f, (float) mob.getMaxHeadXRot());
				}
			}
			case FOLLOW -> {
				if (owner == null || owner.isSpectator()) {
					mob.getNavigation().stop();
					return;
				}
				if (owner.level() != level) {
					teleportWorkerTo(mob, (ServerLevel) owner.level(), findSafeNearPos((ServerLevel) owner.level(), owner.blockPosition()));
					return;
				}
				double distSq = mob.distanceToSqr(owner);
				mob.getLookControl().setLookAt(owner, 10.0f, (float) mob.getMaxHeadXRot());
				if (distSq > TELEPORT_DIST_SQ) {
					teleportWorkerTo(mob, level, findSafeNearPos(level, owner.blockPosition()));
					mob.getNavigation().stop();
				} else if (distSq > FOLLOW_START_DIST_SQ) {
					if (mob.tickCount % 5 == 0) {
						mob.getNavigation().moveTo(owner, 1.15);
					}
				} else if (distSq < FOLLOW_STOP_DIST_SQ) {
					mob.getNavigation().stop();
				}
			}
			case GO_MARKED -> {
				if (data.markedPos().isEmpty()) {
					setMode(mob, WorkerMode.STAY);
					return;
				}
				moveOrTeleportToGoal(mob, data, data.markedPos().get());
			}
			case GO_HOME -> {
				Optional<GlobalPos> home = resolvePlayerBed(server, data.ownerUuid());
				if (home.isEmpty()) {
					setMode(mob, WorkerMode.STAY);
					return;
				}
				moveOrTeleportToGoal(mob, data, home.get());
			}
		}
	}

	private static void moveOrTeleportToGoal(Mob mob, WorkerData data, GlobalPos goal) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		MinecraftServer server = level.getServer();
		ServerLevel targetLevel = server.getLevel(goal.dimension());
		if (targetLevel == null) {
			setMode(mob, WorkerMode.STAY);
			return;
		}
		Vec3 goalCenter = Vec3.atBottomCenterOf(goal.pos());
		if (targetLevel != level) {
			Entity moved = teleportWorkerTo(mob, targetLevel, findSafeNearPos(targetLevel, goal.pos()));
			if (moved instanceof Mob movedMob) {
				setMode(movedMob, WorkerMode.STAY);
			}
			return;
		}
		double distSq = mob.position().distanceToSqr(goalCenter);
		if (distSq <= TARGET_ARRIVE_DIST_SQ) {
			mob.getNavigation().stop();
			setMode(mob, WorkerMode.STAY);
		} else if (distSq > TARGET_TELEPORT_DIST_SQ) {
			teleportWorkerTo(mob, targetLevel, findSafeNearPos(targetLevel, goal.pos()));
			mob.getNavigation().stop();
			setMode(mob, WorkerMode.STAY);
		} else if (mob.tickCount % 10 == 0) {
			boolean started = mob.getNavigation().moveTo(goalCenter.x, goalCenter.y, goalCenter.z, 1.1);
			if (!started && distSq > 64.0) {
				teleportWorkerTo(mob, targetLevel, findSafeNearPos(targetLevel, goal.pos()));
				setMode(mob, WorkerMode.STAY);
			}
		}
	}

	public static void setMode(Mob mob, WorkerMode newMode) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		WorkerData updated = opt.get().withMode(newMode);
		mob.setAttached(CraftPanionAttachments.WORKER_DATA, updated);
		if (newMode == WorkerMode.STAY) {
			mob.getNavigation().stop();
		}
		updateNameplate(mob, updated);
		syncRecord(level.getServer(), mob, updated);
	}

	public static void setMarkedLocation(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		GlobalPos pos = GlobalPos.of(level.dimension(), mob.blockPosition());
		WorkerData updated = opt.get().withMarkedPos(pos);
		mob.setAttached(CraftPanionAttachments.WORKER_DATA, updated);
		syncRecord(level.getServer(), mob, updated);
		level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1.0, mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
		player.sendSystemMessage(Component.translatable("message.craftpanion.marked_location",
				getBaseMobName(mob, updated), pos.pos().getX(), pos.pos().getY(), pos.pos().getZ())
				.withStyle(ChatFormatting.AQUA));
	}

	public static void sendToMarkedLocation(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty()) {
			return;
		}
		WorkerData data = opt.get();
		if (data.markedPos().isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.no_marked_location", getBaseMobName(mob, data))
					.withStyle(ChatFormatting.YELLOW));
			return;
		}
		setMode(mob, WorkerMode.GO_MARKED);
		player.sendSystemMessage(Component.translatable("message.craftpanion.going_marked", getBaseMobName(mob, data))
				.withStyle(ChatFormatting.AQUA));
	}

	public static void sendHome(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		WorkerData data = opt.get();
		Optional<GlobalPos> bed = resolvePlayerBed(level.getServer(), player.getUUID());
		if (bed.isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.no_home_bed").withStyle(ChatFormatting.YELLOW));
			return;
		}
		setMode(mob, WorkerMode.GO_HOME);
		player.sendSystemMessage(Component.translatable("message.craftpanion.going_home", getBaseMobName(mob, data))
				.withStyle(ChatFormatting.AQUA));
	}

	public static int collectLoot(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return 0;
		}
		WorkerData data = opt.get();
		int total = data.totalLootItems();
		if (total <= 0) {
			return 0;
		}
		for (ItemStack stack : data.storedLoot()) {
			if (stack.isEmpty()) {
				continue;
			}
			ItemStack copy = stack.copy();
			if (!player.getInventory().add(copy)) {
				player.spawnAtLocation(level, copy);
			}
		}
		WorkerData cleared = data.withClearedLoot();
		mob.setAttached(CraftPanionAttachments.WORKER_DATA, cleared);
		updateNameplate(mob, cleared);
		syncRecord(level.getServer(), mob, cleared);
		level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.1f);
		player.sendSystemMessage(Component.translatable("message.craftpanion.loot_collected", total, getBaseMobName(mob, cleared))
				.withStyle(ChatFormatting.GREEN));
		return total;
	}

	public static void releaseWorker(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		collectLoot(player, mob);
		WorkerData data = getWorkerData(mob).orElse(opt.get());
		String baseName = getBaseMobName(mob, data);

		mob.removeAttached(CraftPanionAttachments.WORKER_DATA);
		long graceUntil = level.getLevelData().getGameTime() + CraftPanionConfig.get().releaseGraceTicks;
		mob.setAttached(CraftPanionAttachments.RELEASE_GRACE_UNTIL, graceUntil);

		if (data.originalCustomName().isPresent()) {
			mob.setCustomName(Component.literal(data.originalCustomName().get()));
			mob.setCustomNameVisible(data.hadCustomNameVisible());
		} else {
			mob.setCustomName(null);
			mob.setCustomNameVisible(false);
		}
		mob.setTarget(null);
		WorkerSavedData.get(level.getServer()).removeWorker(data.workerId());

		level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.8, mob.getZ(), 10, 0.3, 0.3, 0.3, 0.04);
		player.sendSystemMessage(Component.translatable("message.craftpanion.released", baseName).withStyle(ChatFormatting.YELLOW));
	}

	public static void dismissWorker(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		collectLoot(player, mob);
		WorkerData data = opt.get();
		String baseName = getBaseMobName(mob, data);

		WorkerSavedData.get(level.getServer()).removeWorker(data.workerId());
		level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 0.8, mob.getZ(), 16, 0.35, 0.4, 0.35, 0.05);
		level.playSound(null, mob.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.6f, 1.3f);
		mob.discard();

		player.sendSystemMessage(Component.translatable("message.craftpanion.dismissed", baseName).withStyle(ChatFormatting.GRAY));
	}

	public static boolean startExpedition(ServerPlayer player, Mob mob, Identifier itemId, int requestedCount, ReturnTarget returnTarget) {
		Optional<WorkerData> opt = getWorkerData(mob);
		if (opt.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
			return false;
		}
		WorkerData data = opt.get();
		if (!canManage(player, data)) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.not_owner").withStyle(ChatFormatting.RED));
			return false;
		}

		Item item = BuiltInRegistries.ITEM.getValue(itemId);
		ItemStack sample = new ItemStack(item);
		if (!ResourceCatalog.isGatherable(sample)) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.invalid_item", sample.getHoverName())
					.withStyle(ChatFormatting.RED));
			return false;
		}

		if (returnTarget == ReturnTarget.MARKED_LOCATION && data.markedPos().isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.no_marked_location", getBaseMobName(mob, data))
					.withStyle(ChatFormatting.YELLOW));
			return false;
		}
		if (returnTarget == ReturnTarget.HOME_BED && resolvePlayerBed(level.getServer(), player.getUUID()).isEmpty()) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.no_home_bed").withStyle(ChatFormatting.YELLOW));
			return false;
		}

		int maxAllowed = Math.max(1, sample.getMaxStackSize()) * CraftPanionConfig.get().maxGatherStacks;
		int clampedCount = Math.max(1, Math.min(requestedCount, maxAllowed));
		long durationTicks = ResourceCatalog.calculateDurationTicks(sample, clampedCount);

		// Serialize full mob NBT so type, trades, gear, and attachments survive the expedition untouched
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		mob.saveWithoutId(output);
		CompoundTag savedEntityTag = output.buildResult();
		String entityTypeId = EntityType.getKey(mob.getType()).toString();
		String baseName = getBaseMobName(mob, data);

		WorkerSavedData.ActiveExpedition expedition = new WorkerSavedData.ActiveExpedition(
				itemId,
				clampedCount,
				0L,
				durationTicks,
				returnTarget,
				entityTypeId,
				savedEntityTag
		);

		WorkerSavedData savedData = WorkerSavedData.get(level.getServer());
		WorkerSavedData.WorkerRecord record = new WorkerSavedData.WorkerRecord(
				data.workerId(),
				data.ownerUuid(),
				baseName,
				entityTypeId,
				data.mode(),
				data.markedPos(),
				Optional.of(GlobalPos.of(level.dimension(), mob.blockPosition())),
				data.totalLootItems(),
				Optional.of(expedition)
		);
		savedData.putWorker(record);

		// Departure visual & sound effect
		level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.8, mob.getZ(), 24, 0.4, 0.5, 0.4, 0.1);
		level.playSound(null, mob.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.NEUTRAL, 0.7f, 1.2f);
		mob.discard();

		player.sendSystemMessage(Component.translatable(
				"message.craftpanion.expedition_started",
				baseName,
				clampedCount,
				sample.getHoverName(),
				ResourceCatalog.formatDuration(durationTicks)
		).withStyle(ChatFormatting.AQUA));
		return true;
	}

	public static boolean tryCompleteExpedition(MinecraftServer server, WorkerSavedData.WorkerRecord record) {
		if (record.expedition().isEmpty()) {
			return false;
		}
		WorkerSavedData.ActiveExpedition exp = record.expedition().get();
		ServerPlayer owner = server.getPlayerList().getPlayer(record.ownerUuid());

		// Determine return destination
		ServerLevel targetLevel = null;
		BlockPos targetPos = null;
		WorkerMode postMode = WorkerMode.STAY;

		switch (exp.returnTarget()) {
			case PLAYER -> {
				if (owner == null) {
					// Wait until owner logs back in so we deliver right to them
					return false;
				}
				targetLevel = (ServerLevel) owner.level();
				targetPos = findSafeNearPos(targetLevel, owner.blockPosition());
				postMode = WorkerMode.FOLLOW;
			}
			case MARKED_LOCATION -> {
				if (record.markedPos().isPresent()) {
					GlobalPos gp = record.markedPos().get();
					targetLevel = server.getLevel(gp.dimension());
					if (targetLevel != null) {
						targetPos = findSafeNearPos(targetLevel, gp.pos());
					}
				}
			}
			case HOME_BED -> {
				Optional<GlobalPos> bed = resolvePlayerBed(server, record.ownerUuid());
				if (bed.isPresent()) {
					targetLevel = server.getLevel(bed.get().dimension());
					if (targetLevel != null) {
						targetPos = findSafeNearPos(targetLevel, bed.get().pos());
					}
				}
			}
		}

		// Graceful fallback if marked location / bed was unavailable
		if (targetLevel == null || targetPos == null) {
			if (owner != null) {
				targetLevel = (ServerLevel) owner.level();
				targetPos = findSafeNearPos(targetLevel, owner.blockPosition());
				postMode = WorkerMode.FOLLOW;
			} else if (record.lastKnownPos().isPresent()) {
				GlobalPos last = record.lastKnownPos().get();
				targetLevel = server.getLevel(last.dimension());
				if (targetLevel != null) {
					targetPos = findSafeNearPos(targetLevel, last.pos());
				}
			}
		}
		if (targetLevel == null || targetPos == null) {
			return false;
		}

		// Recreate exact mob from saved NBT
		Identifier typeId = Identifier.tryParse(exp.entityTypeId());
		EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(
				typeId != null ? typeId : Identifier.withDefaultNamespace("villager")
		);
		CompoundTag tagCopy = exp.savedEntityTag().copy();
		tagCopy.remove("UUID");
		tagCopy.remove("Pos");

		final ServerLevel spawnLevel = targetLevel;
		final BlockPos spawnPos = targetPos;
		Entity recreated = EntityType.loadEntityRecursive(entityType, tagCopy, spawnLevel, EntitySpawnReason.LOAD, entity -> {
			entity.snapTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, entity.getYRot(), 0.0f);
			return entity;
		});

		if (!(recreated instanceof Mob mob)) {
			CraftPanionMod.LOGGER.error("Failed to recreate worker entity {} for worker {}", exp.entityTypeId(), record.workerId());
			return false;
		}

		// Build reward stacks and attach to worker's pack
		Item rewardItem = BuiltInRegistries.ITEM.getValue(exp.targetItemId());
		List<ItemStack> rewards = ResourceCatalog.buildRewardStacks(rewardItem, exp.targetCount());

		WorkerData restoredData = getWorkerData(mob).orElse(new WorkerData(
				record.workerId(),
				record.ownerUuid(),
				owner != null ? owner.getName().getString() : "Owner",
				postMode,
				record.markedPos(),
				Optional.of(record.displayName()),
				false,
				List.of()
		));
		WorkerData updatedData = restoredData.withMode(postMode).withAddedLoot(rewards);
		mob.setAttached(CraftPanionAttachments.WORKER_DATA, updatedData);
		mob.setPersistenceRequired();
		pacifyMob(mob);
		updateNameplate(mob, updatedData);

		spawnLevel.addFreshEntity(mob);
		spawnLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 1.0, mob.getZ(), 18, 0.4, 0.5, 0.4, 0.08);
		spawnLevel.playSound(null, mob.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6f, 1.3f);

		WorkerSavedData.get(server).putWorker(new WorkerSavedData.WorkerRecord(
				updatedData.workerId(),
				updatedData.ownerUuid(),
				getBaseMobName(mob, updatedData),
				exp.entityTypeId(),
				updatedData.mode(),
				updatedData.markedPos(),
				Optional.of(GlobalPos.of(spawnLevel.dimension(), mob.blockPosition())),
				updatedData.totalLootItems(),
				Optional.empty()
		));

		if (owner != null) {
			ItemStack iconSample = new ItemStack(rewardItem);
			owner.sendSystemMessage(Component.translatable(
					"message.craftpanion.expedition_returned",
					getBaseMobName(mob, updatedData),
					exp.targetCount(),
					iconSample.getHoverName()
			).withStyle(ChatFormatting.GREEN));
		}
		return true;
	}

	public static boolean handleRemoteLedgerAction(ServerPlayer player, UUID workerId, String action) {
		MinecraftServer server = ((ServerLevel) player.level()).getServer();
		WorkerSavedData savedData = WorkerSavedData.get(server);
		Optional<WorkerSavedData.WorkerRecord> recOpt = savedData.getWorker(workerId);
		if (recOpt.isEmpty()) {
			return false;
		}
		WorkerSavedData.WorkerRecord record = recOpt.get();
		if (CraftPanionConfig.get().requireOwnerAccess && !record.ownerUuid().equals(player.getUUID())) {
			player.sendSystemMessage(Component.translatable("message.craftpanion.not_owner").withStyle(ChatFormatting.RED));
			return false;
		}
		if (record.expedition().isPresent()) {
			String left = ResourceCatalog.formatDuration(record.expedition().get().remainingTicks());
			player.sendSystemMessage(Component.translatable("message.craftpanion.still_on_expedition", record.displayName(), left)
					.withStyle(ChatFormatting.YELLOW));
			return false;
		}

		Mob mob = findLoadedOrForceLoadedWorker(server, record);
		if (mob == null) {
			player.sendSystemMessage(Component.literal("Could not locate " + record.displayName() + " in the world.")
					.withStyle(ChatFormatting.RED));
			return false;
		}

		switch (action) {
			case "recall" -> {
				ServerLevel playerLevel = (ServerLevel) player.level();
				Entity moved = teleportWorkerTo(mob, playerLevel, findSafeNearPos(playerLevel, player.blockPosition()));
				if (moved instanceof Mob movedMob) {
					setMode(movedMob, WorkerMode.FOLLOW);
				}
				player.sendSystemMessage(Component.translatable("message.craftpanion.recalled", record.displayName())
						.withStyle(ChatFormatting.GREEN));
				return true;
			}
			case "go_marked" -> {
				if (record.markedPos().isEmpty()) {
					player.sendSystemMessage(Component.translatable("message.craftpanion.no_marked_location", record.displayName())
							.withStyle(ChatFormatting.YELLOW));
					return false;
				}
				GlobalPos gp = record.markedPos().get();
				ServerLevel dst = server.getLevel(gp.dimension());
				if (dst != null) {
					Entity moved = teleportWorkerTo(mob, dst, findSafeNearPos(dst, gp.pos()));
					if (moved instanceof Mob movedMob) {
						setMode(movedMob, WorkerMode.STAY);
					}
					player.sendSystemMessage(Component.translatable("message.craftpanion.going_marked", record.displayName())
							.withStyle(ChatFormatting.AQUA));
					return true;
				}
			}
			case "go_home" -> {
				Optional<GlobalPos> bed = resolvePlayerBed(server, player.getUUID());
				if (bed.isEmpty()) {
					player.sendSystemMessage(Component.translatable("message.craftpanion.no_home_bed").withStyle(ChatFormatting.YELLOW));
					return false;
				}
				ServerLevel dst = server.getLevel(bed.get().dimension());
				if (dst != null) {
					Entity moved = teleportWorkerTo(mob, dst, findSafeNearPos(dst, bed.get().pos()));
					if (moved instanceof Mob movedMob) {
						setMode(movedMob, WorkerMode.STAY);
					}
					player.sendSystemMessage(Component.translatable("message.craftpanion.going_home", record.displayName())
							.withStyle(ChatFormatting.AQUA));
					return true;
				}
			}
			case "dismiss" -> {
				dismissWorker(player, mob);
				return true;
			}
		}
		return false;
	}

	public static Mob findLoadedOrForceLoadedWorker(MinecraftServer server, WorkerSavedData.WorkerRecord record) {
		// 1. Search currently loaded entities across all dimensions
		for (ServerLevel level : server.getAllLevels()) {
			for (Entity entity : level.getAllEntities()) {
				if (entity instanceof Mob mob) {
					Optional<WorkerData> data = getWorkerData(mob);
					if (data.isPresent() && data.get().workerId().equals(record.workerId())) {
						return mob;
					}
				}
			}
		}
		// 2. If parked in an unloaded chunk, briefly load that chunk to locate the worker
		if (record.lastKnownPos().isPresent()) {
			GlobalPos last = record.lastKnownPos().get();
			ServerLevel level = server.getLevel(last.dimension());
			if (level != null) {
				ChunkPos chunkPos = ChunkPos.containing(last.pos());
				boolean wasForced = level.getForceLoadedChunks().contains(chunkPos.pack());
				if (!wasForced) {
					level.setChunkForced(chunkPos.x(), chunkPos.z(), true);
				}
				// Ensure chunk is loaded
				level.getChunk(chunkPos.x(), chunkPos.z());
				Mob found = null;
				for (Entity entity : level.getAllEntities()) {
					if (entity instanceof Mob mob) {
						Optional<WorkerData> data = getWorkerData(mob);
						if (data.isPresent() && data.get().workerId().equals(record.workerId())) {
							found = mob;
							break;
						}
					}
				}
				if (!wasForced) {
					level.setChunkForced(chunkPos.x(), chunkPos.z(), false);
				}
				return found;
			}
		}
		return null;
	}

	public static Optional<GlobalPos> resolvePlayerBed(MinecraftServer server, UUID playerUuid) {
		ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
		if (player == null) {
			return Optional.empty();
		}
		ServerPlayer.RespawnConfig respawnConfig = player.getRespawnConfig();
		if (respawnConfig == null) {
			return Optional.empty();
		}
		LevelData.RespawnData respawnData = respawnConfig.respawnData();
		if (respawnData == null) {
			return Optional.empty();
		}
		return Optional.of(respawnData.globalPos());
	}

	public static Entity teleportWorkerTo(Mob mob, ServerLevel targetLevel, BlockPos pos) {
		Vec3 dest = Vec3.atBottomCenterOf(pos);
		if (mob.level() == targetLevel) {
			mob.snapTo(dest.x, dest.y, dest.z, mob.getYRot(), mob.getXRot());
			mob.getNavigation().stop();
			targetLevel.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y + 0.8, dest.z, 10, 0.3, 0.3, 0.3, 0.05);
			return mob;
		}
		TeleportTransition transition = new TeleportTransition(
				targetLevel,
				dest,
				Vec3.ZERO,
				mob.getYRot(),
				mob.getXRot(),
				TeleportTransition.DO_NOTHING
		);
		Entity moved = mob.teleport(transition);
		if (moved != null) {
			targetLevel.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y + 0.8, dest.z, 10, 0.3, 0.3, 0.3, 0.05);
		}
		return moved;
	}

	public static BlockPos findSafeNearPos(ServerLevel level, BlockPos center) {
		if (isSafeStandingSpot(level, center)) {
			return center;
		}
		for (int radius = 1; radius <= 4; radius++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					for (int dy = -2; dy <= 2; dy++) {
						BlockPos candidate = center.offset(dx, dy, dz);
						if (isSafeStandingSpot(level, candidate)) {
							return candidate;
						}
					}
				}
			}
		}
		int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ());
		return new BlockPos(center.getX(), Math.max(level.getMinY() + 1, topY), center.getZ());
	}

	private static boolean isSafeStandingSpot(ServerLevel level, BlockPos pos) {
		BlockPos below = pos.below();
		BlockPos above = pos.above();
		return !level.getBlockState(below).isAir()
				&& level.getBlockState(below).getFluidState().isEmpty()
				&& level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
				&& level.getBlockState(above).getCollisionShape(level, above).isEmpty();
	}

	public static void syncRecord(MinecraftServer server, Mob mob, WorkerData data) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		WorkerSavedData savedData = WorkerSavedData.get(server);
		Optional<WorkerSavedData.ActiveExpedition> currentExp = savedData.getWorker(data.workerId())
				.flatMap(WorkerSavedData.WorkerRecord::expedition);
		savedData.putWorker(new WorkerSavedData.WorkerRecord(
				data.workerId(),
				data.ownerUuid(),
				getBaseMobName(mob, data),
				EntityType.getKey(mob.getType()).toString(),
				data.mode(),
				data.markedPos(),
				Optional.of(GlobalPos.of(level.dimension(), mob.blockPosition())),
				data.totalLootItems(),
				currentExp
		));
	}
}
