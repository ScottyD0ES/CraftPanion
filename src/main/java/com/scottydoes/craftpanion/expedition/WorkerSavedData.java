package com.scottydoes.craftpanion.expedition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.scottydoes.craftpanion.CraftPanionMod;
import com.scottydoes.craftpanion.worker.ReturnTarget;
import com.scottydoes.craftpanion.worker.WorkerController;
import com.scottydoes.craftpanion.worker.WorkerMode;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WorkerSavedData extends SavedData {
	public record ActiveExpedition(
			Identifier targetItemId,
			int targetCount,
			long elapsedTicks,
			long totalDurationTicks,
			ReturnTarget returnTarget,
			String entityTypeId,
			CompoundTag savedEntityTag
	) {
		public static final Codec<ActiveExpedition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Identifier.CODEC.fieldOf("target_item_id").forGetter(ActiveExpedition::targetItemId),
				Codec.INT.fieldOf("target_count").forGetter(ActiveExpedition::targetCount),
				Codec.LONG.fieldOf("elapsed_ticks").forGetter(ActiveExpedition::elapsedTicks),
				Codec.LONG.fieldOf("total_duration_ticks").forGetter(ActiveExpedition::totalDurationTicks),
				ReturnTarget.CODEC.fieldOf("return_target").forGetter(ActiveExpedition::returnTarget),
				Codec.STRING.fieldOf("entity_type_id").forGetter(ActiveExpedition::entityTypeId),
				CompoundTag.CODEC.fieldOf("saved_entity_tag").forGetter(ActiveExpedition::savedEntityTag)
		).apply(instance, ActiveExpedition::new));

		public long remainingTicks() {
			return Math.max(0L, totalDurationTicks - elapsedTicks);
		}

		public ActiveExpedition advance(long deltaTicks) {
			long next = Math.min(totalDurationTicks, elapsedTicks + Math.max(0L, deltaTicks));
			return new ActiveExpedition(targetItemId, targetCount, next, totalDurationTicks, returnTarget, entityTypeId, savedEntityTag);
		}
	}

	public record WorkerRecord(
			UUID workerId,
			UUID ownerUuid,
			String displayName,
			String entityTypeId,
			WorkerMode mode,
			Optional<GlobalPos> markedPos,
			Optional<GlobalPos> lastKnownPos,
			int storedLootCount,
			Optional<ActiveExpedition> expedition
	) {
		public static final Codec<WorkerRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.STRING_CODEC.fieldOf("worker_id").forGetter(WorkerRecord::workerId),
				UUIDUtil.STRING_CODEC.fieldOf("owner_uuid").forGetter(WorkerRecord::ownerUuid),
				Codec.STRING.fieldOf("display_name").forGetter(WorkerRecord::displayName),
				Codec.STRING.fieldOf("entity_type_id").forGetter(WorkerRecord::entityTypeId),
				WorkerMode.CODEC.optionalFieldOf("mode", WorkerMode.FOLLOW).forGetter(WorkerRecord::mode),
				GlobalPos.CODEC.optionalFieldOf("marked_pos").forGetter(WorkerRecord::markedPos),
				GlobalPos.CODEC.optionalFieldOf("last_known_pos").forGetter(WorkerRecord::lastKnownPos),
				Codec.INT.optionalFieldOf("stored_loot_count", 0).forGetter(WorkerRecord::storedLootCount),
				ActiveExpedition.CODEC.optionalFieldOf("expedition").forGetter(WorkerRecord::expedition)
		).apply(instance, WorkerRecord::new));

		public WorkerRecord withExpedition(Optional<ActiveExpedition> nextExpedition) {
			return new WorkerRecord(workerId, ownerUuid, displayName, entityTypeId, mode, markedPos, lastKnownPos, storedLootCount, nextExpedition);
		}

		public WorkerRecord withLastKnownPos(GlobalPos pos) {
			return new WorkerRecord(workerId, ownerUuid, displayName, entityTypeId, mode, markedPos, Optional.of(pos), storedLootCount, expedition);
		}

		public WorkerRecord withMode(WorkerMode nextMode) {
			return new WorkerRecord(workerId, ownerUuid, displayName, entityTypeId, nextMode, markedPos, lastKnownPos, storedLootCount, expedition);
		}
	}

	private static final Codec<WorkerSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			WorkerRecord.CODEC.listOf().optionalFieldOf("workers", List.of()).forGetter(data -> new ArrayList<>(data.workers.values())),
			Codec.LONG.optionalFieldOf("last_clock_time", -1L).forGetter(data -> data.lastObservedClockTime)
	).apply(instance, WorkerSavedData::new));

	public static final SavedDataType<WorkerSavedData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "workers"),
			WorkerSavedData::new,
			CODEC,
			null
	);

	private final Map<UUID, WorkerRecord> workers = new LinkedHashMap<>();
	private long lastObservedClockTime = -1L;

	public WorkerSavedData() {
	}

	private WorkerSavedData(List<WorkerRecord> records, long lastObservedClockTime) {
		for (WorkerRecord record : records) {
			this.workers.put(record.workerId(), record);
		}
		this.lastObservedClockTime = lastObservedClockTime;
	}

	public static WorkerSavedData get(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		return overworld.getDataStorage().computeIfAbsent(TYPE);
	}

	public void putWorker(WorkerRecord record) {
		workers.put(record.workerId(), record);
		setDirty();
	}

	public void removeWorker(UUID workerId) {
		if (workers.remove(workerId) != null) {
			setDirty();
		}
	}

	public Optional<WorkerRecord> getWorker(UUID workerId) {
		return Optional.ofNullable(workers.get(workerId));
	}

	public List<WorkerRecord> getWorkersForOwner(UUID ownerUuid) {
		return workers.values().stream()
				.filter(record -> record.ownerUuid().equals(ownerUuid))
				.sorted(Comparator.comparing(WorkerRecord::displayName, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	public int countWorkersForOwner(UUID ownerUuid) {
		int count = 0;
		for (WorkerRecord record : workers.values()) {
			if (record.ownerUuid().equals(ownerUuid)) {
				count++;
			}
		}
		return count;
	}

	public void tick(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		long currentClockTime = overworld.getOverworldClockTime();
		long delta = 1L;
		if (lastObservedClockTime >= 0L) {
			long diff = currentClockTime - lastObservedClockTime;
			if (diff > 0L) {
				// Cap per-tick jump to 1 full MC day so sleeping advances trips cleanly without overflow
				delta = Math.min(diff, 24000L);
			} else if (diff == 0L) {
				// Even if doDaylightCycle is false, still advance expeditions at real-time 1 tick/tick
				delta = 1L;
			} else {
				// Clock was set backwards via /time set; advance gently by 1 tick
				delta = 1L;
			}
		}
		lastObservedClockTime = currentClockTime;

		if (workers.isEmpty()) {
			return;
		}

		boolean changed = false;
		List<WorkerRecord> completed = new ArrayList<>();

		for (Map.Entry<UUID, WorkerRecord> entry : new ArrayList<>(workers.entrySet())) {
			WorkerRecord record = entry.getValue();
			if (record.expedition().isEmpty()) {
				continue;
			}
			ActiveExpedition exp = record.expedition().get();
			ActiveExpedition updated = exp.advance(delta);
			if (updated.elapsedTicks() != exp.elapsedTicks()) {
				record = record.withExpedition(Optional.of(updated));
				workers.put(record.workerId(), record);
				changed = true;
			}
			if (updated.remainingTicks() <= 0L) {
				completed.add(record);
			}
		}

		if (changed) {
			setDirty();
		}

		for (WorkerRecord finished : completed) {
			if (WorkerController.tryCompleteExpedition(server, finished)) {
				setDirty();
			}
		}
	}
}
