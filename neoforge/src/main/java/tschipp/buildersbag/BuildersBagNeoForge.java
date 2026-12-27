// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import tschipp.buildersbag.compat.AccessoriesCompat;
import tschipp.buildersbag.compat.CuriosCompat;
import tschipp.buildersbag.platform.Platform;

@Mod(Constants.MOD_ID)
public class BuildersBagNeoForge
{
	public BuildersBagNeoForge(IEventBus modBus, ModContainer container)
	{
		BuildersBagCommon.init();

		// Accessories handles Curios slots itself.
		if (!Platform.INSTANCE.isModLoaded(AccessoriesCompat.MOD_ID) && Platform.INSTANCE.isModLoaded(CuriosCompat.MOD_ID))
			CuriosCompat.init();

		modBus.addListener(FMLCommonSetupEvent.class,
				event -> event.enqueueWork(BuildersBagCommon::afterRegistration));
	}
}
