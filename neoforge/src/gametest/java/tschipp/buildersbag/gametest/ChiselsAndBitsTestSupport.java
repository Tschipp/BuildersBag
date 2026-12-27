// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.config.IServerConfiguration;
import mod.chiselsandbits.api.inventory.bit.IBitInventory;
import mod.chiselsandbits.api.inventory.management.IBitInventoryManager;
import mod.chiselsandbits.api.item.bit.IBitItem;
import mod.chiselsandbits.api.item.bit.IBitItemManager;
import mod.chiselsandbits.api.item.click.ClickProcessingState;
import mod.chiselsandbits.api.item.click.IRightClickControllingItem;
import mod.chiselsandbits.api.multistate.accessor.IStateEntryInfo;
import mod.chiselsandbits.api.multistate.mutator.IMutatorFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Optional;

final class ChiselsAndBitsTestSupport
{
	static final String MOD_ID = "chiselsandbits";
	static final int BITS_PER_BLOCK = 4096;

	private ChiselsAndBitsTestSupport()
	{
	}

	static ItemStack bits(Block block, int count)
	{
		return IBitItemManager.getInstance().create(material(block), count);
	}

	static ItemStack chisel()
	{
		return item("chisel_iron");
	}

	static ItemStack bitBag()
	{
		return item("bit_bag");
	}

	private static ItemStack item(String path)
	{
		return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MOD_ID, path))
				.orElseThrow());
	}

	private static BlockInformation material(Block block)
	{
		return new BlockInformation(block.defaultBlockState(), Optional.empty());
	}

	private static IBitInventory bitsOf(Player player)
	{
		return IBitInventoryManager.getInstance().create(player);
	}

	static boolean pay(Player player, int count, Block... blocks)
	{
		IBitInventory bits = bitsOf(player);
		List<BlockInformation> materials = List.of(blocks).stream().map(ChiselsAndBitsTestSupport::material).toList();

		if (!materials.stream().allMatch(material -> bits.canExtract(material, count)))
			return false;

		materials.forEach(material -> bits.extract(material, count));
		return true;
	}

	static ModConfigSpec.BooleanValue deleteExcessBits()
	{
		return (ModConfigSpec.BooleanValue) IServerConfiguration.getInstance().getDeleteExcessBits();
	}

	static int mostToPutAway(Player player, Block block)
	{
		return bitsOf(player).getMaxExtractAmount(material(block));
	}

	static int looseBits(Player player, Block block)
	{
		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
		{
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.getItem() instanceof IBitItem bit && bit.getBlockInformation(stack).equals(material(block)))
				count += stack.getCount();
		}
		return count;
	}

	static int bitsIn(ItemStack bitBag, Block block)
	{
		return IBitInventoryManager.getInstance().create(bitBag).getMaxExtractAmount(material(block));
	}

	static ClickProcessingState rightClick(Player player)
	{
		IRightClickControllingItem bits = (IRightClickControllingItem) player.getMainHandItem().getItem();
		// Chisels & Bits looks for the target itself, these two go unused.
		return bits.handleRightClickProcessing(player, InteractionHand.MAIN_HAND, BlockPos.ZERO, Direction.UP,
				ClickProcessingState.DEFAULT);
	}

	static long placedBits(Level level, BlockPos pos, Block block)
	{
		return IMutatorFactory.getInstance().in(level, pos).stream()
				.map(IStateEntryInfo::getBlockInformation)
				.filter(material(block)::equals)
				.count();
	}
}
