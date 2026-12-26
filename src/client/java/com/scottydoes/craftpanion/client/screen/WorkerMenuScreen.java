package com.scottydoes.craftpanion.client.screen;

import com.scottydoes.craftpanion.expedition.ResourceCatalog;
import com.scottydoes.craftpanion.expedition.ResourceRarity;
import com.scottydoes.craftpanion.network.CraftPanionPayloads;
import com.scottydoes.craftpanion.worker.ReturnTarget;
import com.scottydoes.craftpanion.worker.WorkerMode;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WorkerMenuScreen extends Screen {
	private static final int PANEL_W = 392;
	private static final int PANEL_H = 246;
	private static final int GRID_COLS = 8;
	private static final int GRID_ROWS = 3;
	private static final int ITEMS_PER_PAGE = GRID_COLS * GRID_ROWS;
	private static final int SLOT_SIZE = 22;
	private static final int SLOT_GAP = 4;

	private final CraftPanionPayloads.OpenWorkerMenuPayload payload;
	private final List<ItemStack> presetStacks;

	private int panelX;
	private int panelY;
	private int gridX;
	private int gridY;

	private boolean showInventorySamples = false;
	private int page = 0;
	private ItemStack selectedItem;
	private int quantity = 16;
	private ReturnTarget returnTarget = ReturnTarget.PLAYER;

	private Button presetsTabBtn;
	private Button inventoryTabBtn;
	private Button prevPageBtn;
	private Button nextPageBtn;
	private Button returnTargetBtn;
	private Button sendExpeditionBtn;

	public WorkerMenuScreen(CraftPanionPayloads.OpenWorkerMenuPayload payload) {
		super(Component.translatable("screen.craftpanion.worker_menu"));
		this.payload = payload;
		this.presetStacks = new ArrayList<>();
		for (Item item : ResourceCatalog.PRESET_ITEMS) {
			this.presetStacks.add(new ItemStack(item));
		}
		this.selectedItem = this.presetStacks.isEmpty() ? ItemStack.EMPTY : this.presetStacks.getFirst();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		this.panelX = (this.width - PANEL_W) / 2;
		this.panelY = (this.height - PANEL_H) / 2;
		this.gridX = this.panelX + 166;
		this.gridY = this.panelY + 52;

		WorkerMode currentMode = WorkerMode.byName(payload.modeId());

		// === Left Column: Worker Commands ===
		int leftX = panelX + 12;
		int leftW = 140;
		int y = panelY + 34;

		addRenderableWidget(Button.builder(
				Component.literal((currentMode == WorkerMode.FOLLOW ? "● " : "") + "Follow Me"),
				btn -> sendAction("follow")
		).bounds(leftX, y, leftW, 18).build());
		y += 22;

		addRenderableWidget(Button.builder(
				Component.literal((currentMode == WorkerMode.STAY ? "● " : "") + "Stay Here"),
				btn -> sendAction("stay")
		).bounds(leftX, y, leftW, 18).build());
		y += 22;

		addRenderableWidget(Button.builder(
				Component.literal("Set Marked Location"),
				btn -> sendAction("set_marked")
		).bounds(leftX, y, leftW, 18)
				.tooltip(Component.literal("Current Post: " + payload.markedPosText()))
				.build());
		y += 22;

		Button goMarkedBtn = addRenderableWidget(Button.builder(
				Component.literal("Go to Marked Post"),
				btn -> sendAction("go_marked")
		).bounds(leftX, y, leftW, 18)
				.tooltip(Component.literal("Post: " + payload.markedPosText()))
				.build());
		goMarkedBtn.active = payload.hasMarkedPos();
		y += 22;

		Button goHomeBtn = addRenderableWidget(Button.builder(
				Component.literal("Go Home (Last Bed)"),
				btn -> sendAction("go_home")
		).bounds(leftX, y, leftW, 18)
				.tooltip(Component.literal("Home Bed: " + payload.homeBedText()))
				.build());
		goHomeBtn.active = payload.hasHomeBed();
		y += 26;

		int totalLoot = 0;
		for (ItemStack s : payload.storedLoot()) {
			totalLoot += s.getCount();
		}
		Button collectBtn = addRenderableWidget(Button.builder(
				Component.literal(totalLoot > 0 ? "Collect Loot (" + totalLoot + ")" : "No Loot Yet"),
				btn -> sendAction("collect_loot")
		).bounds(leftX, y, leftW, 18).build());
		collectBtn.active = totalLoot > 0;

		// Release & Dismiss buttons at bottom of left column
		int bottomY = panelY + PANEL_H - 28;
		addRenderableWidget(Button.builder(
				Component.literal("Release").withStyle(ChatFormatting.YELLOW),
				btn -> {
					sendAction("release");
					onClose();
				}
		).bounds(leftX, bottomY, 68, 18)
				.tooltip(Component.literal("Release back to normal mob behavior"))
				.build());

		addRenderableWidget(Button.builder(
				Component.literal("Dismiss").withStyle(ChatFormatting.RED),
				btn -> {
					sendAction("dismiss");
					onClose();
				}
		).bounds(leftX + 72, bottomY, 68, 18)
				.tooltip(Component.literal("Despawn worker (returns any stored loot)"))
				.build());

		// === Right Column: Gather Resources / Expedition ===
		int rightX = panelX + 166;

		this.presetsTabBtn = addRenderableWidget(Button.builder(
				Component.literal("Presets"),
				btn -> {
					showInventorySamples = false;
					page = 0;
					refreshTabButtons();
				}
		).bounds(rightX, panelY + 30, 62, 16).build());

		this.inventoryTabBtn = addRenderableWidget(Button.builder(
				Component.literal("Inventory (" + payload.playerSampleItems().size() + ")"),
				btn -> {
					showInventorySamples = true;
					page = 0;
					List<ItemStack> active = getCurrentItemList();
					if (!active.isEmpty()) {
						selectItem(active.getFirst());
					}
					refreshTabButtons();
				}
		).bounds(rightX + 66, panelY + 30, 96, 16)
				.tooltip(Component.literal("Pick any gatherable material or food you're carrying"))
				.build());

		this.prevPageBtn = addRenderableWidget(Button.builder(
				Component.literal("<"),
				btn -> {
					if (page > 0) {
						page--;
						refreshTabButtons();
					}
				}
		).bounds(rightX + 168, panelY + 30, 18, 16).build());

		this.nextPageBtn = addRenderableWidget(Button.builder(
				Component.literal(">"),
				btn -> {
					if (page < getMaxPage()) {
						page++;
						refreshTabButtons();
					}
				}
		).bounds(rightX + 190, panelY + 30, 18, 16).build());

		// Quantity selector buttons
		int qtyY = panelY + 158;
		int[] quickCounts = {4, 8, 16, 32};
		int qx = rightX;
		for (int c : quickCounts) {
			final int count = c;
			addRenderableWidget(Button.builder(
					Component.literal(String.valueOf(count)),
					btn -> setQuantity(count)
			).bounds(qx, qtyY, 24, 16).build());
			qx += 26;
		}
		addRenderableWidget(Button.builder(
				Component.literal("1x"),
				btn -> setQuantity(getSelectedMaxStack())
		).bounds(qx, qtyY, 24, 16).tooltip(Component.literal("1 Full Stack")).build());
		qx += 26;
		addRenderableWidget(Button.builder(
				Component.literal("2x"),
				btn -> setQuantity(getSelectedMaxStack() * 2)
		).bounds(qx, qtyY, 24, 16).tooltip(Component.literal("2 Full Stacks")).build());
		qx += 26;
		addRenderableWidget(Button.builder(
				Component.literal("4x"),
				btn -> setQuantity(getSelectedMaxStack() * 4)
		).bounds(qx, qtyY, 24, 16).tooltip(Component.literal("4 Full Stacks")).build());
		qx += 26;
		addRenderableWidget(Button.builder(
				Component.literal("-"),
				btn -> setQuantity(quantity - 1)
		).bounds(qx, qtyY, 14, 16).build());
		qx += 16;
		addRenderableWidget(Button.builder(
				Component.literal("+"),
				btn -> setQuantity(quantity + 1)
		).bounds(qx, qtyY, 14, 16).build());

		// Return destination button
		this.returnTargetBtn = addRenderableWidget(Button.builder(
				Component.literal("Return: " + returnTarget.getDisplayName()),
				btn -> {
					returnTarget = returnTarget.next();
					refreshTabButtons();
				}
		).bounds(rightX, panelY + 180, 212, 18).build());

		// Send on Expedition button
		this.sendExpeditionBtn = addRenderableWidget(Button.builder(
				Component.literal("Send on Expedition").withStyle(ChatFormatting.GREEN),
				btn -> {
					if (!selectedItem.isEmpty()) {
						Identifier itemId = BuiltInRegistries.ITEM.getKey(selectedItem.getItem());
						ClientPlayNetworking.send(new CraftPanionPayloads.StartExpeditionPayload(
								payload.entityId(),
								itemId,
								quantity,
								returnTarget.getSerializedName()
						));
						onClose();
					}
				}
		).bounds(rightX, panelY + PANEL_H - 28, 212, 18).build());

		refreshTabButtons();
	}

	private void sendAction(String action) {
		ClientPlayNetworking.send(new CraftPanionPayloads.WorkerActionPayload(payload.entityId(), action));
	}

	private List<ItemStack> getCurrentItemList() {
		return showInventorySamples ? payload.playerSampleItems() : presetStacks;
	}

	private int getMaxPage() {
		int size = getCurrentItemList().size();
		return size <= 0 ? 0 : (size - 1) / ITEMS_PER_PAGE;
	}

	private int getSelectedMaxStack() {
		return selectedItem.isEmpty() ? 64 : Math.max(1, selectedItem.getMaxStackSize());
	}

	private int getMaxAllowedQuantity() {
		return getSelectedMaxStack() * Math.max(1, payload.maxGatherStacks());
	}

	private void selectItem(ItemStack stack) {
		this.selectedItem = stack.copy();
		setQuantity(this.quantity);
	}

	private void setQuantity(int desired) {
		this.quantity = Math.max(1, Math.min(desired, getMaxAllowedQuantity()));
	}

	private void refreshTabButtons() {
		if (presetsTabBtn != null) {
			presetsTabBtn.active = showInventorySamples;
		}
		if (inventoryTabBtn != null) {
			inventoryTabBtn.active = !showInventorySamples;
		}
		if (prevPageBtn != null) {
			prevPageBtn.active = page > 0;
		}
		if (nextPageBtn != null) {
			nextPageBtn.active = page < getMaxPage();
		}
		if (returnTargetBtn != null) {
			returnTargetBtn.setMessage(Component.literal("Return: " + returnTarget.getDisplayName()));
		}
		if (sendExpeditionBtn != null) {
			boolean targetValid = switch (returnTarget) {
				case PLAYER -> true;
				case MARKED_LOCATION -> payload.hasMarkedPos();
				case HOME_BED -> payload.hasHomeBed();
			};
			sendExpeditionBtn.active = !selectedItem.isEmpty() && targetValid;
		}
	}

	private long calculateSyncedDurationTicks() {
		if (selectedItem.isEmpty()) {
			return payload.minimumTicks();
		}
		ResourceRarity rarity = ResourceCatalog.classify(selectedItem);
		int ticksPerStack = switch (rarity) {
			case COMMON -> payload.commonTicksPerStack();
			case UNCOMMON -> payload.uncommonTicksPerStack();
			case RARE -> payload.rareTicksPerStack();
			case VALUABLE -> payload.valuableTicksPerStack();
		};
		double stackMult = (double) quantity / (double) getSelectedMaxStack();
		return Math.max(payload.minimumTicks(), Math.round(ticksPerStack * stackMult));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse()) {
			List<ItemStack> items = getCurrentItemList();
			int start = page * ITEMS_PER_PAGE;
			for (int i = 0; i < ITEMS_PER_PAGE; i++) {
				int idx = start + i;
				if (idx >= items.size()) {
					break;
				}
				int col = i % GRID_COLS;
				int row = i / GRID_COLS;
				int sx = gridX + col * (SLOT_SIZE + SLOT_GAP);
				int sy = gridY + row * (SLOT_SIZE + SLOT_GAP);
				if (event.x() >= sx && event.x() < sx + SLOT_SIZE && event.y() >= sy && event.y() < sy + SLOT_SIZE) {
					selectItem(items.get(idx));
					refreshTabButtons();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Dimmed background + styled panel
		graphics.fill(0, 0, this.width, this.height, 0x99000000);
		graphics.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xF0181C26);
		graphics.outline(panelX, panelY, PANEL_W, PANEL_H, 0xFFD8A438);
		graphics.fill(panelX + 1, panelY + 24, panelX + PANEL_W - 1, panelY + 25, 0x66D8A438);
		graphics.fill(panelX + 158, panelY + 26, panelX + 159, panelY + PANEL_H - 8, 0x55FFFFFF);

		// Header
		graphics.text(this.font, Component.literal("CraftPanion — " + payload.workerName()).withStyle(ChatFormatting.GOLD),
				panelX + 12, panelY + 8, 0xFFFFFFFF);
		String modeStr = WorkerMode.byName(payload.modeId()).getDisplayName();
		int modeW = this.font.width(modeStr);
		graphics.text(this.font, modeStr, panelX + PANEL_W - modeW - 12, panelY + 8, 0xFF88E0FF);

		// Stored Loot preview strip on left side
		int lootY = panelY + 186;
		if (!payload.storedLoot().isEmpty()) {
			graphics.text(this.font, "Pack Preview:", panelX + 12, lootY - 10, 0xFFAAAAAA);
			int shown = Math.min(6, payload.storedLoot().size());
			for (int i = 0; i < shown; i++) {
				ItemStack stack = payload.storedLoot().get(i);
				int lx = panelX + 12 + i * 22;
				graphics.fill(lx, lootY, lx + 20, lootY + 20, 0xAA252C3B);
				graphics.outline(lx, lootY, 20, 20, 0xFF4B5568);
				graphics.item(stack, lx + 2, lootY + 2);
				graphics.itemDecorations(this.font, stack, lx + 2, lootY + 2);
				if (isHovered(graphics, lx, lootY, 20, 20)) {
					graphics.setTooltipForNextFrame(this.font, stack, graphics.mouseX(), graphics.mouseY());
				}
			}
		}

		// Right column item grid
		List<ItemStack> items = getCurrentItemList();
		if (items.isEmpty()) {
			graphics.centeredText(this.font, "No gatherable items in your inventory",
					gridX + 104, gridY + 30, 0xFF999999);
		} else {
			int start = page * ITEMS_PER_PAGE;
			for (int i = 0; i < ITEMS_PER_PAGE; i++) {
				int idx = start + i;
				if (idx >= items.size()) {
					break;
				}
				ItemStack stack = items.get(idx);
				int col = i % GRID_COLS;
				int row = i / GRID_COLS;
				int sx = gridX + col * (SLOT_SIZE + SLOT_GAP);
				int sy = gridY + row * (SLOT_SIZE + SLOT_GAP);

				boolean isSelected = !selectedItem.isEmpty() && ItemStack.isSameItem(selectedItem, stack);
				boolean hovered = isHovered(graphics, sx, sy, SLOT_SIZE, SLOT_SIZE);
				int bg = isSelected ? 0xCC3B331A : (hovered ? 0xCC2D364A : 0xAA222836);
				int border = isSelected ? 0xFFFFCC44 : (hovered ? 0xFF99B8FF : 0xFF424B5E);

				graphics.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE, bg);
				graphics.outline(sx, sy, SLOT_SIZE, SLOT_SIZE, border);
				graphics.item(stack, sx + 3, sy + 3);

				if (hovered) {
					ResourceRarity rarity = ResourceCatalog.classify(stack);
					List<Component> tip = List.of(
							stack.getHoverName(),
							Component.literal("Tier: " + rarity.getDisplayName()).withStyle(ChatFormatting.GRAY)
					);
					graphics.setComponentTooltipForNextFrame(this.font, tip, graphics.mouseX(), graphics.mouseY());
				}
			}
		}

		// Selected item info box
		int infoY = panelY + 132;
		graphics.fill(gridX, infoY, gridX + 212, infoY + 22, 0xAA202634);
		graphics.outline(gridX, infoY, 212, 22, 0xFF424B5E);
		if (!selectedItem.isEmpty()) {
			ResourceRarity rarity = ResourceCatalog.classify(selectedItem);
			graphics.item(selectedItem, gridX + 3, infoY + 3);
			graphics.text(this.font, selectedItem.getHoverName(), gridX + 24, infoY + 7, 0xFFFFFFFF);
			String tierText = rarity.getDisplayName();
			graphics.text(this.font, tierText, gridX + 208 - this.font.width(tierText), infoY + 7, rarity.getColor());
		}

		// Live quantity & ETA bar
		int etaY = panelY + 202;
		long duration = calculateSyncedDurationTicks();
		String etaStr = "Qty: " + quantity + "x   |   Est: " + ResourceCatalog.formatDuration(duration);
		graphics.text(this.font, etaStr, gridX + 2, etaY, 0xFF88FFAA);

		if (returnTarget == ReturnTarget.MARKED_LOCATION && !payload.hasMarkedPos()) {
			graphics.text(this.font, "Set a marked location first!", gridX + 2, etaY + 10, 0xFFFF7766);
		} else if (returnTarget == ReturnTarget.HOME_BED && !payload.hasHomeBed()) {
			graphics.text(this.font, "Sleep in a bed to set Home!", gridX + 2, etaY + 10, 0xFFFF7766);
		}

		super.extractRenderState(graphics);
	}

	private boolean isHovered(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		int mx = graphics.mouseX();
		int my = graphics.mouseY();
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
