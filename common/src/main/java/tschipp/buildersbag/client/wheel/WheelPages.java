// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.wheel;

import java.util.List;

public final class WheelPages
{
	public static final int PER_PAGE = WheelGeometry.SLICES;

	private WheelPages()
	{
	}

	public static int pageCount(int items)
	{
		return Math.ceilDiv(items, PER_PAGE);
	}

	public static <T> List<T> page(List<T> items, int page)
	{
		int from = page * PER_PAGE;
		if (page < 0 || from >= items.size())
			return List.of();
		return items.subList(from, Math.min(from + PER_PAGE, items.size()));
	}

	public static int turn(int page, int direction, int pageCount)
	{
		return pageCount == 0 ? 0 : Math.floorMod(page + Integer.signum(direction), pageCount);
	}
}
