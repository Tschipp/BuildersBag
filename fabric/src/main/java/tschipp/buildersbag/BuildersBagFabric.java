// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.fabricmc.api.ModInitializer;
import tschipp.buildersbag.compat.AccessoriesCompat;
import tschipp.buildersbag.compat.TrinketsCompat;
import tschipp.buildersbag.events.CommonEvents;
import tschipp.buildersbag.platform.Platform;

public class BuildersBagFabric implements ModInitializer
{
	@Override
	public void onInitialize()
	{
		BuildersBagCommon.init();
		BuildersBagCommon.afterRegistration();

		if (!Platform.INSTANCE.isModLoaded(AccessoriesCompat.MOD_ID) && Platform.INSTANCE.isModLoaded(TrinketsCompat.MOD_ID))
			TrinketsCompat.init();

		CommonEvents.registerEvents();
	}
}
