// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.client.ModuleRenderer;
import tschipp.buildersbag.api.client.ModuleRenderers;
import tschipp.buildersbag.menu.BagMenu;

import java.util.ArrayList;
import java.util.List;

import static tschipp.buildersbag.menu.BagMenuLayout.COMPACT_BUTTON_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.COMPACT_BUTTON_X;
import static tschipp.buildersbag.menu.BagMenuLayout.LEFT_OFFSET;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_BUTTON_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.MODULE_PANEL_WIDTH;
import static tschipp.buildersbag.menu.BagMenuLayout.PANEL_TILE;
import static tschipp.buildersbag.menu.BagMenuLayout.PANEL_WIDTH;
import static tschipp.buildersbag.menu.BagMenuLayout.SELECTED_PANEL_X;
import static tschipp.buildersbag.menu.BagMenuLayout.SELECTED_PANEL_Y;
import static tschipp.buildersbag.menu.BagMenuLayout.SLOT_SIZE;
import static tschipp.buildersbag.menu.BagMenuLayout.inventoryTop;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleButtonX;
import static tschipp.buildersbag.menu.BagMenuLayout.moduleButtonY;
import static tschipp.buildersbag.menu.BagMenuLayout.modulePanelX;
import static tschipp.buildersbag.menu.BagMenuLayout.panelHeight;

public class BagScreen extends AbstractContainerScreen<BagMenu>
{
	private static final ResourceLocation PANEL = Constants.id("bag/panel");
	private static final ResourceLocation SELECTED = Constants.id("bag/selected");
	private static final ResourceLocation SLOT = Constants.id("bag/slot");

	private static final WidgetSprites COMPACT_BUTTON = new WidgetSprites(Constants.id("bag/button"),
			Constants.id("bag/button_hovered"));

	private static final WidgetSprites MODULE_BUTTON = new WidgetSprites(Constants.id("bag/enabled"),
			Constants.id("bag/disabled"), Constants.id("bag/enabled_hovered"), Constants.id("bag/disabled_hovered"));

	private static final int LABEL_COLOUR = 0x404040;

	private final List<ModuleRenderer<BagModule>> renderers;

	public BagScreen(BagMenu menu, Inventory playerInventory, Component title)
	{
		super(menu, playerInventory, title);
		this.renderers = menu.modules().stream().map(entry -> ModuleRenderers.of(entry.module())).toList();

		this.imageWidth = menu.imageWidth();
		this.imageHeight = panelHeight(menu.rows());
		this.titleLabelX = menu.panelLeft() + LEFT_OFFSET;
		this.titleLabelY = 6;
		this.inventoryLabelX = menu.panelLeft() + LEFT_OFFSET;
		this.inventoryLabelY = inventoryTop(menu.rows()) - 11;
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.blitSprite(PANEL, panelX(), topPos, PANEL_WIDTH, imageHeight);

		graphics.blitSprite(SELECTED, panelX() + SELECTED_PANEL_X, topPos + SELECTED_PANEL_Y,
				PANEL_TILE, PANEL_TILE);

		renderModules(graphics, mouseX, mouseY, partialTick);
		renderCompactButton(graphics, mouseX, mouseY);

		for (Slot slot : menu.slots)
			if (slot.isActive())
				graphics.blitSprite(SLOT, leftPos + slot.x - 1, topPos + slot.y - 1, SLOT_SIZE, SLOT_SIZE);
	}

	private void renderCompactButton(GuiGraphics graphics, int mouseX, int mouseY)
	{
		int x = panelX() + COMPACT_BUTTON_X;
		int y = topPos + imageHeight;

		graphics.blitSprite(COMPACT_BUTTON.get(true, isOverCompact(mouseX, mouseY)), x, y,
				COMPACT_BUTTON_SIZE, COMPACT_BUTTON_SIZE);
		graphics.renderItem(new ItemStack(Items.CHEST), x + 8, y + 8);
	}

	private void renderModules(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		int hovered = moduleAt(mouseX, mouseY);

		for (int index = 0; index < menu.modules().size(); index++)
		{
			ModuleRenderer.Area<BagModule> button = buttonArea(index, mouseX, mouseY, partialTick);
			graphics.blitSprite(MODULE_BUTTON.get(button.state().enabled(), index == hovered), button.x(), button.y(),
					button.width(), button.height());

			RenderSystem.enableBlend();
			renderers.get(index).renderButton(graphics, button);

			if (menu.isPanelOpen(index))
			{
				ModuleRenderer.Area<BagModule> panel = panelArea(index, mouseX, mouseY, partialTick);
				graphics.blitSprite(PANEL, panel.x(), panel.y(), panel.width(), panel.height());
				RenderSystem.enableBlend();
				renderers.get(index).renderPanel(graphics, panel);
			}
			RenderSystem.disableBlend();
		}
	}

	private ModuleRenderer.Area<BagModule> buttonArea(int index, int mouseX, int mouseY, float partialTick)
	{
		BagMenu.ModuleEntry entry = menu.modules().get(index);
		return new ModuleRenderer.Area<>(entry.id(), entry.module(), menu.moduleState(entry),
				panelX() + moduleButtonX(index), topPos + moduleButtonY(index), MODULE_BUTTON_SIZE,
				MODULE_BUTTON_SIZE, mouseX, mouseY, partialTick);
	}

	private ModuleRenderer.Area<BagModule> panelArea(int index, int mouseX, int mouseY, float partialTick)
	{
		BagMenu.ModuleEntry entry = menu.modules().get(index);
		return new ModuleRenderer.Area<>(entry.id(), entry.module(), menu.moduleState(entry),
				panelX() + modulePanelX(index), topPos + entry.panelY(), MODULE_PANEL_WIDTH,
				entry.panelHeight(), mouseX, mouseY, partialTick);
	}

	@Override
	protected void containerTick()
	{
		super.containerTick();
		if (minecraft != null && minecraft.player != null)
			menu.updateModuleData(minecraft.player);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		graphics.drawString(font, title, titleLabelX, titleLabelY, LABEL_COLOUR, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOUR, false);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		super.render(graphics, mouseX, mouseY, partialTick);
		renderModuleTooltip(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	private void renderModuleTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		if (isOverCompact(mouseX, mouseY))
		{
			List<Component> lines = List.of(Component.translatable("buildersbag.compact").withStyle(ChatFormatting.BOLD),
					Component.translatable("buildersbag.compact.description").withStyle(ChatFormatting.GRAY));
			graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
			return;
		}

		int panel = panelAt(mouseX, mouseY);
		boolean overItem = hoveredSlot != null && hoveredSlot.hasItem();
		if (panel >= 0 && !overItem && menu.getCarried().isEmpty())
			graphics.renderComponentTooltip(font,
					renderers.get(panel).panelTooltip(panelArea(panel, mouseX, mouseY, partialTick)), mouseX, mouseY);

		int hovered = moduleAt(mouseX, mouseY);
		if (hovered < 0)
			return;

		BagMenu.ModuleEntry entry = menu.modules().get(hovered);
		ModuleRenderer.Area<BagModule> button = buttonArea(hovered, mouseX, mouseY, partialTick);
		List<Component> lines = new ArrayList<>();
		lines.add(BagModule.name(entry.id()));

		List<Holder<BagModule>> parts = entry.module().parts();
		if (!parts.isEmpty())
			lines.add(ComponentUtils.formatList(parts, Component.literal(", "),
					part -> BagModule.name(part.unwrapKey().orElseThrow())).withStyle(ChatFormatting.GRAY));

		renderers.get(hovered).addTooltip(button, lines);

		lines.add(Component.translatable(button.state().enabled()
				? "buildersbag.module.click_to_disable"
				: "buildersbag.module.click_to_enable").withStyle(ChatFormatting.GRAY));

		if (entry.hasPanel())
			lines.add(Component.translatable("buildersbag.module.shift_click_to_toggle_slots")
					.withStyle(ChatFormatting.DARK_GRAY));

		graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (isOverCompact((int) mouseX, (int) mouseY))
		{
			press(BagMenu.BUTTON_COMPACT);
			return true;
		}

		int module = moduleAt((int) mouseX, (int) mouseY);
		if (module >= 0)
		{
			boolean expand = hasShiftDown() && menu.modules().get(module).hasPanel();
			press(BagMenu.buttonFor(module, expand));
			return true;
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	private void press(int id)
	{
		if (minecraft == null || minecraft.gameMode == null || minecraft.player == null)
			return;

		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
		menu.clickMenuButton(minecraft.player, id);

		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}

	private int panelX()
	{
		return leftPos + menu.panelLeft();
	}

	private boolean isOverCompact(int mouseX, int mouseY)
	{
		return isInside(mouseX, mouseY, panelX() + COMPACT_BUTTON_X, topPos + imageHeight,
				COMPACT_BUTTON_SIZE, COMPACT_BUTTON_SIZE);
	}

	private int moduleAt(int mouseX, int mouseY)
	{
		for (int index = 0; index < menu.modules().size(); index++)
			if (isInside(mouseX, mouseY, panelX() + moduleButtonX(index), topPos + moduleButtonY(index),
					MODULE_BUTTON_SIZE, MODULE_BUTTON_SIZE))
				return index;
		return -1;
	}

	private int panelAt(int mouseX, int mouseY)
	{
		for (int index = 0; index < menu.modules().size(); index++)
		{
			BagMenu.ModuleEntry entry = menu.modules().get(index);
			if (isInside(mouseX, mouseY, panelX() + modulePanelX(index), topPos + entry.panelY(),
					MODULE_PANEL_WIDTH, entry.panelHeight()) && menu.isPanelOpen(index))
				return index;
		}
		return -1;
	}

	/** Otherwise Fabric would drop the carried stack when clicking something beside the panel. */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton)
	{
		return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton)
				&& !isOverAttachment((int) mouseX, (int) mouseY);
	}

	private boolean isOverAttachment(int mouseX, int mouseY)
	{
		return isOverCompact(mouseX, mouseY) || moduleAt(mouseX, mouseY) >= 0 || panelAt(mouseX, mouseY) >= 0
				|| isInside(mouseX, mouseY, panelX() + SELECTED_PANEL_X, topPos + SELECTED_PANEL_Y,
				PANEL_TILE, PANEL_TILE);
	}

	private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height)
	{
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}
}
