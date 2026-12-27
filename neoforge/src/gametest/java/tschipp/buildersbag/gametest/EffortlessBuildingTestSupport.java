// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import neoforge.nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import neoforge.nl.requios.effortlessbuilding.buildmode.BuildSettings;
import neoforge.nl.requios.effortlessbuilding.buildmode.ModeOptions;
import neoforge.nl.requios.effortlessbuilding.item.RandomizerToolData;
import neoforge.nl.requios.effortlessbuilding.network.PacketHandler;
import neoforge.nl.requios.effortlessbuilding.network.PlaceBuildModePacket;
import neoforge.nl.requios.effortlessbuilding.utilities.InventoryHelper;
import neoforge.nl.requios.effortlessbuilding.utilities.ItemUsageTracker;
import neoforge.nl.requios.effortlessbuilding.utilities.UndoManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

final class EffortlessBuildingTestSupport
{
	static final String MOD_ID = "effortlessbuilding";

	private EffortlessBuildingTestSupport()
	{
	}

	static void buildFloor(GameTestHelper helper, ServerPlayer player, BlockPos from, BlockPos to)
	{
		BlockPos first = helper.absolutePos(from);
		PacketHandler.handlePlaceBuildMode(new PlaceBuildModePacket(BuildModeEnum.FLOOR, first, helper.absolutePos(to),
				null, Direction.UP, Vec3.atBottomCenterOf(first), ModeOptions.ActionEnum.FULL,
				ModeOptions.ActionEnum.CUBE_FULL, ModeOptions.ActionEnum.SHORT_EDGE,
				ModeOptions.ActionEnum.CIRCLE_START_CORNER, BuildSettings.ReplaceMode.ONLY_AIR, true), player);
	}

	static ItemStack randomizerTool(Item... blocks)
	{
		ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.get(
				ResourceLocation.fromNamespaceAndPath(MOD_ID, "randomizer_tool")));
		RandomizerToolData.setConfiguration(tool, Arrays.asList(blocks), Collections.nCopies(blocks.length, 1));
		return tool;
	}

	static void recordBroken(GameTestHelper helper, ServerPlayer player, BlockPos pos, Block block)
	{
		UndoManager.recordOperation(player, helper.getLevel().dimension(), Map.of(helper.absolutePos(pos),
				new UndoManager.BlockChange(block.defaultBlockState(), Blocks.AIR.defaultBlockState())));
	}

	static void undo(ServerPlayer player)
	{
		UndoManager.undo(player);
	}

	static void redo(ServerPlayer player)
	{
		UndoManager.redo(player);
	}

	static int supply(ServerPlayer player, Item item, int needed)
	{
		return InventoryHelper.supplementFromNetwork(player, item, needed);
	}

	static void use(ServerPlayer player, Item item, int count)
	{
		InventoryHelper.consumeItems(player, item, count);
	}

	static int missing(Player player, Item item, List<BlockPos> positions)
	{
		ItemUsageTracker tracker = new ItemUsageTracker();
		tracker.compute(player, positions, item, false);
		return tracker.getMissingCount(item);
	}
}
