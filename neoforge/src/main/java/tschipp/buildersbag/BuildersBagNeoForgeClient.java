// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import tschipp.buildersbag.client.BagInput;
import tschipp.buildersbag.client.ModelHooks;
import tschipp.buildersbag.client.gui.BagScreen;
import tschipp.buildersbag.client.keybinds.ModKeybinds;
import tschipp.buildersbag.compat.ClothConfigCompat;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModContent;

@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class BuildersBagNeoForgeClient
{
	public BuildersBagNeoForgeClient(IEventBus modBus, ModContainer container)
	{
		modBus.addListener(RegisterMenuScreensEvent.class,
				event -> event.register(ModContent.BAG_MENU.get(), BagScreen::new));

		ModelHooks.register(modBus);

		modBus.addListener(RegisterKeyMappingsEvent.class, event -> ModKeybinds.ALL.forEach(event::register));
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class,
				event -> ModKeybinds.onClientTick(Minecraft.getInstance().player));

		NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, event ->
		{
			if (event.isPickBlock() && BagInput.onPickBlock(Minecraft.getInstance()))
			{
				event.setCanceled(true);
				event.setSwingHand(false);
			}
		});

		// Only fires while no screen is open.
		NeoForge.EVENT_BUS.addListener(InputEvent.MouseScrollingEvent.class, event ->
		{
			if (BagInput.onScroll(Minecraft.getInstance(), event.getScrollDeltaY()))
				event.setCanceled(true);
		});

		if (Platform.INSTANCE.isModLoaded("cloth_config"))
			container.registerExtensionPoint(IConfigScreenFactory.class,
					(mod, parent) -> ClothConfigCompat.getConfigScreen(parent));
	}
}
