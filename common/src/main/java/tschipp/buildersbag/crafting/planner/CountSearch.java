// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import java.util.function.IntPredicate;

public final class CountSearch
{
	private CountSearch()
	{
	}

	public static int largest(IntPredicate canMake, int guess, int cap)
	{
		Search search = new Search(guess, cap);
		while (!search.done())
			search.answer(canMake.test(search.question()));
		return search.works();
	}

	/** Leaves the guess in growing steps, then halves the range that's left. Can be paused between questions. */
	public static final class Search
	{
		private enum Phase
		{
			START, UP, DOWN, HALVING, DONE
		}

		private final int cap;
		private final int start;
		private Phase phase;
		private int works;
		private int fails;
		private int step = 1;

		public Search(int guess, int cap)
		{
			this.cap = Math.max(0, cap);
			this.start = Math.max(1, Math.min(guess, this.cap));
			this.works = 0;
			this.fails = this.cap + 1;
			this.phase = this.cap == 0 ? Phase.DONE : Phase.START;
		}

		public boolean done()
		{
			return phase == Phase.DONE;
		}

		public int question()
		{
			return switch (phase)
			{
				case START -> start;
				case UP -> works + step;
				case DOWN -> fails - step;
				case HALVING -> (works + fails) >>> 1;
				case DONE -> throw new IllegalStateException("the search is over");
			};
		}

		public void answer(boolean canMake)
		{
			int asked = question();

			switch (phase)
			{
				case START ->
				{
					if (canMake)
					{
						works = asked;
						phase = Phase.UP;
					}
					else
					{
						fails = asked;
						phase = Phase.DOWN;
					}
				}
				case UP ->
				{
					if (canMake)
					{
						works = asked;
						step *= 2;
					}
					else
					{
						fails = asked;
						phase = Phase.HALVING;
					}
				}
				case DOWN ->
				{
					if (canMake)
					{
						works = asked;
						phase = Phase.HALVING;
					}
					else
					{
						fails = asked;
						step *= 2;
					}
				}
				case HALVING ->
				{
					if (canMake)
						works = asked;
					else
						fails = asked;
				}
				case DONE -> throw new IllegalStateException("the search is over");
			}

			settle();
		}

		private void settle()
		{
			if (phase == Phase.UP && works + step > cap)
				phase = Phase.HALVING;
			if (phase == Phase.DOWN && fails - step <= 0)
				phase = Phase.HALVING;
			if (phase == Phase.HALVING && fails - works <= 1)
				phase = Phase.DONE;
		}

		public int works()
		{
			return works;
		}

		public int fails()
		{
			return fails;
		}
	}
}
