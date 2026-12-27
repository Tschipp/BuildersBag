// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import tschipp.buildersbag.api.client.ModuleRenderer;
import tschipp.buildersbag.furnace.FurnaceModule.Heat;

import java.util.List;

public class FurnaceRenderer implements ModuleRenderer<FurnaceModule>
{
	private static final int BORDER_DARK = 0xFF373737;
	private static final int BORDER_LIGHT = 0xFFFFFFFF;
	private static final int EMPTY = 0xFF8B8B8B;
	private static final int FLAME_TOP = 0xFFFFE14D;
	private static final int FLAME_BOTTOM = 0xFFD42A0A;
	private static final int SLOT_SIZE = 18;

	@Override
	public void renderPanel(GuiGraphics graphics, Area<FurnaceModule> area)
	{
		int slotLeft = area.x() + (area.width() - SLOT_SIZE - area.module().roomBesideSlots()) / 2;
		int left = slotLeft + SLOT_SIZE + 1;
		int right = left + FurnaceModule.BAR_WIDTH - 2;
		int top = area.y() + 8;
		int bottom = top + SLOT_SIZE - 2;
		graphics.fill(left - 1, top - 1, right + 1, bottom + 1, EMPTY);
		graphics.fill(left - 1, top - 1, right, bottom, BORDER_DARK);
		graphics.fill(left, top, right + 1, bottom + 1, BORDER_LIGHT);
		graphics.fillGradient(left, top, right, bottom, FLAME_TOP, FLAME_BOTTOM);
		graphics.fill(left, top, right, bottom - flameHeight(Heat.of(area.state()), bottom - top), EMPTY);
	}

	@Override
	public void addTooltip(Area<FurnaceModule> area, List<Component> lines)
	{
		lines.add(fuelLine(area));
	}

	@Override
	public List<Component> panelTooltip(Area<FurnaceModule> area)
	{
		return List.of(fuelLine(area));
	}

	private static Component fuelLine(Area<FurnaceModule> area)
	{
		int items = area.module().budget(area.state()) / area.module().fuelConsumption();
		return items > 0
				? Component.translatable("buildersbag_furnace.fuel", items).withStyle(ChatFormatting.GOLD)
				: Component.translatable("buildersbag_furnace.no_fuel").withStyle(ChatFormatting.RED);
	}

	private static int flameHeight(Heat heat, int full)
	{
		return heat.left() == 0 ? 0 : Mth.clamp(Math.round((float) full * heat.left() / heat.full()), 1, full);
	}
}
