// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.compat.ChiselRebornCompat;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModBagModuleTypes;

public record ChiselRebornModule(ModuleSettings settings) implements BagModule
{
	public static final MapCodec<ChiselRebornModule> CODEC =
			ModuleSettings.CODEC.xmap(ChiselRebornModule::new, ChiselRebornModule::settings);

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.CHISEL_REBORN.get();
	}

	@Override
	public void addConversions(ConversionSink sink)
	{
		if (Platform.INSTANCE.isModLoaded(ChiselRebornCompat.MOD_ID))
			ChiselRebornCompat.groups().forEach(sink::addGroup);
	}
}
