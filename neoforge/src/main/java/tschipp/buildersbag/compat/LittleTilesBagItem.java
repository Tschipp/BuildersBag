// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import team.creative.creativecore.common.util.type.map.HashMapList;
import team.creative.littletiles.api.common.ingredient.ILittleIngredientSupplier;
import team.creative.littletiles.common.action.LittleAction;
import team.creative.littletiles.common.ingredient.BlockIngredient;
import team.creative.littletiles.common.ingredient.BlockIngredientEntry;
import team.creative.littletiles.common.ingredient.LittleIngredient;
import team.creative.littletiles.common.ingredient.LittleIngredients;
import team.creative.littletiles.common.ingredient.LittleInventory;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.List;
import java.util.Optional;

public final class LittleTilesBagItem extends BagItem implements ILittleIngredientSupplier
{
	public static final String MOD_ID = "littletiles";

	private LittleTilesBagItem(Properties properties)
	{
		super(properties);
	}

	public static BagItem create(Properties properties)
	{
		return new LittleTilesBagItem(properties);
	}

	/** A simulation passes in a copy of the bag. */
	@Override
	public void requestIngredients(ItemStack bag, LittleIngredients wanted, LittleIngredients overflow,
			LittleInventory inventory)
	{
		Player player = inventory.getPlayer();
		BlockIngredient blocks = wanted.get(BlockIngredient.class);
		if (player == null || blocks == null || !savesChanges(inventory, player, bag))
			return;

		paying(bag, player).ifPresent(crafting ->
		{
			// Paying removes entries, so go through a copy.
			for (BlockIngredientEntry entry : List.copyOf(blocks.getContent()))
				pay(crafting, entry.getBlockStack(), wanted, overflow, player.registryAccess());

			if (!inventory.isSimulation())
				crafting.giveSurplusTo(player);
		});
	}

	/** LittleTiles also looks into items like backpacks, but doesn't save what changes in there. */
	private static boolean savesChanges(LittleInventory inventory, Player player, ItemStack bag)
	{
		return inventory.isSimulation() || player.getInventory().contains(stack -> stack == bag);
	}

	private static Optional<BagCraftingContext> paying(ItemStack bag, Player player)
	{
		return BagCraftingContext.of(bag, player.level(), ModBagModuleTypes.LITTLE_TILES.get());
	}

	private static void pay(BagCraftingContext crafting, ItemStack block, LittleIngredients wanted,
			LittleIngredients overflow, HolderLookup.Provider registries)
	{
		LittleIngredients worth = LittleIngredient.extractWithoutCount(registries, block, false);
		if (worth == null)
			return;

		int needed = wanted.getMinimumCount(worth, Integer.MAX_VALUE);
		int taken = crafting.takeUpTo(RecipeIndex.itemId(block.getItem()), needed);
		if (taken > 0)
		{
			worth.scale(taken);
			overflow.add(wanted.sub(worth));
		}
	}

	@Override
	public void collect(HashMapList<String, ItemStack> collected, ItemStack bag, Player player)
	{
		paying(bag, player).ifPresent(crafting -> collected.add(getDescriptionId(), crafting.materialBlocks().stream()
				.filter(LittleTilesBagItem::canBeTiles)
				.map(ItemStack::new)
				.toList()));
	}

	private static boolean canBeTiles(Item item)
	{
		return LittleAction.isBlockValid(Block.byItem(item).defaultBlockState());
	}
}
