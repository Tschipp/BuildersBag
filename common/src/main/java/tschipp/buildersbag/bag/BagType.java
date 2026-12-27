// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;

import java.util.List;
import java.util.Optional;

public record BagType(int size, HolderSet<BagModule> modules, Optional<ResourceKey<BagType>> upgradesTo,
		ResourceLocation model, Component name, int sortOrder)
{
	public static final ResourceKey<Registry<BagType>> REGISTRY = ResourceKey.createRegistryKey(Constants.id("bag_type"));

	public static final Codec<BagType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.intRange(1, 54).fieldOf("size").forGetter(BagType::size),
			RegistryCodecs.homogeneousList(BagModule.REGISTRY).optionalFieldOf("modules", HolderSet.direct())
					.forGetter(BagType::modules),
			ResourceKey.codec(REGISTRY).optionalFieldOf("upgrades_to").forGetter(BagType::upgradesTo),
			ResourceLocation.CODEC.fieldOf("model").forGetter(BagType::model),
			ComponentSerialization.CODEC.fieldOf("name").forGetter(BagType::name),
			Codec.INT.optionalFieldOf("sort_order", 0).forGetter(BagType::sortOrder)
	).apply(instance, BagType::new));

	/** Buttons go by index, so this has to be the same on client and server. */
	public List<Holder.Reference<BagModule>> availableModules()
	{
		return modules.stream()
				.distinct()
				.filter(module -> module.value().isAvailable())
				.map(module -> (Holder.Reference<BagModule>) module)
				.toList();
	}
}
