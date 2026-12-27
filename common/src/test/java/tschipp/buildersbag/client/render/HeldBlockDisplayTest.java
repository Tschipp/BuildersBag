// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.render;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeldBlockDisplayTest
{
	@Test
	@DisplayName("Random shows each block for a fixed stretch, then moves on and wraps")
	void randomCyclesOnAFixedBeat()
	{
		List<String> cycle = List.of("stone", "planks", "glass");
		int beat = HeldBlockDisplay.CYCLE_TICKS;

		assertEquals("stone", HeldBlockDisplay.pick(cycle, 0));
		assertEquals("stone", HeldBlockDisplay.pick(cycle, beat - 1), "still the first until a full beat has passed");
		assertEquals("planks", HeldBlockDisplay.pick(cycle, beat));
		assertEquals("glass", HeldBlockDisplay.pick(cycle, 3L * beat - 1));
		assertEquals("stone", HeldBlockDisplay.pick(cycle, 3L * beat), "wraps back to the first");
		assertEquals("planks", HeldBlockDisplay.pick(cycle, 1_000_000L * 3 * beat + beat),
				"a long-running world still lands in range");
	}
}
