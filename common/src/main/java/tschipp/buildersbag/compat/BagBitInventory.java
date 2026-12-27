// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.chiseling.eligibility.IEligibilityManager;
import mod.chiselsandbits.api.config.IServerConfiguration;
import mod.chiselsandbits.api.inventory.bit.IBitInventory;
import mod.chiselsandbits.api.inventory.bit.IBitInventoryItem;
import mod.chiselsandbits.api.inventory.bit.IBitInventoryItemStack;
import mod.chiselsandbits.api.item.bit.IBitItem;
import mod.chiselsandbits.api.item.bit.IBitItemManager;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.registry.ModBagModuleTypes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/** The player's bits, plus those their bags can make by breaking whole blocks. */
public final class BagBitInventory implements IBitInventory
{
	public static final String MOD_ID = "chiselsandbits";

	private static final Map<Map<BlockInformation, Integer>, Optional<List<ItemStack>>> CLIENT_TRIALS = new HashMap<>();
	private static int clientTick;

	private final Player player;
	private final IBitInventory own;

	private final Map<BlockInformation, Integer> promised = new HashMap<>();
	private @Nullable List<ItemStack> remaining;

	private BagBitInventory(Player player, IBitInventory own)
	{
		this.player = player;
		this.own = own;
	}

	public static IBitInventory of(Player player, IBitInventory own)
	{
		return player.isCreative() ? own : new BagBitInventory(player, own);
	}

	/**
	 * A pattern asks about each of its materials, then takes them all. So whatever was promised before counts as gone.
	 */
	@Override
	public boolean canExtract(BlockInformation material, int count)
	{
		return canBreak(material, blocksFor(material, count));
	}

	/** Only the player's own. Bit storages ask this to take every last bit, which shouldn't empty the bags too. */
	@Override
	public int getMaxExtractAmount(BlockInformation material)
	{
		return own.getMaxExtractAmount(material);
	}

	@Override
	public void extract(BlockInformation material, int count) throws IllegalArgumentException
	{
		int blocks = blocksToBreak(material, count);
		if (blocks == 0)
		{
			own.extract(material, count);   // throws if there aren't enough
			return;
		}

		promised.remove(material);
		// The server syncs what it changes, but nothing would correct a wrong guess made here.
		if (player.level().isClientSide())
			return;

		int broken = breakBlocks(PlayerBags.all(player), material, blocks,
				crafting -> crafting.giveSurplusTo(player));
		int fresh = broken * StateEntrySize.current().getBitsPerBlock();
		int used = Math.min(count, fresh);

		// They have the rest, unless a chisel with Unbreaking broke sooner than it did on the copies.
		int rest = Math.min(count - used, own.getMaxExtractAmount(material));
		if (rest > 0)
			own.extract(material, rest);

		putAway(material, fresh - used);
	}

	private int blocksToBreak(BlockInformation material, int count)
	{
		// Chisels & Bits places what the player holds, so keep the hand from running empty.
		int keepingOne = blocksFor(material, count + 1);
		if (isPlacingFromHand(material) && canBreak(material, keepingOne))
			return keepingOne;

		int needed = blocksFor(material, count);
		return canBreak(material, needed) ? needed : 0;
	}

	/** Patterns with several materials don't count, they might still need the block. */
	private boolean isPlacingFromHand(BlockInformation material)
	{
		return promised.keySet().equals(Set.of(material))
				&& (isBit(player.getMainHandItem(), material) || isBit(player.getOffhandItem(), material));
	}

	private int blocksFor(BlockInformation material, int count)
	{
		int missing = Math.max(0, count - own.getMaxExtractAmount(material));
		return Mth.positiveCeilDiv(missing, StateEntrySize.current().getBitsPerBlock());
	}

	/** If they can, the blocks are promised too. */
	private boolean canBreak(BlockInformation material, int blocks)
	{
		int more = blocks - promised.getOrDefault(material, 0);
		if (more > 0)
		{
			Optional<List<ItemStack>> without = player.level().isClientSide()
					? tryOncePerTick(material, more) : tryToBreak(material, more);
			if (without.isEmpty())
				return false;

			remaining = without.get();
		}

		promised.merge(material, blocks, Math::max);
		return true;
	}

	private Optional<List<ItemStack>> tryOncePerTick(BlockInformation material, int blocks)
	{
		if (clientTick != player.tickCount)
		{
			CLIENT_TRIALS.clear();
			clientTick = player.tickCount;
		}

		Map<BlockInformation, Integer> needed = new HashMap<>(promised);
		needed.merge(material, blocks, Integer::sum);
		return CLIENT_TRIALS.computeIfAbsent(needed, key -> tryToBreak(material, blocks));
	}

	private Optional<List<ItemStack>> tryToBreak(BlockInformation material, int blocks)
	{
		List<ItemStack> bags = remaining == null ? PlayerBags.all(player) : remaining;
		List<ItemStack> copies = bags.stream().map(ItemStack::copy).toList();
		return breakBlocks(copies, material, blocks, Consumers.nop()) == blocks ? Optional.of(copies) : Optional.empty();
	}

	private int breakBlocks(List<ItemStack> bags, BlockInformation material, int most,
			Consumer<BagCraftingContext> afterwards)
	{
		ItemStack block = new ItemStack(material.blockState().getBlock());
		// No fluids, and no blocks that take more than an item to make.
		if (block.isEmpty() || material.variant().isPresent() || !IEligibilityManager.getInstance().canBeChiseled(block))
			return 0;

		int itemId = RecipeIndex.itemId(block.getItem());
		int broken = 0;

		for (ItemStack bag : bags)
		{
			BagCraftingContext crafting = BagCraftingContext.of(bag, player.level(),
					ModBagModuleTypes.CHISELS_AND_BITS.get()).orElse(null);
			int taken = crafting == null ? 0 : crafting.takeUpTo(itemId, most - broken);
			if (taken == 0)
				continue;

			crafting.pay(ModBagModuleTypes.CHISELS_AND_BITS.get(), taken);
			afterwards.accept(crafting);
			broken += taken;
		}

		return broken;
	}

	private void putAway(BlockInformation material, int count)
	{
		Inventory inventory = player.getInventory();
		int left = count;

		for (int slot = 0; slot < inventory.getContainerSize(); slot++)
		{
			ItemStack stack = inventory.getItem(slot);
			if (!isBit(stack, material))
				continue;

			int added = Math.clamp(stack.getMaxStackSize() - stack.getCount(), 0, left);
			stack.grow(added);
			left -= added;
		}

		for (int slot = 0; slot < inventory.getContainerSize(); slot++)
		{
			ItemStack stack = inventory.getItem(slot);
			if (!(stack.getItem() instanceof IBitInventoryItem item))
				continue;

			IBitInventoryItemStack bitBag = item.create(stack);
			int added = Math.min(left, bitBag.getMaxInsertAmount(material));
			if (added <= 0)
				continue;

			bitBag.insert(material, added);
			inventory.setItem(slot, bitBag.toItemStack());
			left -= added;
		}

		if (!IServerConfiguration.getInstance().getDeleteExcessBits().get())
			drop(material, left);
	}

	private void drop(BlockInformation material, int count)
	{
		ItemStack bits = IBitItemManager.getInstance().create(material);
		for (int left = count; left > 0; left -= bits.getMaxStackSize())
			player.drop(bits.copyWithCount(Math.min(left, bits.getMaxStackSize())), false);
	}

	private static boolean isBit(ItemStack stack, BlockInformation material)
	{
		return stack.getItem() instanceof IBitItem bit && bit.getBlockInformation(stack).equals(material);
	}

	@Override
	public boolean canInsert(BlockInformation material, int count)
	{
		return own.canInsert(material, count);
	}

	@Override
	public int getMaxInsertAmount(BlockInformation material)
	{
		return own.getMaxInsertAmount(material);
	}

	@Override
	public void insert(BlockInformation material, int count) throws IllegalArgumentException
	{
		own.insert(material, count);
	}

	@Override
	public boolean isEmpty()
	{
		return own.isEmpty();
	}

	@Override
	public Map<BlockInformation, Integer> getContainedStates()
	{
		return own.getContainedStates();
	}
}
