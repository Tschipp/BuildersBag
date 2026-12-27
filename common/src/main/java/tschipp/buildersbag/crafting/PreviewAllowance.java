// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting;

import tschipp.buildersbag.Constants;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** The time per frame that all previews share for counting. */
public final class PreviewAllowance
{
	/** Nothing tells us when a frame starts, so the clock does. */
	static final long FRAME_NANOS = TimeUnit.MILLISECONDS.toNanos(16);

	static final PreviewAllowance SHARED = new PreviewAllowance(System::nanoTime,
			() -> TimeUnit.MILLISECONDS.toNanos(Constants.CLIENT_CONFIG.performance.builderToolPreviewBudgetMs));

	private final LongSupplier clock;
	private final LongSupplier perFrame;
	private long frameStart = Long.MIN_VALUE;
	private long spent;

	PreviewAllowance(LongSupplier clock, LongSupplier perFrame)
	{
		this.clock = clock;
		this.perFrame = perFrame;
	}

	@FunctionalInterface
	interface Question
	{
		boolean ask(long timeBudgetNanos);
	}

	enum Answer
	{
		YES, NO,
		NOT_NOW
	}

	Answer ask(Question question)
	{
		long left = left();
		if (left <= 0)
			return Answer.NOT_NOW;

		long start = clock.getAsLong();
		boolean yes = question.ask(left);
		long took = clock.getAsLong() - start;
		spent += took;

		// Running out of time isn't a no, so ask again next frame. Unless even the full allowance wasn't enough.
		if (!yes && took >= left && left < perFrame.getAsLong())
			return Answer.NOT_NOW;
		return yes ? Answer.YES : Answer.NO;
	}

	private long left()
	{
		long now = clock.getAsLong();
		if (frameStart == Long.MIN_VALUE || now - frameStart >= FRAME_NANOS)
			startFrame(now);
		return perFrame.getAsLong() - spent;
	}

	private void startFrame(long now)
	{
		frameStart = now;
		spent = 0;
	}

	public static void renew()
	{
		SHARED.frameStart = Long.MIN_VALUE;
	}
}
