// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.gui;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.api.ModuleIcon;

import java.util.List;

public final class ModuleIcons
{
	public static final int SIZE = 16;

	private static final int CYCLE_MILLIS = 1000;

	private ModuleIcons()
	{
	}

	public static ModuleIcon current(List<ModuleIcon> icons)
	{
		return icons.get((int) (Util.getMillis() / CYCLE_MILLIS % icons.size()));
	}

	public static void draw(GuiGraphics graphics, ModuleIcon icon, int x, int y)
	{
		switch (icon)
		{
			case ModuleIcon.OfItem item -> graphics.renderItem(new ItemStack(item.item()), x, y);
			case ModuleIcon.OfSprite(ResourceLocation sprite) -> graphics.blitSprite(sprite, x, y, SIZE, SIZE);
		}
	}
}
