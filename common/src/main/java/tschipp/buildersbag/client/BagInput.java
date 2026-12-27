// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.networking.serverbound.ServerboundModifyPalettePacket;
import tschipp.buildersbag.networking.serverbound.ServerboundSelectBlockPacket;
import tschipp.buildersbag.platform.Platform;
import tschipp.buildersbag.registry.ModContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BagInput
{
	private BagInput()
	{
	}

	public static boolean onPickBlock(Minecraft minecraft)
	{
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null)
			return false;

		ItemStack bag = PlayerBags.held(player);
		if (bag.isEmpty())
			return false;

		if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
			return false;

		BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
		ItemStack picked = state.getBlock().getCloneItemStack(minecraft.level, hit.getBlockPos(), state);

		// Vanilla would swap the bag out of the main hand.
		if (!(picked.getItem() instanceof BlockItem))
			return bag == player.getMainHandItem();

		Platform.INSTANCE.sendPacketToServer(new ServerboundSelectBlockPacket(Optional.of(picked.getItemHolder())));
		playPickSound(player, 0.5F, 0.1F);
		return true;
	}

	public static boolean onScroll(Minecraft minecraft, double delta)
	{
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.screen != null || delta == 0 || !player.isShiftKeyDown())
			return false;

		ItemStack bag = player.getMainHandItem();
		if (!BagItem.isUsable(bag))
			return false;

		List<Holder<Item>> palette = new ArrayList<>(BagPalette.get(bag));
		if (palette.size() < 2)
			return false;

		Holder<Item> current = bag.get(ModContent.SELECTED_BLOCK.get());
		int from = current == null ? -1 : BagPalette.indexOf(palette, current.value());
		if (current != null && from < 0)
		{
			Platform.INSTANCE.sendPacketToServer(new ServerboundModifyPalettePacket(current, true));
			BagPalette.modify(bag, current, true);
			palette.add(current);
			from = palette.size() - 1;
		}

		Holder<Item> next = palette.get(BagPalette.step(palette.size(), from, delta > 0 ? 1 : -1));
		Platform.INSTANCE.sendPacketToServer(new ServerboundSelectBlockPacket(Optional.of(next)));
		bag.set(ModContent.SELECTED_BLOCK.get(), next);

		playPickSound(player, 0.3F, 0.1F);
		return true;
	}

	public static void playPickSound(Player player, float volume, float pitch)
	{
		if (Constants.CLIENT_CONFIG.sounds.playPickBlockSounds)
			player.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), volume, pitch);
	}
}
