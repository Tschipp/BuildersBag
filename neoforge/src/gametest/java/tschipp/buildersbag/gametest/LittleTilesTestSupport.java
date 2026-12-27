// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import team.creative.creativecore.common.util.type.map.HashMapList;
import team.creative.littletiles.LittleTilesRegistry;
import team.creative.littletiles.api.common.ingredient.ILittleIngredientInventory;
import team.creative.littletiles.api.common.ingredient.ILittleIngredientSupplier;
import team.creative.littletiles.common.action.LittleAction;
import team.creative.littletiles.common.action.source.LittleActionSource;
import team.creative.littletiles.common.block.little.registry.LittleBlockRegistry;
import team.creative.littletiles.common.ingredient.BlockIngredient;
import team.creative.littletiles.common.ingredient.IngredientUtils;
import team.creative.littletiles.common.ingredient.LittleIngredients;
import team.creative.littletiles.common.ingredient.LittleInventory;
import team.creative.littletiles.common.ingredient.NotEnoughIngredientsException;

import java.util.ArrayList;
import java.util.List;

final class LittleTilesTestSupport
{
	static final String MOD_ID = "littletiles";

	private LittleTilesTestSupport()
	{
	}

	static boolean pay(Player player, Block block, double volume)
	{
		try
		{
			return LittleAction.checkAndTake((LittleActionSource) player, new LittleInventory(player),
					ingredients(block, volume));
		}
		catch (NotEnoughIngredientsException missing)
		{
			return false;
		}
	}

	static boolean refund(Player player, Block block, double volume)
	{
		try
		{
			return LittleAction.checkAndGive((LittleActionSource) player, new LittleInventory(player),
					ingredients(block, volume));
		}
		catch (NotEnoughIngredientsException noRoom)
		{
			return false;
		}
	}

	private static LittleIngredients ingredients(Block block, double volume)
	{
		BlockIngredient blocks = new BlockIngredient();
		blocks.add(IngredientUtils.getBlockIngredient(LittleBlockRegistry.get(block), volume));
		return new LittleIngredients(blocks);
	}

	static ItemStack littleTilesBag()
	{
		return new ItemStack(LittleTilesRegistry.BAG.value());
	}

	static double looseLeftovers(Player player)
	{
		return player.getInventory().items.stream()
				.filter(stack -> stack.is(LittleTilesRegistry.BLOCK_INGREDIENT))
				.mapToDouble(LittleTilesTestSupport::volumeIn)
				.sum();
	}

	static double volumeIn(ItemStack stack)
	{
		BlockIngredient blocks = ((ILittleIngredientInventory) stack.getItem()).getInventory(stack)
				.get(BlockIngredient.class);
		return blocks.getContent().stream().mapToDouble(entry -> entry.value).sum();
	}

	static List<Item> offered(Player player, ItemStack bag)
	{
		HashMapList<String, ItemStack> collected = new HashMapList<>();
		((ILittleIngredientSupplier) bag.getItem()).collect(collected, bag, player);

		List<Item> items = new ArrayList<>();
		collected.values().forEach(stacks -> stacks.forEach(stack -> items.add(stack.getItem())));
		return items;
	}
}
