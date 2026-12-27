// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.furnace;

import net.fabricmc.api.ClientModInitializer;
import tschipp.buildersbag.api.client.ModuleRenderers;

public class FurnaceFabricClient implements ClientModInitializer
{
	@Override
	public void onInitializeClient()
	{
		ModuleRenderers.register(() -> FurnaceModule.TYPE, new FurnaceRenderer());
	}
}
