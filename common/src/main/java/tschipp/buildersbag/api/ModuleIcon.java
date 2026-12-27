// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import tschipp.buildersbag.Constants;

public sealed interface ModuleIcon permits ModuleIcon.OfItem, ModuleIcon.OfSprite
{
	ResourceLocation PALETTE_SPRITE = Constants.id("module/palette");

	ModuleIcon DEFAULT = item(Items.PAPER);

	Codec<ModuleIcon> CODEC = Codec
			.either(ResourceLocation.CODEC, ResourceLocation.CODEC.fieldOf("sprite").codec())
			.xmap(either -> either.map(ModuleIcon::item, ModuleIcon::sprite),
					icon -> switch (icon)
					{
						case OfItem(ResourceLocation id) -> Either.left(id);
						case OfSprite(ResourceLocation sprite) -> Either.right(sprite);
					});

	static ModuleIcon item(Item item)
	{
		return item(BuiltInRegistries.ITEM.getKey(item));
	}

	static ModuleIcon item(ResourceLocation id)
	{
		return new OfItem(id);
	}

	static ModuleIcon sprite(ResourceLocation sprite)
	{
		return new OfSprite(sprite);
	}

	/** Only the id: looking up an item of a missing mod while loading would keep the world from opening. */
	record OfItem(ResourceLocation id) implements ModuleIcon
	{
		public Item item()
		{
			return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.PAPER);
		}
	}

	record OfSprite(ResourceLocation sprite) implements ModuleIcon
	{
	}
}
