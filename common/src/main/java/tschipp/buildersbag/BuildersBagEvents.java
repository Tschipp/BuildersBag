// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;

public class BuildersBagEvents
{
	/** Not on datapack reload: tag ingredients are empty until tags are bound. */
	public static void onServerTagsUpdated()
	{
		RecipeIndexCache.invalidateServer();
	}

	public static void onClientTagsUpdated()
	{
		RecipeIndexCache.invalidateClient();
	}

	public static void onPlaceFromHand(Player player, InteractionHand hand, BlockPos pos, Direction face)
	{
		Level level = player.level();
		// Fabric's callback runs before the spectator check.
		if (player.isCreative() || player.isSpectator())
			return;

		ItemStack held = player.getItemInHand(hand);
		if (held.getCount() != 1 || !(held.getItem() instanceof BlockItem))
			return;
		// The empty bucket replaces the held stack, so a refill would be lost with it.
		if (held.getItem() instanceof SolidBucketItem)
			return;

		if (!wouldPlace(player, level, pos, face, held))
			return;

		if (level.isClientSide())
		{
			predictRefill(player, held);
			return;
		}

		for (BagCraftingContext crafting : PlayerBags.suppliers(player))
		{
			// Exactly this stack: growing a filled shulker box would copy its contents.
			if (crafting.take(held, 1).isEmpty())
				continue;

			held.grow(1);
			correctHeldStack(player, hand);
			crafting.giveSurplusTo(player);
			return;
		}
	}

	private static void predictRefill(Player player, ItemStack held)
	{
		if (!PlayerBags.suppliers(player).isEmpty())
			held.grow(1);
	}

	/** Queued with {@code tell} instead of {@code execute}, so it's sent after vanilla has used up the block. */
	private static void correctHeldStack(Player player, InteractionHand hand)
	{
		if (!(player instanceof ServerPlayer serverPlayer))
			return;

		MinecraftServer server = serverPlayer.server;
		server.tell(new TickTask(server.getTickCount(),
				() -> serverPlayer.connection.send(heldStackPacket(serverPlayer, hand))));
	}

	/** Aimed at the inventory directly, so an open menu doesn't get in the way. */
	public static ClientboundContainerSetSlotPacket heldStackPacket(Player player, InteractionHand hand)
	{
		int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
		return new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot,
				player.getInventory().getItem(slot));
	}

	private static boolean wouldPlace(Player player, Level level, BlockPos pos, Direction face, ItemStack held)
	{
		BlockPos target = level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(face);
		return Block.byItem(held.getItem()).defaultBlockState().canSurvive(level, target)
				&& player.mayUseItemAt(pos, face, held);
	}
}
