// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ModuleSettings;

import java.util.function.Supplier;

/** Only a switch. What it does is wherever something asks whether its type is active. */
public record SimpleModule(Supplier<BagModuleType<SimpleModule>> typeSupplier, ModuleSettings settings) implements BagModule
{
	public static MapCodec<SimpleModule> codec(Supplier<BagModuleType<SimpleModule>> type)
	{
		return ModuleSettings.CODEC.xmap(settings -> new SimpleModule(type, settings), SimpleModule::settings);
	}

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return typeSupplier.get();
	}
}
