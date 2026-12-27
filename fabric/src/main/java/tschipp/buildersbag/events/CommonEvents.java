// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.events;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.InteractionResult;
import tschipp.buildersbag.BuildersBagEvents;

public class CommonEvents
{
	public static void registerEvents()
	{
		CommonLifecycleEvents.TAGS_LOADED.register((RegistryAccess registries, boolean client) ->
		{
			if (client)
				BuildersBagEvents.onClientTagsUpdated();
			else
				BuildersBagEvents.onServerTagsUpdated();
		});

		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
		{
			BuildersBagEvents.onPlaceFromHand(player, hand, hit.getBlockPos(), hit.getDirection());
			return InteractionResult.PASS;
		});
	}
}
