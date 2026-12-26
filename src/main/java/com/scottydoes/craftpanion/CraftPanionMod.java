package com.scottydoes.craftpanion;

import com.scottydoes.craftpanion.config.CraftPanionConfig;
import com.scottydoes.craftpanion.expedition.WorkerSavedData;
import com.scottydoes.craftpanion.item.CraftPanionItems;
import com.scottydoes.craftpanion.network.CraftPanionPayloads;
import com.scottydoes.craftpanion.worker.CraftPanionAttachments;
import com.scottydoes.craftpanion.worker.WorkerController;
import com.scottydoes.craftpanion.worker.WorkerData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class CraftPanionMod implements ModInitializer {
	public static final String MOD_ID = "craftpanion";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CraftPanionConfig.load();
		CraftPanionAttachments.init();
		CraftPanionItems.init();
		CraftPanionPayloads.registerPayloadsAndReceivers();

		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Mob mob)) {
				return InteractionResult.PASS;
			}
			ItemStack held = player.getItemInHand(hand);
			boolean holdingSeal = held.is(CraftPanionItems.RECRUITING_SEAL);
			boolean isWorker = WorkerController.isWorker(mob);

			if (!holdingSeal && !isWorker) {
				return InteractionResult.PASS;
			}

			// Client-side: return SUCCESS to prevent villager trading screen / vanilla interaction from opening
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}

			if (player instanceof ServerPlayer serverPlayer) {
				if (isWorker) {
					Optional<WorkerData> opt = WorkerController.getWorkerData(mob);
					if (opt.isPresent()) {
						if (WorkerController.canManage(serverPlayer, opt.get())) {
							CraftPanionPayloads.openWorkerMenu(serverPlayer, mob);
						} else {
							serverPlayer.sendSystemMessage(Component.translatable("message.craftpanion.not_owner")
									.withStyle(ChatFormatting.RED));
						}
					}
					return InteractionResult.SUCCESS;
				}
				if (holdingSeal) {
					if (WorkerController.recruit(serverPlayer, mob)) {
						CraftPanionPayloads.openWorkerMenu(serverPlayer, mob);
					}
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> WorkerSavedData.get(server).tick(server));

		LOGGER.info("CraftPanion initialized!");
	}
}
