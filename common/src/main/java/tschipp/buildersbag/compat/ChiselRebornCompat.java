// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import com.periut.chisel.block.ChiselGroupLookup;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class ChiselRebornCompat
{
	public static final String MOD_ID = "chisel";

	private ChiselRebornCompat()
	{
	}

	public static List<List<Item>> groups()
	{
		List<List<Item>> groups = new ArrayList<>();

		Iterator<String> names = ChiselGroupLookup.getGroupNameIterator();
		while (names.hasNext())
			groups.add(ChiselGroupLookup.getBlocksInGroup(names.next()));

		return groups;
	}
}
