package com.scottydoes.craftpanion.client.screen;

import com.scottydoes.craftpanion.expedition.ResourceCatalog;
import com.scottydoes.craftpanion.network.CraftPanionPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;

public class WorkerLedgerScreen extends Screen {
	private static final int PANEL_W = 396;
	private static final int PANEL_H = 236;
	private static final int ROWS_PER_PAGE = 4;
	private static final int ROW_H = 42;

	private final CraftPanionPayloads.OpenLedgerPayload payload;
	private int panelX;
	private int panelY;
	private int page = 0;

	public WorkerLedgerScreen(CraftPanionPayloads.OpenLedgerPayload payload) {
		super(Component.translatable("screen.craftpanion.worker_ledger"));
		this.payload = payload;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		this.panelX = (this.width - PANEL_W) / 2;
		this.panelY = (this.height - PANEL_H) / 2;

		List<CraftPanionPayloads.LedgerEntry> entries = payload.entries();
		int maxPage = entries.isEmpty() ? 0 : (entries.size() - 1) / ROWS_PER_PAGE;
		if (page > maxPage) {
			page = maxPage;
		}

		// Top bar Refresh button
		addRenderableWidget(Button.builder(
				Component.literal("Refresh"),
				btn -> ClientPlayNetworking.send(new CraftPanionPayloads.LedgerActionPayload(new UUID(0L, 0L), "refresh"))
		).bounds(panelX + PANEL_W - 114, panelY + 5, 50, 16).build());

		addRenderableWidget(Button.builder(
				Component.literal("Close"),
				btn -> onClose()
		).bounds(panelX + PANEL_W - 60, panelY + 5, 48, 16).build());

		// Per-row action buttons
		int start = page * ROWS_PER_PAGE;
		for (int i = 0; i < ROWS_PER_PAGE; i++) {
			int idx = start + i;
			if (idx >= entries.size()) {
				break;
			}
			CraftPanionPayloads.LedgerEntry entry = entries.get(idx);
			int rowY = panelY + 32 + i * (ROW_H + 4);
			int btnY = rowY + 12;
			int btnX = panelX + PANEL_W - 178;

			Button recallBtn = addRenderableWidget(Button.builder(
					Component.literal("Recall"),
					btn -> sendLedgerAction(entry.workerId(), "recall")
			).bounds(btnX, btnY, 44, 18)
					.tooltip(Component.literal("Teleport worker to your location & Follow"))
					.build());
			recallBtn.active = !entry.onExpedition();

			Button postBtn = addRenderableWidget(Button.builder(
					Component.literal("Post"),
					btn -> sendLedgerAction(entry.workerId(), "go_marked")
			).bounds(btnX + 47, btnY, 36, 18)
					.tooltip(Component.literal("Send to Marked Location"))
					.build());
			postBtn.active = !entry.onExpedition() && entry.hasMarkedPos();

			Button bedBtn = addRenderableWidget(Button.builder(
					Component.literal("Bed"),
					btn -> sendLedgerAction(entry.workerId(), "go_home")
			).bounds(btnX + 86, btnY, 32, 18)
					.tooltip(Component.literal("Send Home (Last Bed)"))
					.build());
			bedBtn.active = !entry.onExpedition();

			Button dismissBtn = addRenderableWidget(Button.builder(
					Component.literal("X").withStyle(ChatFormatting.RED),
					btn -> sendLedgerAction(entry.workerId(), "dismiss")
			).bounds(btnX + 121, btnY, 20, 18)
					.tooltip(Component.literal("Dismiss (Despawn) worker"))
					.build());
			dismissBtn.active = !entry.onExpedition();
		}

		// Pagination controls
		int footerY = panelY + PANEL_H - 22;
		Button prevBtn = addRenderableWidget(Button.builder(
				Component.literal("< Prev"),
				btn -> {
					if (page > 0) {
						page--;
						rebuildWidgets();
					}
				}
		).bounds(panelX + 12, footerY, 56, 16).build());
		prevBtn.active = page > 0;

		Button nextBtn = addRenderableWidget(Button.builder(
				Component.literal("Next >"),
				btn -> {
					if (page < maxPage) {
						page++;
						rebuildWidgets();
					}
				}
		).bounds(panelX + PANEL_W - 68, footerY, 56, 16).build());
		nextBtn.active = page < maxPage;
	}

	private void sendLedgerAction(UUID workerId, String action) {
		ClientPlayNetworking.send(new CraftPanionPayloads.LedgerActionPayload(workerId, action));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		graphics.fill(0, 0, this.width, this.height, 0x99000000);
		graphics.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xF0181C26);
		graphics.outline(panelX, panelY, PANEL_W, PANEL_H, 0xFFD8A438);
		graphics.fill(panelX + 1, panelY + 25, panelX + PANEL_W - 1, panelY + 26, 0x66D8A438);

		List<CraftPanionPayloads.LedgerEntry> entries = payload.entries();
		graphics.text(this.font,
				Component.literal("Worker Ledger (" + entries.size() + ")").withStyle(ChatFormatting.GOLD),
				panelX + 12, panelY + 9, 0xFFFFFFFF);

		if (entries.isEmpty()) {
			graphics.centeredText(this.font, "You haven't recruited any workers yet.",
					panelX + PANEL_W / 2, panelY + 96, 0xFFCCCCCC);
			graphics.centeredText(this.font, "Right-click a Villager, Pillager, Witch, Evoker, or Piglin with a Recruiting Seal!",
					panelX + PANEL_W / 2, panelY + 112, 0xFF88AAFF);
		} else {
			int start = page * ROWS_PER_PAGE;
			for (int i = 0; i < ROWS_PER_PAGE; i++) {
				int idx = start + i;
				if (idx >= entries.size()) {
					break;
				}
				CraftPanionPayloads.LedgerEntry entry = entries.get(idx);
				int rowX = panelX + 12;
				int rowY = panelY + 32 + i * (ROW_H + 4);
				int rowW = PANEL_W - 24;

				graphics.fill(rowX, rowY, rowX + rowW, rowY + ROW_H, 0xAA212736);
				graphics.outline(rowX, rowY, rowW, ROW_H, entry.onExpedition() ? 0xFF42A5F5 : 0xFF465066);

				String title = entry.displayName() + " [" + entry.entityTypeName() + "]";
				graphics.text(this.font, title, rowX + 8, rowY + 5, 0xFFFFFFFF);

				if (entry.onExpedition()) {
					String expInfo = "Gathering " + entry.expeditionCount() + "x " + entry.expeditionItemName()
							+ " — " + ResourceCatalog.formatDuration(entry.remainingTicks()) + " left";
					graphics.text(this.font, expInfo, rowX + 8, rowY + 17, 0xFF66E0FF);

					// Progress bar
					int barX = rowX + 8;
					int barY = rowY + 30;
					int barW = 190;
					double progress = 1.0 - ((double) entry.remainingTicks() / (double) Math.max(1L, entry.totalTicks()));
					progress = Math.max(0.0, Math.min(1.0, progress));
					graphics.fill(barX, barY, barX + barW, barY + 6, 0xFF141820);
					graphics.fill(barX, barY, barX + (int) Math.round(barW * progress), barY + 6, 0xFF4CAF50);
					graphics.outline(barX, barY, barW, 6, 0xFF5A657C);
				} else {
					int statusColor = entry.storedLootCount() > 0 ? 0xFF66FF88 : 0xFFBBBBBB;
					graphics.text(this.font, entry.statusText(), rowX + 8, rowY + 17, statusColor);
					graphics.text(this.font, entry.locationText(), rowX + 8, rowY + 29, 0xFF8892A8);
				}
			}

			int maxPage = (entries.size() - 1) / ROWS_PER_PAGE;
			String pageStr = "Page " + (page + 1) + " / " + (maxPage + 1);
			graphics.centeredText(this.font, pageStr, panelX + PANEL_W / 2, panelY + PANEL_H - 18, 0xFFAAAAAA);
		}

		super.extractRenderState(graphics);
	}
}
