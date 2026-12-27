// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CountSearchTest
{
	private static final int CAP = 4096;

	@Test
	@DisplayName("finds exactly how many can be made, whatever the guess, and never more than the cap")
	void findsTheExactCount()
	{
		for (int makeable : new int[] { 0, 1, 2, 7, 64, 100, 4095, 4096, 10_000 })
			for (int guess : new int[] { 0, 1, makeable - 1, makeable, makeable + 1, 37, CAP, CAP * 2 })
				assertEquals(Math.min(makeable, CAP), CountSearch.largest(upTo(makeable), guess, CAP),
						makeable + " makeable, guessing " + guess);
	}

	@Test
	@DisplayName("an unchanged count, or one a single placed block lowered, costs two plans")
	void aGoodGuessIsCheap()
	{
		Counting unchanged = new Counting(upTo(50));
		CountSearch.largest(unchanged, 50, CAP);
		assertEquals(2, unchanged.questions);

		Counting oneLess = new Counting(upTo(49));
		CountSearch.largest(oneLess, 50, CAP);
		assertEquals(2, oneLess.questions);

		Counting noGuess = new Counting(upTo(3000));
		CountSearch.largest(noGuess, 1, CAP);
		assertTrue(noGuess.questions <= 26,
				"from nothing to 3000 should take a couple of dozen plans, took " + noGuess.questions);
	}

	@Test
	@DisplayName("never asks about zero, which always works, or about anything past the cap")
	void staysInRange()
	{
		CountSearch.largest(count ->
		{
			assertTrue(count >= 1 && count <= CAP, "asked about " + count);
			return true;
		}, CAP * 2, CAP);
	}

	private static IntPredicate upTo(int makeable)
	{
		return count -> count <= makeable;
	}

	private static final class Counting implements IntPredicate
	{
		private final IntPredicate inner;
		private int questions;

		private Counting(IntPredicate inner)
		{
			this.inner = inner;
		}

		@Override
		public boolean test(int count)
		{
			questions++;
			return inner.test(count);
		}
	}
}
