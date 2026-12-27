// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.client.player.ClientPickBlockApplyCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.client.BagInput;
import tschipp.buildersbag.client.ModelHooks;
import tschipp.buildersbag.client.gui.BagScreen;
import tschipp.buildersbag.client.keybinds.ModKeybinds;
import tschipp.buildersbag.registry.ModContent;

public class BuildersBagFabricClient implements ClientModInitializer
{
	@Override
	public void onInitializeClient()
	{
		MenuScreens.register(ModContent.BAG_MENU.get(), BagScreen::new);
		ModelHooks.register();

		ModKeybinds.ALL.forEach(KeyBindingHelper::registerKeyBinding);
		ClientTickEvents.END_CLIENT_TICK.register(client -> ModKeybinds.onClientTick(client.player));

		// Apply, not gather: only an empty apply result stops vanilla from picking.
		ClientPickBlockApplyCallback.EVENT.register((player, result, stack) ->
				BagInput.onPickBlock(Minecraft.getInstance()) ? ItemStack.EMPTY : stack);
	}
}
