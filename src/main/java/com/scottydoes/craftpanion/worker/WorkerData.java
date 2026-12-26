package com.scottydoes.craftpanion.worker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record WorkerData(
		UUID workerId,
		UUID ownerUuid,
		String ownerName,
		WorkerMode mode,
		Optional<GlobalPos> markedPos,
		Optional<String> originalCustomName,
		boolean hadCustomNameVisible,
		List<ItemStack> storedLoot
) {
	public static final Codec<WorkerData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.STRING_CODEC.fieldOf("worker_id").forGetter(WorkerData::workerId),
			UUIDUtil.STRING_CODEC.fieldOf("owner_uuid").forGetter(WorkerData::ownerUuid),
			Codec.STRING.fieldOf("owner_name").forGetter(WorkerData::ownerName),
			WorkerMode.CODEC.optionalFieldOf("mode", WorkerMode.FOLLOW).forGetter(WorkerData::mode),
			GlobalPos.CODEC.optionalFieldOf("marked_pos").forGetter(WorkerData::markedPos),
			Codec.STRING.optionalFieldOf("original_custom_name").forGetter(WorkerData::originalCustomName),
			Codec.BOOL.optionalFieldOf("had_custom_name_visible", false).forGetter(WorkerData::hadCustomNameVisible),
			ItemStack.CODEC.listOf().optionalFieldOf("stored_loot", List.of()).forGetter(WorkerData::storedLoot)
	).apply(instance, WorkerData::new));

	public WorkerData withMode(WorkerMode newMode) {
		return new WorkerData(workerId, ownerUuid, ownerName, newMode, markedPos, originalCustomName, hadCustomNameVisible, storedLoot);
	}

	public WorkerData withMarkedPos(GlobalPos newPos) {
		return new WorkerData(workerId, ownerUuid, ownerName, mode, Optional.of(newPos), originalCustomName, hadCustomNameVisible, storedLoot);
	}

	public WorkerData withAddedLoot(List<ItemStack> newStacks) {
		List<ItemStack> combined = new ArrayList<>();
		for (ItemStack existing : storedLoot) {
			if (!existing.isEmpty()) {
				combined.add(existing.copy());
			}
		}
		for (ItemStack incoming : newStacks) {
			if (incoming.isEmpty()) {
				continue;
			}
			ItemStack toInsert = incoming.copy();
			for (ItemStack existing : combined) {
				if (ItemStack.isSameItemSameComponents(existing, toInsert) && existing.getCount() < existing.getMaxStackSize()) {
					int transfer = Math.min(toInsert.getCount(), existing.getMaxStackSize() - existing.getCount());
					existing.grow(transfer);
					toInsert.shrink(transfer);
					if (toInsert.isEmpty()) {
						break;
					}
				}
			}
			while (!toInsert.isEmpty()) {
				int split = Math.min(toInsert.getCount(), toInsert.getMaxStackSize());
				combined.add(toInsert.split(split));
			}
		}
		return new WorkerData(workerId, ownerUuid, ownerName, mode, markedPos, originalCustomName, hadCustomNameVisible, List.copyOf(combined));
	}

	public WorkerData withClearedLoot() {
		return new WorkerData(workerId, ownerUuid, ownerName, mode, markedPos, originalCustomName, hadCustomNameVisible, List.of());
	}

	public int totalLootItems() {
		int total = 0;
		for (ItemStack stack : storedLoot) {
			total += stack.getCount();
		}
		return total;
	}
}
