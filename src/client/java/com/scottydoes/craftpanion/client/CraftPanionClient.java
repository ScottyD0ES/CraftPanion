package com.scottydoes.craftpanion.client;

import com.scottydoes.craftpanion.client.screen.WorkerLedgerScreen;
import com.scottydoes.craftpanion.client.screen.WorkerMenuScreen;
import com.scottydoes.craftpanion.network.CraftPanionPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CraftPanionClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(CraftPanionPayloads.OpenWorkerMenuPayload.TYPE, (payload, context) ->
				context.client().execute(() -> context.client().gui.setScreen(new WorkerMenuScreen(payload)))
		);

		ClientPlayNetworking.registerGlobalReceiver(CraftPanionPayloads.OpenLedgerPayload.TYPE, (payload, context) ->
				context.client().execute(() -> context.client().gui.setScreen(new WorkerLedgerScreen(payload)))
		);
	}
}
