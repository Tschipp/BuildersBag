// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import tschipp.linear.build.LineBuilder;

final class LinearTestSupport
{
	static final String MOD_ID = "linear";

	private LinearTestSupport()
	{
	}

	static int drawLine(GameTestHelper helper, ServerPlayer player, int fromX, int toX)
	{
		BlockPos from = helper.absolutePos(new BlockPos(fromX, 1, 1));
		BlockPos to = helper.absolutePos(new BlockPos(toX, 1, 1));
		return LineBuilder.build(player, from, to, InteractionHand.MAIN_HAND, Direction.UP, new Vec3(0.5, 0, 0.5));
	}
}
