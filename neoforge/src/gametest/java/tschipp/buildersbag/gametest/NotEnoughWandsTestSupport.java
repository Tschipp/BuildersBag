// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import romelo333.notenoughwands.modules.buildingwands.BuildingWandsModule;
import romelo333.notenoughwands.modules.buildingwands.data.SwappingWandData;

final class NotEnoughWandsTestSupport
{
	static final String MOD_ID = "notenoughwands";

	private NotEnoughWandsTestSupport()
	{
	}

	static ItemStack buildingWand()
	{
		return charged(new ItemStack(BuildingWandsModule.BUILDING_WAND.get()));
	}

	static ItemStack swappingWand(GameTestHelper helper, BlockState replacement)
	{
		ItemStack wand = new ItemStack(BuildingWandsModule.SWAPPING_WAND.get());
		wand.set(BuildingWandsModule.SWAPPINGWAND_DATA, new SwappingWandData(SwappingWandData.Mode.MODE_3X3, replacement,
				false, replacement.getDestroySpeed(helper.getLevel(), BlockPos.ZERO)));
		return charged(wand);
	}

	private static ItemStack charged(ItemStack wand)
	{
		IEnergyStorage energy = wand.getCapability(Capabilities.EnergyStorage.ITEM);
		for (int received = 1; energy != null && received > 0; )
			received = energy.receiveEnergy(Integer.MAX_VALUE, false);
		return wand;
	}

	static void use(GameTestHelper helper, ServerPlayer player, BlockPos on)
	{
		BlockPos pos = helper.absolutePos(on);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
	}
}
