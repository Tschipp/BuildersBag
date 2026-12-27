// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.compat.RechiseledCompat;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModBagModuleTypes;

public record RechiseledModule(ModuleSettings settings) implements BagModule
{
	public static final MapCodec<RechiseledModule> CODEC =
			ModuleSettings.CODEC.xmap(RechiseledModule::new, RechiseledModule::settings);

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.RECHISELED.get();
	}

	@Override
	public void addConversions(ConversionSink sink)
	{
		if (Platform.INSTANCE.isModLoaded(RechiseledCompat.MOD_ID))
			RechiseledCompat.groups(sink.isClient()).forEach(sink::addGroup);
	}
}
