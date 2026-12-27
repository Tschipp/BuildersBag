// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tschipp.buildersbag.crafting.PreviewCounts.Count;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewCountsTest
{
	private static final int PLANKS = 7;
	private static final int SLABS = 8;
	private static final long PER_FRAME = 4_000;

	private final Int2IntMap lastCounts = new Int2IntOpenHashMap();
	private long now;
	private final PreviewAllowance allowance = new PreviewAllowance(() -> now, () -> PER_FRAME);

	@Test
	@DisplayName("a quick count is done in the first frame, and remembered for the next guess")
	void aQuickCountIsDoneAtOnce()
	{
		Count count = count(PLANKS, 300, 1);
		count.count();
		assertEquals(300, count.guess());
		assertEquals(300, count(PLANKS, 5, 1).guess(), "the last count is shown until there's a new one");
	}

	@Test
	@DisplayName("a slow count takes several frames, never more than the allowance in any, and gets there")
	void aSlowCountIsSpreadOut()
	{
		Count count = count(PLANKS, 300, 1_500);
		int frames = 0;

		while (count.guess() != 300 && frames < 50)
		{
			long before = now;
			count.count();
			count.count();
			assertTrue(now - before <= PER_FRAME, "spent " + (now - before) + " in one frame");
			assertTrue(count.guess() <= 300, "guessed " + count.guess() + ", more than there are");
			nextFrame();
			frames++;
		}

		assertEquals(300, count.guess());
		assertTrue(frames > 1, "it should have taken more than a frame");
	}

	@Test
	@DisplayName("counts share the allowance of a frame")
	void countsShareTheAllowance()
	{
		count(PLANKS, 300, 2_000).count();
		long spent = now;

		Count other = count(SLABS, 10, 100);
		other.count();
		assertEquals(spent, now, "nothing was left for the second count");
		assertEquals(0, other.guess());

		nextFrame();
		other.count();
		assertEquals(10, other.guess());
	}

	@Test
	@DisplayName("a question that gets only the rest of a frame is asked again, one too slow for a whole frame is a no")
	void runningOutOfTimeIsNotANo()
	{
		allowance.ask(timeBudget ->
		{
			now += 3_000;
			return true;
		});

		Count count = count(PLANKS, 1, 2_000);
		count.count();
		assertEquals(0, count.guess());
		nextFrame();
		count.count();
		assertEquals(1, count.guess(), "it fits in a frame of its own");

		Count tooSlow = count(SLABS, 1, PER_FRAME + 1);
		nextFrame();
		tooSlow.count();
		assertEquals(0, tooSlow.guess());
		long given = now;
		nextFrame();
		tooSlow.count();
		assertEquals(given + PreviewAllowance.FRAME_NANOS, now, "it shouldn't be asked again");
	}

	private Count count(int itemId, int makeable, long nanos)
	{
		return new Count(itemId, lastCounts, (asked, timeBudget) ->
		{
			now += Math.min(nanos, timeBudget);
			return nanos <= timeBudget && asked <= makeable;
		}, allowance);
	}

	private void nextFrame()
	{
		now += PreviewAllowance.FRAME_NANOS;
	}
}
