// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.crafting.planner;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tschipp.buildersbag.api.MaterialSource;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.crafting.index.TestGraph;
import tschipp.buildersbag.crafting.planner.ProvidedMaterials.Draw;
import tschipp.buildersbag.crafting.planner.ProvidedMaterials.Offer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tschipp.buildersbag.crafting.index.TestGraph.allModulesEnabled;
import static tschipp.buildersbag.crafting.index.TestGraph.any;
import static tschipp.buildersbag.crafting.index.TestGraph.maxDepth;
import static tschipp.buildersbag.crafting.index.TestGraph.priorities;

class ProvidedMaterialsTest
{
	private static final int LOG = 0;
	private static final int OTHER_LOG = 1;
	private static final int PLANKS = 2;
	private static final int STONE = 3;
	private static final int BRICKS = 4;
	private static final int MISSING = 5;
	private static final int ITEMS = 6;

	private static final int FIRST = 3;
	private static final int SECOND = 7;

	private static final RecipeIndex NOTHING = new TestGraph(ITEMS).build();

	@Test
	@DisplayName("what the bag holds goes first, then the sources in their order")
	void heldBlocksGoFirst()
	{
		List<ProvidedMaterials> sources = List.of(free(FIRST, new Offer(STONE, 4, 0)), free(SECOND, new Offer(STONE, 4, 0)));

		VirtualInventory inventory = with(sources, STONE, 3);
		assertTrue(plans(NOTHING, sources, inventory, STONE, 2));
		assertEquals(1, inventory.count(STONE));
		assertEquals(List.of(), inventory.draws(), "the bag had enough itself");

		inventory = with(sources, STONE, 3);
		assertTrue(plans(NOTHING, sources, inventory, STONE, 9));
		assertEquals(0, inventory.count(STONE));
		assertEquals(List.of(new Draw(FIRST, STONE, 4), new Draw(SECOND, STONE, 2)), inventory.draws());

		assertFalse(plans(NOTHING, sources, with(sources, STONE, 3), STONE, 12), "there are only eleven");
	}

	@Test
	@DisplayName("all a source makes shares its budget, also with what it makes for free")
	void theBudgetIsShared()
	{
		RecipeIndex index = new TestGraph(ITEMS).recipe(BRICKS, 1, any(LOG), any(STONE), any(PLANKS)).build();
		List<ProvidedMaterials> sources = List.of(new ProvidedMaterials(FIRST, 10, List.of(
				new Offer(LOG, MaterialSource.UNLIMITED, 3), new Offer(STONE, MaterialSource.UNLIMITED, 2),
				new Offer(PLANKS, MaterialSource.UNLIMITED, 0))));

		VirtualInventory inventory = with(sources);
		assertTrue(plans(index, sources, inventory, BRICKS, 2), "two cost all of the 10");
		assertEquals(List.of(new Draw(FIRST, LOG, 2), new Draw(FIRST, STONE, 2), new Draw(FIRST, PLANKS, 2)),
				inventory.draws());
		assertFalse(inventory.isProvided(STONE), "nothing left to pay with");
		assertTrue(inventory.isProvided(PLANKS), "costs none");

		assertFalse(plans(index, sources, with(sources), BRICKS, 3), "it can make three of either, but not of both");
	}

	@Test
	@DisplayName("a dead end gives everything back to the source")
	void deadEndsAreUndone()
	{
		// The preferred way uses up the source before it finds out that something is missing.
		RecipeIndex index = new TestGraph(ITEMS)
				.recipe(TestGraph.MODULE_ALT, BRICKS, 1, any(LOG), any(MISSING))
				.recipe(BRICKS, 1, any(LOG), any(LOG))
				.build();
		List<ProvidedMaterials> sources = List.of(new ProvidedMaterials(FIRST, 10, List.of(new Offer(LOG, 2, 5))));

		VirtualInventory inventory = with(sources);
		assertTrue(planner(index, sources, inventory, TestGraph.MODULE_ALT).plan(inventory, BRICKS, 1).isPresent());
		assertEquals(List.of(new Draw(FIRST, LOG, 2)), inventory.draws());

		inventory = with(sources);
		assertFalse(plans(index, sources, inventory, BRICKS, 2));
		assertEquals(List.of(), inventory.draws(), "nothing was made, so nothing is paid");
		assertEquals(2, inventory.take(LOG, 5), "and it's all still there");
	}

	@Test
	@DisplayName("ingredients can be mixed from the bag, several sources and crafting")
	void mixedIngredients()
	{
		RecipeIndex index = new TestGraph(ITEMS).recipe(PLANKS, 4, any(LOG, OTHER_LOG)).build();
		List<ProvidedMaterials> sources = List.of(free(FIRST, new Offer(LOG, 2, 0), new Offer(PLANKS, 1, 0)),
				free(SECOND, new Offer(OTHER_LOG, 2, 0)));

		VirtualInventory inventory = with(sources, OTHER_LOG, 1);
		assertTrue(plans(index, sources, inventory, PLANKS, 21), "five logs and one that's already made");
		assertEquals(0, inventory.count(OTHER_LOG));
		assertEquals(List.of(new Draw(FIRST, LOG, 2), new Draw(FIRST, PLANKS, 1), new Draw(SECOND, OTHER_LOG, 2)),
				inventory.draws());

		inventory = with(sources, OTHER_LOG, 1);
		assertTrue(plans(index, sources, inventory, PLANKS, 5));
		assertEquals(List.of(new Draw(FIRST, PLANKS, 1)), inventory.draws(), "the log in the bag goes first");
	}

	@Test
	@DisplayName("a group conversion uses siblings from every source, held ones first")
	void siblingsFromSources()
	{
		RecipeIndex index = new TestGraph(ITEMS).group(STONE, LOG, OTHER_LOG, PLANKS).build();
		List<ProvidedMaterials> sources = List.of(
				new ProvidedMaterials(FIRST, 2, List.of(new Offer(LOG, 9, 1), new Offer(OTHER_LOG, 9, 1))),
				free(SECOND, new Offer(PLANKS, 3, 0)));

		VirtualInventory inventory = with(sources, OTHER_LOG, 4);
		assertTrue(plans(index, sources, inventory, STONE, 9), "4 held, 2 from the first, 3 from the second");
		assertEquals(0, inventory.count(OTHER_LOG));
		assertEquals(5, inventory.draws().stream().mapToInt(Draw::count).sum());

		inventory = with(sources, OTHER_LOG, 4);
		assertTrue(plans(index, sources, inventory, STONE, 4));
		assertEquals(List.of(), inventory.draws());

		assertFalse(plans(index, sources, with(sources, OTHER_LOG, 4), STONE, 10));
	}

	@Test
	@DisplayName("a source without an end can be asked for any amount")
	void endlessSources()
	{
		RecipeIndex index = new TestGraph(ITEMS).recipe(BRICKS, 1, any(STONE), any(STONE), any(STONE)).build();
		List<ProvidedMaterials> sources = List.of(free(FIRST, new Offer(STONE, MaterialSource.UNLIMITED, 0)));

		VirtualInventory inventory = with(sources, STONE, 64);
		assertTrue(plans(index, sources, inventory, STONE, Integer.MAX_VALUE));
		assertEquals(List.of(new Draw(FIRST, STONE, Integer.MAX_VALUE - 64)), inventory.draws());

		inventory = with(sources, STONE, 64);
		assertTrue(plans(index, sources, inventory, BRICKS, 4096));
		assertEquals(List.of(new Draw(FIRST, STONE, 3 * 4096 - 64)), inventory.draws());

		assertFalse(plans(index, sources, with(sources), BRICKS, Integer.MAX_VALUE), "the amounts would overflow");
	}

	private static ProvidedMaterials free(int slot, Offer... offers)
	{
		return new ProvidedMaterials(slot, MaterialSource.UNLIMITED, List.of(offers));
	}

	private static VirtualInventory with(List<ProvidedMaterials> sources)
	{
		VirtualInventory inventory = new VirtualInventory();
		sources.forEach(inventory::addSource);
		return inventory;
	}

	private static VirtualInventory with(List<ProvidedMaterials> sources, int held, int count)
	{
		VirtualInventory inventory = with(sources);
		inventory.seed(held, count);
		return inventory;
	}

	private static boolean plans(RecipeIndex index, List<ProvidedMaterials> sources, VirtualInventory inventory, int itemId,
			int count)
	{
		return planner(index, sources, inventory, -1).plan(inventory, itemId, count).isPresent();
	}

	private static CraftingPlanner planner(RecipeIndex index, List<ProvidedMaterials> sources, VirtualInventory inventory,
			int preferredModule)
	{
		IntArrayList seeds = new IntArrayList(inventory.counts().keySet());
		for (ProvidedMaterials source : sources)
			for (Offer offer : source.offers())
				seeds.add(offer.itemId());

		AvailabilitySolver.Result reach = AvailabilitySolver.solve(index, seeds, allModulesEnabled(), maxDepth(8));
		return new CraftingPlanner(index, reach, allModulesEnabled(), maxDepth(8), priorities(preferredModule), 10_000,
				Long.MAX_VALUE);
	}
}
