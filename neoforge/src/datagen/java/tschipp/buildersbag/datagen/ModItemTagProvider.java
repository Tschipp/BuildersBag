// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import tschipp.buildersbag.compat.BagBitInventory;
import tschipp.buildersbag.data.ModTags;
import tschipp.buildersbag.registry.ModContent;

import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends IntrinsicHolderTagsProvider<Item>
{
	public ModItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup)
	{
		super(output, Registries.ITEM, lookup, item -> item.builtInRegistryHolder().key());
	}

	@Override
	protected void addTags(HolderLookup.Provider provider)
	{
		tag(ModTags.BAG_BLACKLIST);

		tag(ModTags.BIT_CHISELS).addOptionalTag(ResourceLocation.fromNamespaceAndPath(BagBitInventory.MOD_ID, "chisel"));

		tag(ModTags.ACCESSORIES_BACK_SLOT).add(ModContent.BAG.get());

		tag(ModTags.CURIOS_BACK_SLOT).add(ModContent.BAG.get());
		tag(ModTags.TRINKETS_BACK_SLOT).add(ModContent.BAG.get());
	}

	@Override
	public String getName()
	{
		return "Builder's Bag Item Tags";
	}
}
