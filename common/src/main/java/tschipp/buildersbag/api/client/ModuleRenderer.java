// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.client.gui.ModuleIcons;

import java.util.List;

public interface ModuleRenderer<T extends BagModule>
{
	default void renderButton(GuiGraphics graphics, Area<T> area)
	{
		ModuleIcons.draw(graphics, ModuleIcons.current(area.module().icons()),
				area.x() + (area.width() - ModuleIcons.SIZE) / 2, area.y() + (area.height() - ModuleIcons.SIZE) / 2);
	}

	/**
	 * Drawn behind the slots, which start 7 pixels from the top and are 18 pixels high each. For more room see
	 * {@link BagModule#extraPanelHeight} and {@link BagModule#roomBesideSlots}.
	 */
	default void renderPanel(GuiGraphics graphics, Area<T> area)
	{
	}

	default void addTooltip(Area<T> area, List<Component> lines)
	{
	}

	default List<Component> panelTooltip(Area<T> area)
	{
		return List.of();
	}

	record Area<T extends BagModule>(ResourceKey<BagModule> id, T module, ModuleState state, int x, int y, int width,
			int height, int mouseX, int mouseY, float partialTick)
	{
	}
}
