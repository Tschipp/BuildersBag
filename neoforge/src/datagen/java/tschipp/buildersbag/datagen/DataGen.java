// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import tschipp.buildersbag.Constants;

import java.util.Set;

/** For both loaders. Writes into :common. */
@EventBusSubscriber(modid = Constants.MOD_ID)
public class DataGen
{
	@SubscribeEvent
	public static void gather(GatherDataEvent event)
	{
		event.createDatapackRegistryObjects(ModDatapackEntries.BUILDER, Set.of(Constants.MOD_ID));

		if (event.includeServer())
		{
			event.createProvider(ModItemTagProvider::new);
			// Must come after createDatapackRegistryObjects so the lookup has our modules.
			event.createProvider(ModBagModuleTagProvider::new);
			event.createProvider(ModRecipeProvider::new);
		}

		if (event.includeClient())
		{
			event.addProvider(new ModItemModelProvider(event.getGenerator().getPackOutput(), event.getExistingFileHelper()));
			event.addProvider(new ModLanguageProvider(event.getGenerator().getPackOutput()));
		}
	}
}
