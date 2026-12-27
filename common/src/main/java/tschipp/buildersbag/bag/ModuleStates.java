// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.bag;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleState;

import java.util.HashMap;
import java.util.Map;

public record ModuleStates(Map<ResourceKey<BagModule>, ModuleState> states)
{
	public static final ModuleStates EMPTY = new ModuleStates(Map.of());

	public static final Codec<ModuleStates> CODEC = Codec
			.unboundedMap(ResourceKey.codec(BagModule.REGISTRY), ModuleState.CODEC)
			.xmap(ModuleStates::new, ModuleStates::states);

	public static final StreamCodec<RegistryFriendlyByteBuf, ModuleStates> STREAM_CODEC =
			ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public ModuleState get(ResourceKey<BagModule> module)
	{
		return states.getOrDefault(module, ModuleState.DEFAULT);
	}

	public boolean isEnabled(ResourceKey<BagModule> module)
	{
		return get(module).enabled();
	}

	public ModuleStates with(ResourceKey<BagModule> module, ModuleState state)
	{
		Map<ResourceKey<BagModule>, ModuleState> copy = new HashMap<>(states);
		copy.put(module, state);
		return new ModuleStates(Map.copyOf(copy));
	}
}
