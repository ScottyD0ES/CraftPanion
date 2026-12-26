package com.scottydoes.craftpanion.network;

import com.scottydoes.craftpanion.CraftPanionMod;
import com.scottydoes.craftpanion.config.CraftPanionConfig;
import com.scottydoes.craftpanion.expedition.ResourceCatalog;
import com.scottydoes.craftpanion.expedition.WorkerSavedData;
import com.scottydoes.craftpanion.worker.ReturnTarget;
import com.scottydoes.craftpanion.worker.WorkerController;
import com.scottydoes.craftpanion.worker.WorkerData;
import com.scottydoes.craftpanion.worker.WorkerMode;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class CraftPanionPayloads {
	private CraftPanionPayloads() {
	}

	public record OpenWorkerMenuPayload(
			int entityId,
			String workerName,
			String modeId,
			boolean hasMarkedPos,
			String markedPosText,
			boolean hasHomeBed,
			String homeBedText,
			List<ItemStack> storedLoot,
			List<ItemStack> playerSampleItems,
			int commonTicksPerStack,
			int uncommonTicksPerStack,
			int rareTicksPerStack,
			int valuableTicksPerStack,
			int minimumTicks,
			int maxGatherStacks
	) implements CustomPacketPayload {
		public static final Type<OpenWorkerMenuPayload> TYPE =
				new Type<>(Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "open_worker_menu"));

		public static final StreamCodec<RegistryFriendlyByteBuf, OpenWorkerMenuPayload> STREAM_CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeVarInt(p.entityId);
					buf.writeUtf(p.workerName);
					buf.writeUtf(p.modeId);
					buf.writeBoolean(p.hasMarkedPos);
					buf.writeUtf(p.markedPosText);
					buf.writeBoolean(p.hasHomeBed);
					buf.writeUtf(p.homeBedText);
					buf.writeVarInt(p.storedLoot.size());
					for (ItemStack stack : p.storedLoot) {
						ItemStack.STREAM_CODEC.encode(buf, stack);
					}
					buf.writeVarInt(p.playerSampleItems.size());
					for (ItemStack stack : p.playerSampleItems) {
						ItemStack.STREAM_CODEC.encode(buf, stack);
					}
					buf.writeVarInt(p.commonTicksPerStack);
					buf.writeVarInt(p.uncommonTicksPerStack);
					buf.writeVarInt(p.rareTicksPerStack);
					buf.writeVarInt(p.valuableTicksPerStack);
					buf.writeVarInt(p.minimumTicks);
					buf.writeVarInt(p.maxGatherStacks);
				},
				buf -> {
					int entityId = buf.readVarInt();
					String workerName = buf.readUtf();
					String modeId = buf.readUtf();
					boolean hasMarkedPos = buf.readBoolean();
					String markedPosText = buf.readUtf();
					boolean hasHomeBed = buf.readBoolean();
					String homeBedText = buf.readUtf();
					int lootCount = buf.readVarInt();
					List<ItemStack> loot = new ArrayList<>(lootCount);
					for (int i = 0; i < lootCount; i++) {
						loot.add(ItemStack.STREAM_CODEC.decode(buf));
					}
					int sampleCount = buf.readVarInt();
					List<ItemStack> samples = new ArrayList<>(sampleCount);
					for (int i = 0; i < sampleCount; i++) {
						samples.add(ItemStack.STREAM_CODEC.decode(buf));
					}
					int common = buf.readVarInt();
					int uncommon = buf.readVarInt();
					int rare = buf.readVarInt();
					int valuable = buf.readVarInt();
					int minTicks = buf.readVarInt();
					int maxStacks = buf.readVarInt();
					return new OpenWorkerMenuPayload(
							entityId, workerName, modeId, hasMarkedPos, markedPosText,
							hasHomeBed, homeBedText, loot, samples,
							common, uncommon, rare, valuable, minTicks, maxStacks
					);
				}
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record LedgerEntry(
			UUID workerId,
			String displayName,
			String entityTypeName,
			String statusText,
			boolean onExpedition,
			String expeditionItemName,
			int expeditionCount,
			long remainingTicks,
			long totalTicks,
			String locationText,
			boolean hasMarkedPos,
			int storedLootCount
	) {
		public static void encode(RegistryFriendlyByteBuf buf, LedgerEntry e) {
			buf.writeUUID(e.workerId);
			buf.writeUtf(e.displayName);
			buf.writeUtf(e.entityTypeName);
			buf.writeUtf(e.statusText);
			buf.writeBoolean(e.onExpedition);
			buf.writeUtf(e.expeditionItemName);
			buf.writeVarInt(e.expeditionCount);
			buf.writeVarLong(e.remainingTicks);
			buf.writeVarLong(e.totalTicks);
			buf.writeUtf(e.locationText);
			buf.writeBoolean(e.hasMarkedPos);
			buf.writeVarInt(e.storedLootCount);
		}

		public static LedgerEntry decode(RegistryFriendlyByteBuf buf) {
			return new LedgerEntry(
					buf.readUUID(),
					buf.readUtf(),
					buf.readUtf(),
					buf.readUtf(),
					buf.readBoolean(),
					buf.readUtf(),
					buf.readVarInt(),
					buf.readVarLong(),
					buf.readVarLong(),
					buf.readUtf(),
					buf.readBoolean(),
					buf.readVarInt()
			);
		}
	}

	public record OpenLedgerPayload(List<LedgerEntry> entries) implements CustomPacketPayload {
		public static final Type<OpenLedgerPayload> TYPE =
				new Type<>(Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "open_ledger"));

		public static final StreamCodec<RegistryFriendlyByteBuf, OpenLedgerPayload> STREAM_CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeVarInt(p.entries.size());
					for (LedgerEntry entry : p.entries) {
						LedgerEntry.encode(buf, entry);
					}
				},
				buf -> {
					int size = buf.readVarInt();
					List<LedgerEntry> list = new ArrayList<>(size);
					for (int i = 0; i < size; i++) {
						list.add(LedgerEntry.decode(buf));
					}
					return new OpenLedgerPayload(list);
				}
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record WorkerActionPayload(int entityId, String action) implements CustomPacketPayload {
		public static final Type<WorkerActionPayload> TYPE =
				new Type<>(Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "worker_action"));

		public static final StreamCodec<RegistryFriendlyByteBuf, WorkerActionPayload> STREAM_CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeVarInt(p.entityId);
					buf.writeUtf(p.action);
				},
				buf -> new WorkerActionPayload(buf.readVarInt(), buf.readUtf())
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record StartExpeditionPayload(int entityId, Identifier itemId, int count, String returnTargetId) implements CustomPacketPayload {
		public static final Type<StartExpeditionPayload> TYPE =
				new Type<>(Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "start_expedition"));

		public static final StreamCodec<RegistryFriendlyByteBuf, StartExpeditionPayload> STREAM_CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeVarInt(p.entityId);
					Identifier.STREAM_CODEC.encode(buf, p.itemId);
					buf.writeVarInt(p.count);
					buf.writeUtf(p.returnTargetId);
				},
				buf -> new StartExpeditionPayload(
						buf.readVarInt(),
						Identifier.STREAM_CODEC.decode(buf),
						buf.readVarInt(),
						buf.readUtf()
				)
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record LedgerActionPayload(UUID workerId, String action) implements CustomPacketPayload {
		public static final Type<LedgerActionPayload> TYPE =
				new Type<>(Identifier.fromNamespaceAndPath(CraftPanionMod.MOD_ID, "ledger_action"));

		public static final StreamCodec<RegistryFriendlyByteBuf, LedgerActionPayload> STREAM_CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeUUID(p.workerId);
					buf.writeUtf(p.action);
				},
				buf -> new LedgerActionPayload(buf.readUUID(), buf.readUtf())
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void registerPayloadsAndReceivers() {
		PayloadTypeRegistry.clientboundPlay().register(OpenWorkerMenuPayload.TYPE, OpenWorkerMenuPayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenLedgerPayload.TYPE, OpenLedgerPayload.STREAM_CODEC);

		PayloadTypeRegistry.serverboundPlay().register(WorkerActionPayload.TYPE, WorkerActionPayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(StartExpeditionPayload.TYPE, StartExpeditionPayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(LedgerActionPayload.TYPE, LedgerActionPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(WorkerActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				Entity entity = player.level().getEntity(payload.entityId());
				if (!(entity instanceof Mob mob)) {
					return;
				}
				Optional<WorkerData> opt = WorkerController.getWorkerData(mob);
				if (opt.isEmpty()) {
					return;
				}
				WorkerData data = opt.get();
				if (!WorkerController.canManage(player, data)) {
					player.sendSystemMessage(Component.translatable("message.craftpanion.not_owner").withStyle(ChatFormatting.RED));
					return;
				}
				switch (payload.action()) {
					case "follow" -> {
						WorkerController.setMode(mob, WorkerMode.FOLLOW);
						player.sendSystemMessage(Component.translatable("message.craftpanion.mode_follow", WorkerController.getBaseMobName(mob, data))
								.withStyle(ChatFormatting.GREEN));
						openWorkerMenu(player, mob);
					}
					case "stay" -> {
						WorkerController.setMode(mob, WorkerMode.STAY);
						player.sendSystemMessage(Component.translatable("message.craftpanion.mode_stay", WorkerController.getBaseMobName(mob, data))
								.withStyle(ChatFormatting.YELLOW));
						openWorkerMenu(player, mob);
					}
					case "set_marked" -> {
						WorkerController.setMarkedLocation(player, mob);
						openWorkerMenu(player, mob);
					}
					case "go_marked" -> {
						WorkerController.sendToMarkedLocation(player, mob);
						openWorkerMenu(player, mob);
					}
					case "go_home" -> {
						WorkerController.sendHome(player, mob);
						openWorkerMenu(player, mob);
					}
					case "collect_loot" -> {
						WorkerController.collectLoot(player, mob);
						openWorkerMenu(player, mob);
					}
					case "release" -> WorkerController.releaseWorker(player, mob);
					case "dismiss" -> WorkerController.dismissWorker(player, mob);
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(StartExpeditionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				Entity entity = player.level().getEntity(payload.entityId());
				if (!(entity instanceof Mob mob)) {
					return;
				}
				ReturnTarget target = ReturnTarget.byName(payload.returnTargetId());
				WorkerController.startExpedition(player, mob, payload.itemId(), payload.count(), target);
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(LedgerActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				if (!"refresh".equals(payload.action())) {
					WorkerController.handleRemoteLedgerAction(player, payload.workerId(), payload.action());
				}
				openLedger(player);
			});
		});
	}

	public static void openWorkerMenu(ServerPlayer player, Mob mob) {
		Optional<WorkerData> opt = WorkerController.getWorkerData(mob);
		if (opt.isEmpty()) {
			return;
		}
		WorkerData data = opt.get();
		MinecraftServer server = ((ServerLevel) player.level()).getServer();

		String markedText = data.markedPos().map(CraftPanionPayloads::formatGlobalPos).orElse("Not set");
		Optional<GlobalPos> bed = WorkerController.resolvePlayerBed(server, player.getUUID());
		String bedText = bed.map(CraftPanionPayloads::formatGlobalPos).orElse("No bed set");

		List<ItemStack> loot = new ArrayList<>();
		for (ItemStack stack : data.storedLoot()) {
			if (!stack.isEmpty()) {
				loot.add(stack.copy());
			}
		}

		// Gather unique gatherable sample items currently in the player's inventory
		List<ItemStack> samples = new ArrayList<>();
		if (CraftPanionConfig.get().allowSampleItemGathering) {
			Set<Identifier> seen = new LinkedHashSet<>();
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack stack = player.getInventory().getItem(i);
				if (!stack.isEmpty() && ResourceCatalog.isGatherable(stack)) {
					Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
					if (seen.add(id)) {
						samples.add(new ItemStack(stack.getItem(), 1));
					}
				}
			}
		}

		CraftPanionConfig cfg = CraftPanionConfig.get();
		ServerPlayNetworking.send(player, new OpenWorkerMenuPayload(
				mob.getId(),
				WorkerController.getBaseMobName(mob, data),
				data.mode().getSerializedName(),
				data.markedPos().isPresent(),
				markedText,
				bed.isPresent(),
				bedText,
				loot,
				samples,
				cfg.commonTicksPerStack,
				cfg.uncommonTicksPerStack,
				cfg.rareTicksPerStack,
				cfg.valuableTicksPerStack,
				cfg.minimumExpeditionTicks,
				cfg.maxGatherStacks
		));
	}

	public static void openLedger(ServerPlayer player) {
		MinecraftServer server = ((ServerLevel) player.level()).getServer();
		WorkerSavedData savedData = WorkerSavedData.get(server);
		List<WorkerSavedData.WorkerRecord> records = savedData.getWorkersForOwner(player.getUUID());

		List<LedgerEntry> entries = new ArrayList<>(records.size());
		for (WorkerSavedData.WorkerRecord rec : records) {
			Identifier typeId = Identifier.tryParse(rec.entityTypeId());
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(
					typeId != null ? typeId : Identifier.withDefaultNamespace("villager")
			);
			String typeName = type.getDescription().getString();

			boolean onExp = rec.expedition().isPresent();
			String expItemName = "";
			int expCount = 0;
			long remTicks = 0L;
			long totalTicks = 1L;
			String status;

			if (onExp) {
				WorkerSavedData.ActiveExpedition exp = rec.expedition().get();
				Item item = BuiltInRegistries.ITEM.getValue(exp.targetItemId());
				expItemName = new ItemStack(item).getHoverName().getString();
				expCount = exp.targetCount();
				remTicks = exp.remainingTicks();
				totalTicks = Math.max(1L, exp.totalDurationTicks());
				status = "On Expedition (" + exp.returnTarget().getDisplayName() + ")";
			} else if (rec.storedLootCount() > 0) {
				status = "Loot Ready (" + rec.storedLootCount() + " items)";
			} else {
				status = rec.mode().getDisplayName();
			}

			String locText = rec.lastKnownPos().map(CraftPanionPayloads::formatGlobalPos).orElse("Unknown");

			entries.add(new LedgerEntry(
					rec.workerId(),
					rec.displayName(),
					typeName,
					status,
					onExp,
					expItemName,
					expCount,
					remTicks,
					totalTicks,
					locText,
					rec.markedPos().isPresent(),
					rec.storedLootCount()
			));
		}

		ServerPlayNetworking.send(player, new OpenLedgerPayload(entries));
	}

	private static String formatGlobalPos(GlobalPos pos) {
		String dim = pos.dimension().identifier().getPath();
		String niceDim = switch (dim) {
			case "overworld" -> "Overworld";
			case "the_nether" -> "Nether";
			case "the_end" -> "End";
			default -> dim;
		};
		return niceDim + " (" + pos.pos().getX() + ", " + pos.pos().getY() + ", " + pos.pos().getZ() + ")";
	}
}
