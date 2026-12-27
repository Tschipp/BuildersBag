// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.projecte;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;

@Mod(ProjectEAddon.MOD_ID)
public class ProjectEAddon
{
	public static final String MOD_ID = "buildersbag_projecte";

	private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "projecte");

	public static final ResourceKey<BagModule> PROJECTE = ResourceKey.create(BagModule.REGISTRY, ID);

	public ProjectEAddon(IEventBus modBus)
	{
		modBus.addListener(RegisterEvent.class, event ->
				event.register(BagModuleType.REGISTRY, ID, () -> ProjectEModule.TYPE));
	}
}
