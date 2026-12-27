// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * @param maxDepth how many conversions in a row may lead to something this module makes. Modules with big groups, such
 *                 as Stonecutting, need a low one, or the search gives up too early.
 */
public record ModuleSettings(Priority priority, int maxDepth, Optional<ModuleIcon> icon, Optional<Tool> tool,
		Optional<String> requiresMod)
{
	public static final MapCodec<ModuleSettings> CODEC = codec(4);

	public static MapCodec<ModuleSettings> codec(int defaultMaxDepth)
	{
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
				Priority.CODEC.optionalFieldOf("priority", Priority.NORMAL).forGetter(ModuleSettings::priority),
				Codec.intRange(1, 32).optionalFieldOf("max_depth", defaultMaxDepth).forGetter(ModuleSettings::maxDepth),
				ModuleIcon.CODEC.optionalFieldOf("icon").forGetter(ModuleSettings::icon),
				Tool.CODEC.optionalFieldOf("tool").forGetter(ModuleSettings::tool),
				Codec.STRING.optionalFieldOf("requires_mod").forGetter(ModuleSettings::requiresMod)
		).apply(instance, ModuleSettings::new));
	}

	public enum Priority implements StringRepresentable
	{
		HIGHEST("highest", 4),
		HIGH("high", 3),
		NORMAL("normal", 2),
		LOW("low", 1),
		LOWEST("lowest", 0);

		public static final Codec<Priority> CODEC = StringRepresentable.fromEnum(Priority::values);

		private final String name;
		private final int weight;

		Priority(String name, int weight)
		{
			this.name = name;
			this.weight = weight;
		}

		public int weight()
		{
			return weight;
		}

		@Override
		public String getSerializedName()
		{
			return name;
		}
	}

	public record Tool(HolderSet<Item> items, int damages)
	{
		public static final Codec<Tool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				RegistryCodecs.homogeneousList(Registries.ITEM).fieldOf("items").forGetter(Tool::items),
				Codec.INT.optionalFieldOf("damages", 0).forGetter(Tool::damages)
		).apply(instance, Tool::new));

		public boolean matches(ItemStack stack)
		{
			return !stack.isEmpty() && items.contains(stack.getItemHolder());
		}

		public ModuleSlot toSlot()
		{
			return ModuleSlot.required(ModuleSlot.TOOL, this::matches).wornBy(damages);
		}
	}
}
