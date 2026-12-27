// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.SuppliedBlocks;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagSlots;
import tschipp.buildersbag.bag.SelectedBlockContainer;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.BagStateCache;
import tschipp.buildersbag.crafting.PreviewCounts;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A bag in hand passes as the mod's Randomizer Tool
 */
public final class EffortlessBuildingCompat
{
	private static final ResourceLocation RANDOMIZER_TOOL =
			ResourceLocation.fromNamespaceAndPath("effortlessbuilding", "randomizer_tool");

	private static final BagStateCache<List<Item>> HELD_BLOCKS = new BagStateCache<>(8, (bag, level) ->
			BagCraftingContext.of(bag, level).map(EffortlessBuildingCompat::blocksToBuildWith).orElse(List.of()));

	/** The server builds in one go, so there's only ever one. */
	private static volatile @Nullable Build current;

	private static @Nullable Boolean paymentWorks;

	private EffortlessBuildingCompat()
	{
	}

	public static boolean buildsWith(Player player, ItemStack bag)
	{
		return player.getMainHandItem() == bag && !player.isSecondaryUseActive() && !heldBlocks(player).isEmpty();
	}

	public static List<Item> heldBlocks(Player player)
	{
		Build build = buildOf(player);
		if (build != null)
			return build.heldBlocks;

		ItemStack held = player.getMainHandItem();
		if (!BagItem.isUsable(held))
			return List.of();
		if (player.level().isClientSide)
			return HELD_BLOCKS.get(held, player.level());
		return BagCraftingContext.of(held, player.level()).map(EffortlessBuildingCompat::blocksToBuildWith)
				.orElse(List.of());
	}

	private static List<Item> blocksToBuildWith(BagCraftingContext crafting)
	{
		List<Item> blocks = crafting.placementCandidates();
		if (blocks.isEmpty())
			blocks = List.of(SelectedBlockContainer.toStack(crafting.bag()).getItem());

		// The mod only knows the item of a block, so one with data would lose it.
		return blocks.stream().filter(block -> canBuildWith(block) && BagSlots.isPlain(crafting.toPlace(block))).toList();
	}

	/** The mod leaves out blocks that take up two spaces. The bucket of powder snow would be lost. */
	private static boolean canBuildWith(Item item)
	{
		return item instanceof BlockItem block && !(item instanceof SolidBucketItem)
				&& block.getBlock().getStateDefinition().getProperties().stream().noneMatch(property ->
				property.getValueClass() == DoubleBlockHalf.class || property.getValueClass() == BedPart.class);
	}

	public static ItemStack asRandomizerTool(Player player, ItemStack held)
	{
		return heldBlocks(player).isEmpty() ? held : new ItemStack(BuiltInRegistries.ITEM.get(RANDOMIZER_TOOL));
	}

	public static int available(Player player, Item item, int wanted, int inInventory)
	{
		ItemStack held = player.getMainHandItem();
		ItemStack block = new ItemStack(item);
		if (!heldBlocks(player).isEmpty())
			return PreviewCounts.OWN.available(held, player.level(), block, wanted);

		// A held block with data only builds with itself.
		if (held.is(item) && !BagSlots.isPlain(held))
			return inInventory;
		return inInventory + SuppliedBlocks.available(player, block, wanted - inInventory);
	}

	public static void startBuild(ServerPlayer player)
	{
		current = null;
		current = new Build(player);
	}

	public static void finishBuild(ServerPlayer player)
	{
		Build build = buildOf(player);
		current = null;
		if (build != null)
			build.finish();
	}

	private static @Nullable Build buildOf(Player player)
	{
		Build build = current;
		return build != null && build.player == player ? build : null;
	}

	public static boolean ignoresInventory(Player player)
	{
		Build build = buildOf(player);
		if (build == null)
			return false;

		build.reached.add(Hook.COUNT);
		return build.heldBag != null;
	}

	public static int supply(Player player, Item item, int needed, Class<?> inventoryHelper, Operation<Integer> network)
	{
		Build build = buildOf(player);
		if (build == null)
			return network.call(player, item, needed);
		if (!paymentWorks(inventoryHelper, build))
			return build.heldBag != null ? 0 : network.call(player, item, needed);
		return build.supply(item, needed, network);
	}

	public static boolean usedFromHeldBag(Player player, Item item, int count)
	{
		Build build = buildOf(player);
		if (build == null)
			return false;

		build.reached.add(Hook.BEFORE_USE);
		return build.heldBag != null && build.pay(item, count);
	}

	public static void used(Player player, Item item, int count, int fromInventory)
	{
		Build build = buildOf(player);
		if (build == null)
			return;

		build.reached.add(Hook.AFTER_USE);
		if (build.heldBag == null)
			build.pay(item, count - fromInventory);
	}

	/**
	 * Has the mod use up zero blocks, to see if that reaches all our hooks. If a later version changed only some of it,
	 * bags would supply blocks for free.
	 */
	private static boolean paymentWorks(Class<?> inventoryHelper, Build build)
	{
		if (paymentWorks == null)
		{
			build.reached.clear();
			try
			{
				inventoryHelper.getMethod("findTotalItemsInInventory", Player.class, Item.class)
						.invoke(null, build.player, Items.AIR);
				inventoryHelper.getMethod("consumeItems", Player.class, Item.class, int.class)
						.invoke(null, build.player, Items.AIR, 0);
				paymentWorks = build.reached.equals(EnumSet.allOf(Hook.class));
			}
			catch (ReflectiveOperationException e)
			{
				paymentWorks = false;
			}
			if (!paymentWorks)
				Constants.LOG.warn("This version of Effortless Building isn't supported; bags won't supply it with blocks");
		}
		return paymentWorks;
	}

	private enum Hook
	{
		COUNT, BEFORE_USE, AFTER_USE
	}

	private static final class Build
	{
		private final ServerPlayer player;
		private final ItemStack held;
		private final @Nullable BagCraftingContext heldBag;
		private final List<Item> heldBlocks;
		private final Map<Item, Payment> payments = new HashMap<>();
		private final Set<Hook> reached = EnumSet.noneOf(Hook.class);

		private Build(ServerPlayer player)
		{
			ItemStack inHand = player.getMainHandItem();
			BagCraftingContext bag = BagItem.isUsable(inHand)
					? BagCraftingContext.of(inHand, player.level()).orElse(null) : null;

			this.player = player;
			this.held = inHand.copyWithCount(1);
			this.heldBlocks = bag == null ? List.of() : blocksToBuildWith(bag);
			this.heldBag = heldBlocks.isEmpty() ? null : bag;
		}

		private int supply(Item item, int needed, Operation<Integer> network)
		{
			Payment payment = payments.computeIfAbsent(item, key -> new Payment());
			ItemStack block = new ItemStack(item);
			if (heldBag != null)
			{
				int count = heldBag.makeable(block, needed);
				if (count == 0 || heldBag.take(block, count).isEmpty())
					return 0;
				heldBag.giveSurplusTo(player);
				payment.taken += count;
				return count;
			}

			// With a block in hand the mod asks for more than it places, but only builds with that one. So take it once
			// it's done. Otherwise it asks for several kinds, which the bags might make from the same material.
			boolean oneKind = held.is(item);
			int supplied = oneKind ? SuppliedBlocks.available(player, block, needed)
					: SuppliedBlocks.take(player, block, needed);
			if (!oneKind)
				payment.taken += supplied;

			if (supplied >= needed)
				return supplied;
			int fromNetwork = network.call(player, item, needed - supplied);
			payment.fromNetwork += fromNetwork;
			return supplied + fromNetwork;
		}

		private boolean pay(Item item, int count)
		{
			Payment payment = payments.get(item);
			if (payment == null)
				return false;

			// The network has already paid, and the mod doesn't give anything back to it.
			int fromBags = Math.max(0, count - payment.fromNetwork);
			if (fromBags > payment.taken && heldBag == null)
				payment.taken += SuppliedBlocks.take(player, new ItemStack(item), fromBags - payment.taken);
			payment.taken = Math.max(0, payment.taken - fromBags);
			return true;
		}

		private void finish()
		{
			payments.forEach((item, payment) ->
			{
				if (payment.taken > 0)
					giveBack(new ItemStack(item, payment.taken));
			});

			// The empty bucket of powder snow would be in the way.
			if (heldBag == null && player.getMainHandItem().isEmpty() && !(held.getItem() instanceof SolidBucketItem)
					&& SuppliedBlocks.take(player, held, 1) == 1)
				player.setItemInHand(InteractionHand.MAIN_HAND, held);
		}

		private void giveBack(ItemStack blocks)
		{
			if (heldBag == null)
			{
				SuppliedBlocks.giveBack(player, blocks);
				return;
			}
			// Not the same context, in case placing changed the bag.
			BagCraftingContext.of(heldBag.bag(), player.level()).ifPresent(bag ->
			{
				bag.giveBack(blocks);
				bag.giveSurplusTo(player);
			});
		}
	}

	private static final class Payment
	{
		private int taken;
		private int fromNetwork;
	}

	public static final class Restoring
	{
		private final Set<Item> notInBags = new HashSet<>();
		private boolean paid;

		public boolean pay(Player player, Item item)
		{
			paid = player instanceof ServerPlayer serverPlayer && !notInBags.contains(item)
					&& SuppliedBlocks.take(serverPlayer, new ItemStack(item), 1) == 1;
			if (!paid)
				notInBags.add(item);
			return paid;
		}

		public boolean isPaid()
		{
			boolean wasPaid = paid;
			paid = false;
			return wasPaid;
		}
	}
}
