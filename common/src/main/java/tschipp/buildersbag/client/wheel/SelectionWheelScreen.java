// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.wheel;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleIcon;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.SelectedBlockContainer;
import tschipp.buildersbag.client.BagInput;
import tschipp.buildersbag.client.gui.ModuleIcons;
import tschipp.buildersbag.client.keybinds.ModKeybinds;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.networking.serverbound.ServerboundModifyPalettePacket;
import tschipp.buildersbag.networking.serverbound.ServerboundSelectBlockPacket;
import tschipp.buildersbag.platform.Platform;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class SelectionWheelScreen extends Screen
{
	private static final ResourceLocation TEXTURE = Constants.id("textures/gui/blockselector.png");
	private static final int TEXTURE_WIDTH = 500;
	private static final int TEXTURE_HEIGHT = 1500;

	private static final double SCALE = 0.6;
	private static final double OPEN_MILLIS = 1000;

	private static final int CENTRE_X = 119;
	private static final int CENTRE_Y = 121;

	private static final int FRONT = 300;

	private static final int PALETTE_FILTER = 0;
	private static final int NO_FILTER = -1;

	private static ResourceKey<BagType> rememberedType;
	private static int rememberedFilter = NO_FILTER;
	private static int rememberedPage;

	private final InteractionHand hand;
	private final ResourceKey<BagType> type;
	private final List<Item> allBlocks;
	private final List<Item> palette = new ArrayList<>();
	private final List<Filter> filters = new ArrayList<>();
	private final long openedAt = Util.getMillis();

	private Item selected;
	private int activeFilter = NO_FILTER;
	private int page;

	private record Filter(Component name, List<ModuleIcon> icons, List<Item> blocks)
	{
		private ModuleIcon icon()
		{
			return ModuleIcons.current(icons);
		}
	}

	public static void tryOpen(Minecraft minecraft)
	{
		if (minecraft.player == null || minecraft.level == null || minecraft.screen != null)
			return;

		// If the key was already released, the wheel would never close.
		if (!ModKeybinds.WHEEL.isDown())
			return;

		for (InteractionHand hand : InteractionHand.values())
		{
			ItemStack held = minecraft.player.getItemInHand(hand);
			if (BagItem.isUsable(held))
			{
				minecraft.setScreen(new SelectionWheelScreen(minecraft, hand, held));
				return;
			}
		}
	}

	private SelectionWheelScreen(Minecraft minecraft, InteractionHand hand, ItemStack bag)
	{
		super(Component.translatable("key.buildersbag.wheel.desc"));
		this.hand = hand;
		this.type = BagItem.getTypeKey(bag).orElse(null);

		Set<Item> blocks = new LinkedHashSet<>();
		Map<ResourceKey<BagModule>, List<Item>> byModule = Map.of();
		Optional<BagCraftingContext> crafting = BagCraftingContext.of(bag, minecraft.level);
		if (crafting.isPresent())
		{
			blocks.addAll(crafting.get().ownBlocks());
			blocks.addAll(crafting.get().availableBlocks());
			byModule = crafting.get().availableBlocksByModule();
		}
		allBlocks = List.copyOf(blocks);

		BagPalette.get(bag).forEach(block -> palette.add(block.value()));
		filters.add(new Filter(Component.translatable("buildersbag.module.palette"),
				List.of(ModuleIcon.sprite(ModuleIcon.PALETTE_SPRITE)), palette));

		for (Holder.Reference<BagModule> module : BagItem.getType(bag).orElseThrow().value().availableModules())
		{
			List<Item> moduleBlocks = byModule.get(module.key());
			if (moduleBlocks != null)
				filters.add(new Filter(BagModule.name(module.key()), module.value().icons(), moduleBlocks));
		}

		ItemStack current = SelectedBlockContainer.toStack(bag);
		selected = current.isEmpty() ? null : current.getItem();

		if (type != null && type.equals(rememberedType) && rememberedFilter < filters.size())
		{
			activeFilter = rememberedFilter;
			page = rememberedPage < pageCount() ? rememberedPage : 0;
		}
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		if (!holdsBag())
		{
			onClose();
			return;
		}

		double ease = ease();
		double scale = scale(ease);
		double wheelX = toWheelX(mouseX, scale);
		double wheelY = toWheelY(mouseY, scale);
		List<Item> shown = shown();

		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(width / 2.0 - WheelGeometry.WHEEL_WIDTH / 2.0 * scale,
				height / 2.0 - WheelGeometry.WHEEL_HEIGHT / 2.0 * scale, 0);
		pose.scale((float) scale, (float) scale, 1);
		RenderSystem.enableBlend();

		if (pageCount() > 1)
			drawArrows(graphics, ease, wheelX, wheelY);
		drawSelected(graphics, ease, wheelX, wheelY);
		drawFilters(graphics, ease, wheelX, wheelY);
		drawWheel(graphics, wheelX, wheelY, WheelPages.page(shown, page));

		RenderSystem.disableBlend();
		pose.popPose();

		drawTooltip(graphics, mouseX, mouseY, wheelX, wheelY, shown);
	}

	private void drawWheel(GuiGraphics graphics, double wheelX, double wheelY, List<Item> items)
	{
		int hovered = WheelGeometry.sliceAt(wheelX, wheelY);
		int u = hovered < 0 ? 0 : ((hovered + 1) % 2) * 239;
		int v = hovered < 0 ? 0 : (hovered % 2) * 235 + (hovered / 2) * 235;
		sprite(graphics, 0, 0, 0, 1, u, v, WheelGeometry.WHEEL_WIDTH, WheelGeometry.WHEEL_HEIGHT);

		if (activeFilter != NO_FILTER)
		{
			ModuleIcon icon = filters.get(activeFilter).icon();
			if (icon instanceof ModuleIcon.OfSprite)
				scaled(graphics, CENTRE_X - 16, CENTRE_Y - 20, FRONT, 2.3, () -> ModuleIcons.draw(graphics, icon, 0, 0));
			else
				scaled(graphics, CENTRE_X - 20, CENTRE_Y - 20, 0, 2.5, () -> ModuleIcons.draw(graphics, icon, 0, 0));
		}

		for (int slice = 0; slice < items.size(); slice++)
		{
			double[] centre = WheelGeometry.iconCentre(slice);
			double x = CENTRE_X + centre[0] - 16;
			double y = CENTRE_Y - centre[1] - 16;
			Item block = items.get(slice);
			item(graphics, new ItemStack(block), x, y, 2);

			if (activeFilter != PALETTE_FILTER && palette.contains(block))
				paletteMarker(graphics, x + 20, y - 4, 1);
		}

		int pages = pageCount();
		if (pages > 0)
		{
			String label = (page + 1) + "/" + pages;
			PoseStack pose = graphics.pose();
			pose.pushPose();
			pose.translate(CENTRE_X - font.width(label), 240, 0);
			pose.scale(2, 2, 1);
			graphics.drawString(font, label, 0, 0, 0xFFFFFF, true);
			pose.popPose();
		}
	}

	private void drawSelected(GuiGraphics graphics, double ease, double wheelX, double wheelY)
	{
		boolean hovered = WheelGeometry.inSelectedHexagon(wheelX, wheelY);
		double x = 97;
		double y = 19 - ease * 97;
		sprite(graphics, x - 14, y - 19, 0, 1, hovered ? 188 : 119, 1192, 68, 78);

		if (selected != null)
		{
			item(graphics, new ItemStack(selected), x, y, 2.5);
			if (palette.contains(selected))
				paletteMarker(graphics, x + 25, y - 5, 1.25);
		}
	}

	private void drawFilters(GuiGraphics graphics, double ease, double wheelX, double wheelY)
	{
		int count = filters.size();
		int hovered = WheelGeometry.filterAt(wheelX, wheelY, count);

		for (int index = 0; index < count; index++)
		{
			double x = CENTRE_X + (WheelGeometry.filterX(index, count) - 34) * ease;
			double y = CENTRE_Y + 140 * ease;
			sprite(graphics, x, y, 0, 1, index == hovered ? 188 : 119, 1192, 68, 78);

			ModuleIcon icon = filters.get(index).icon();
			if (index == activeFilter)
				sprite(graphics, x + 14 * ease, y + 20 * ease, FRONT, 2.1, 313, 1213, 18, 18);
			else if (icon instanceof ModuleIcon.OfSprite)
				scaled(graphics, x + 16 * ease, y + 20 * ease, FRONT, 2.3, () -> ModuleIcons.draw(graphics, icon, 0, 0));
			else
				scaled(graphics, x + 14 * ease, y + 19 * ease, 0, 2.5, () -> ModuleIcons.draw(graphics, icon, 0, 0));
		}
	}

	private void drawArrows(GuiGraphics graphics, double ease, double wheelX, double wheelY)
	{
		int arrow = WheelGeometry.arrowAt(wheelX, wheelY);
		sprite(graphics, 258 * ease, 94, 0, 1, 0, arrow > 0 ? 1234 : 1179, 50, 54);
		sprite(graphics, 309 * (1 - ease) - 71, 94, 0, 1, 51, arrow < 0 ? 1234 : 1179, 50, 54);
	}

	private void drawTooltip(GuiGraphics graphics, int mouseX, int mouseY, double wheelX, double wheelY, List<Item> shown)
	{
		List<Component> lines = List.of();
		int filter = WheelGeometry.filterAt(wheelX, wheelY, filters.size());
		int slice = WheelGeometry.sliceAt(wheelX, wheelY);
		List<Item> items = WheelPages.page(shown, page);

		if (filter >= 0)
			lines = List.of(filter == activeFilter
					? Component.translatable("buildersbag.selectionwheel.allblocks")
					: Component.translatable("buildersbag.selectionwheel.setfilter", filters.get(filter).name()));
		else if (WheelGeometry.inSelectedHexagon(wheelX, wheelY) && selected != null)
			lines = List.of(Component.translatable("buildersbag.selectionwheel.deselect"), paletteHint(selected));
		else if (slice >= 0 && slice < items.size())
			lines = List.of(Component.translatable("buildersbag.selectionwheel.selectblock", name(items.get(slice))),
					paletteHint(items.get(slice)));

		if (!lines.isEmpty())
			graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button != 0 && button != 1)
			return false;

		boolean right = button == 1;
		double scale = scale(ease());
		double wheelX = toWheelX(mouseX, scale);
		double wheelY = toWheelY(mouseY, scale);

		int arrow = WheelGeometry.arrowAt(wheelX, wheelY);
		if (arrow != 0 && pageCount() > 1)
		{
			turnPage(arrow);
			click();
			return true;
		}

		if (WheelGeometry.inSelectedHexagon(wheelX, wheelY))
		{
			if (!right)
				select(null);
			else if (selected != null)
				togglePalette(selected);
			return true;
		}

		int slice = WheelGeometry.sliceAt(wheelX, wheelY);
		if (slice >= 0)
		{
			List<Item> items = WheelPages.page(shown(), page);
			Item block = slice < items.size() ? items.get(slice) : null;
			if (!right)
				select(block);
			else if (block != null)
				togglePalette(block);
			return true;
		}

		int filter = WheelGeometry.filterAt(wheelX, wheelY, filters.size());
		if (filter >= 0)
		{
			activeFilter = filter == activeFilter ? NO_FILTER : filter;
			page = 0;
			remember();
			click();
			return true;
		}

		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
	{
		if (scrollY != 0)
			turnPage(scrollY > 0 ? 1 : -1);
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers)
	{
		if (minecraft != null)
		{
			int direction = minecraft.options.keyLeft.matches(keyCode, scanCode) ? -1
					: minecraft.options.keyRight.matches(keyCode, scanCode) ? 1 : 0;

			if (direction != 0)
			{
				if (pageCount() > 1)
				{
					turnPage(direction);
					click();
				}
				return true;
			}
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased(int keyCode, int scanCode, int modifiers)
	{
		if (ModKeybinds.WHEEL.matches(keyCode, scanCode))
		{
			selectHoveredAndClose();
			return true;
		}
		return super.keyReleased(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		if (ModKeybinds.WHEEL.matchesMouse(button))
		{
			selectHoveredAndClose();
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public void removed()
	{
		remember();
	}

	private void selectHoveredAndClose()
	{
		if (minecraft != null)
		{
			double mouseX = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
			double mouseY = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight();
			double scale = scale(ease());
			int slice = WheelGeometry.sliceAt(toWheelX(mouseX, scale), toWheelY(mouseY, scale));
			List<Item> items = WheelPages.page(shown(), page);

			if (slice >= 0 && slice < items.size() && items.get(slice) != selected)
				select(items.get(slice));
		}

		onClose();
	}

	private void select(Item block)
	{
		selected = block;
		Optional<Holder<Item>> holder = block == null ? Optional.empty() : Optional.of(block.builtInRegistryHolder());
		Platform.INSTANCE.sendPacketToServer(new ServerboundSelectBlockPacket(holder));
		hat(0.1F);
	}

	private void togglePalette(Item block)
	{
		boolean add = !palette.contains(block);
		if (add)
			palette.add(block);
		else
			palette.remove(block);

		Platform.INSTANCE.sendPacketToServer(new ServerboundModifyPalettePacket(block.builtInRegistryHolder(), add));
		hat(0.7F);

		if (activeFilter == PALETTE_FILTER)
			page = Math.min(page, Math.max(0, pageCount() - 1));
	}

	private void turnPage(int direction)
	{
		page = WheelPages.turn(page, direction, pageCount());
		remember();
	}

	private void remember()
	{
		rememberedType = type;
		rememberedFilter = activeFilter;
		rememberedPage = page;
	}

	private List<Item> shown()
	{
		return activeFilter == NO_FILTER ? allBlocks : filters.get(activeFilter).blocks();
	}

	private int pageCount()
	{
		return WheelPages.pageCount(shown().size());
	}

	private boolean holdsBag()
	{
		return minecraft != null && minecraft.player != null
				&& minecraft.player.getItemInHand(hand).getItem() instanceof BagItem;
	}

	private double ease()
	{
		return WheelGeometry.easeOutElastic((Util.getMillis() - openedAt) / OPEN_MILLIS);
	}

	/** Never zero, since the mouse maths divides by it. */
	private double scale(double ease)
	{
		return SCALE * Math.max(ease, 0.05) * height / 350.0;
	}

	private double toWheelX(double mouseX, double scale)
	{
		return (mouseX - width / 2.0) / scale;
	}

	private double toWheelY(double mouseY, double scale)
	{
		return -(mouseY - height / 2.0) / scale;
	}

	private void hat(float pitch)
	{
		if (minecraft != null && minecraft.player != null)
			BagInput.playPickSound(minecraft.player, 0.5F, pitch);
	}

	private void click()
	{
		if (minecraft != null)
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 0.2F));
	}

	private Component paletteHint(Item block)
	{
		return Component.translatable(palette.contains(block)
				? "buildersbag.selectionwheel.removefrompalette"
				: "buildersbag.selectionwheel.addtopalette", name(block));
	}

	private static Component name(Item block)
	{
		return new ItemStack(block).getHoverName();
	}

	private static void paletteMarker(GuiGraphics graphics, double x, double y, double scale)
	{
		scaled(graphics, x, y, FRONT, scale,
				() -> graphics.blitSprite(ModuleIcon.PALETTE_SPRITE, 0, 0, ModuleIcons.SIZE, ModuleIcons.SIZE));
	}

	private static void sprite(GuiGraphics graphics, double x, double y, double z, double scale, int u, int v,
			int width, int height)
	{
		scaled(graphics, x, y, z, scale,
				() -> graphics.blit(TEXTURE, 0, 0, u, v, width, height, TEXTURE_WIDTH, TEXTURE_HEIGHT));
	}

	private static void item(GuiGraphics graphics, ItemStack stack, double x, double y, double scale)
	{
		scaled(graphics, x, y, 0, scale, () -> graphics.renderItem(stack, 0, 0));
	}

	private static void scaled(GuiGraphics graphics, double x, double y, double z, double scale, Runnable draw)
	{
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(x, y, z);
		pose.scale((float) scale, (float) scale, 1);
		// Scaling changes the normals too, which would make blocks darker than in a slot.
		pose.last().normal().identity();
		draw.run();
		pose.popPose();
	}
}
