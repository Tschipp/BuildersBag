// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.module.builtin;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ModuleIcon;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.List;

public record CombinedModule(HolderSet<BagModule> modules, ModuleSettings settings) implements BagModule
{
	public static final MapCodec<CombinedModule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			RegistryCodecs.homogeneousList(BagModule.REGISTRY).fieldOf("modules")
					.forGetter(CombinedModule::modules),
			ModuleSettings.CODEC.forGetter(CombinedModule::settings)
	).apply(instance, CombinedModule::new));

	@Override
	public BagModuleType<? extends BagModule> type()
	{
		return ModBagModuleTypes.COMBINED.get();
	}

	/**
	 * Leaves out modules with slots, since there's no panel for them here, and other combined modules, since a tag
	 * could contain the module it belongs to.
	 */
	@Override
	public List<Holder<BagModule>> parts()
	{
		return modules.stream()
				.filter(part -> !(part.value() instanceof CombinedModule) && BagModule.slotsOf(part.value()).isEmpty()
						&& part.value().isAvailable())
				.toList();
	}

	@Override
	public boolean isAvailable()
	{
		return BagModule.super.isAvailable() && !parts().isEmpty();
	}

	@Override
	public List<ModuleIcon> icons()
	{
		List<ModuleIcon> icons = parts().stream()
				.flatMap(part -> part.value().icons().stream())
				.distinct()
				.toList();
		return settings.icon().isPresent() || icons.isEmpty() ? BagModule.super.icons() : icons;
	}
}
