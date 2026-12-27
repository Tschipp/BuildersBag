// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.furnace.FurnaceAddon;
import tschipp.buildersbag.furnace.FurnaceModule;
import tschipp.buildersbag.furnace.FurnaceModule.Heat;
import tschipp.buildersbag.menu.BagMenu;
import tschipp.buildersbag.registry.ModContent;

import java.util.List;
import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;
import static tschipp.buildersbag.gametest.TestSupport.open;
import static tschipp.buildersbag.gametest.TestSupport.shiftClick;

/** A recipe costs 400 points, coal has 1600. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class FurnaceModuleGameTest
{

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void oneCoalSmeltsFour(GameTestHelper helper)
	{
		ItemStack bag = furnace(helper, new ItemStack(Items.COAL), new ItemStack(Items.COBBLESTONE, 64));
		int stone = RecipeIndex.itemId(Items.STONE);

		if (context(helper, bag).makeable(stone, 64) != 4)
			helper.fail("one coal is enough for 4, not " + context(helper, bag).makeable(stone, 64));
		if (!context(helper, bag).take(stone, 5).isEmpty())
			helper.fail("a fifth can't be smelted");
		expectFuel(helper, bag, Items.COAL, 1, Heat.NONE);

		for (int smelted = 1; smelted <= 4; smelted++)
		{
			if (context(helper, bag).take(stone, 1).getCount() != 1)
				helper.fail("number " + smelted + " should have worked");
			expectFuel(helper, bag, Items.AIR, 0, new Heat(1600 - 400 * smelted, 1600));
		}
		expectInBag(helper, bag, Items.COBBLESTONE, 60);

		if (context(helper, bag).isModuleActive(FurnaceAddon.FURNACE)
				|| context(helper, bag).availableBlocks().contains(Items.STONE))
			helper.fail("without fuel there's nothing to smelt with");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void allAtOnceTakesTheSameFuelAsOneByOne(GameTestHelper helper)
	{
		ItemStack together = furnace(helper, new ItemStack(Items.OAK_PLANKS, 19), new ItemStack(Items.COBBLESTONE, 64));
		ItemStack single = together.copy();
		int stone = RecipeIndex.itemId(Items.STONE);

		context(helper, together).take(stone, 10);
		for (int i = 0; i < 10; i++)
			context(helper, single).take(stone, 1);

		expectFuel(helper, together, Items.OAK_PLANKS, 5, new Heat(200, 300));
		if (!ItemStack.matches(together, single))
			helper.fail("expected the same, got " + state(together) + " and " + state(single));

		if (context(helper, single).makeable(stone, 64) != 4)
			helper.fail("expected enough for 4 more, not " + context(helper, single).makeable(stone, 64));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void packsSetTheFuelConsumption(GameTestHelper helper)
	{
		expectConsumption(helper, "thrifty_furnace", Items.COAL, 32, Items.AIR, 0, new Heat(1550, 1600));
		// 2000 points each, more than a single coal has.
		expectConsumption(helper, "hungry_furnace", Items.COAL, 0, Items.COAL, 1, Heat.NONE);
		expectConsumption(helper, "hungry_furnace", Items.LAVA_BUCKET, 10, Items.BUCKET, 1, new Heat(18000, 20000));
		// Blasting takes half as long as smelting, but costs the usual 400.
		expectConsumption(helper, "blast_furnace", Items.COAL, 4, Items.AIR, 0, new Heat(1200, 1600));

		ItemStack bag = furnaceOnly("hungry_furnace", new ItemStack(Items.COAL, 4));
		if (context(helper, bag).take(RecipeIndex.itemId(Items.IRON_INGOT), 3).getCount() != 3)
			helper.fail("4 coal have 6400 points, enough for 3");
		expectFuel(helper, bag, TestAddon.module("hungry_furnace"), Items.AIR, 0, new Heat(400, 1600));
		helper.succeed();
	}

	private static void expectConsumption(GameTestHelper helper, String module, Item fuel, int enoughFor, Item left,
			int leftCount, Heat heat)
	{
		ItemStack bag = furnaceOnly(module, new ItemStack(fuel));
		int ingot = RecipeIndex.itemId(Items.IRON_INGOT);
		if (context(helper, bag).makeable(ingot, 64) != enoughFor)
			helper.fail(module + ": expected " + fuel + " to be enough for " + enoughFor + ", not "
					+ context(helper, bag).makeable(ingot, 64));
		context(helper, bag).take(ingot, 1);
		expectFuel(helper, bag, TestAddon.module(module), left, leftCount, heat);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theFuelConsumptionIsAPositiveNumber(GameTestHelper helper)
	{
		for (String value : List.of("0", "-5", "\"lots\""))
			if (FurnaceModule.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(
					"{\"recipe_type\": \"minecraft:smelting\", \"fuel_consumption\": " + value + "}")).isSuccess())
				helper.fail("a fuel consumption of " + value + " should be refused");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void heatSurvivesSwitchingOffAndUpgrades(GameTestHelper helper)
	{
		ItemStack bag = furnace(helper, new ItemStack(Items.COAL), new ItemStack(Items.COBBLESTONE, 64));
		int stone = RecipeIndex.itemId(Items.STONE);
		context(helper, bag).take(stone, 1);

		set(bag, state(bag).withEnabled(false));
		if (!context(helper, bag).take(stone, 1).isEmpty())
			helper.fail("a furnace that's off must not smelt");
		set(bag, state(bag).withEnabled(true));

		ItemStack leather = new ItemStack(Items.LEATHER);
		CraftingInput input = CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.DIAMOND_BLOCK), ItemStack.EMPTY,
				leather, bag, leather,
				new ItemStack(Items.HOPPER), new ItemStack(Items.ENDER_CHEST), new ItemStack(Items.DISPENSER)));
		ItemStack upgraded = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.orElseThrow().value().assemble(input, helper.getLevel().registryAccess());

		expectFuel(helper, upgraded, Items.AIR, 0, new Heat(1200, 1600));
		if (context(helper, upgraded).makeable(stone, 64) != 3)
			helper.fail("the heat should be enough for 3 more, not " + context(helper, upgraded).makeable(stone, 64));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theLavaBucketStaysInTheSlot(GameTestHelper helper)
	{
		ItemStack bag = furnace(helper, new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.COBBLESTONE, 64),
				new ItemStack(Items.COBBLESTONE, 64));
		int stone = RecipeIndex.itemId(Items.STONE);

		if (context(helper, bag).makeable(stone, 128) != 50)
			helper.fail("lava is enough for 50, not " + context(helper, bag).makeable(stone, 128));
		context(helper, bag).take(stone, 1);
		expectFuel(helper, bag, Items.BUCKET, 1, new Heat(19600, 20000));
		context(helper, bag).take(stone, 1);
		expectFuel(helper, bag, Items.BUCKET, 1, new Heat(19200, 20000));

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BagMenu menu = open(player, bag);
		Slot fuel = fuelSlot(menu);
		menu.clickMenuButton(player, BagMenu.buttonFor(furnaceIndex(menu), true));
		shiftClick(menu, player, new ItemStack(Items.BUCKET, 3));
		if (fuel.getItem().getCount() != 1)
			helper.fail("empty buckets are no fuel, but now there are " + fuel.getItem());

		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		menu.clicked(fuel.index, 0, ClickType.QUICK_MOVE, player);
		if (fuel.hasItem() || player.getInventory().countItem(Items.BUCKET) != 1)
			helper.fail("the player should have the bucket now");
		expectFuel(helper, bag, Items.AIR, 0, new Heat(19200, 20000));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyFuelIsFuel(GameTestHelper helper)
	{
		for (Item fuel : List.of(Items.COAL, Items.LAVA_BUCKET, Items.OAK_LOG, Items.STICK, Items.DRIED_KELP_BLOCK))
			if (!FurnaceModule.isFuel(new ItemStack(fuel)))
				helper.fail(fuel + " burns");
		for (Item other : List.of(Items.BUCKET, Items.WATER_BUCKET, Items.COBBLESTONE, Items.DIAMOND))
			if (FurnaceModule.isFuel(new ItemStack(other)))
				helper.fail(other + " doesn't burn");

		ItemStack stackable = new ItemStack(Items.LAVA_BUCKET, 2);
		stackable.set(DataComponents.MAX_STACK_SIZE, 16);
		if (FurnaceModule.isFuel(stackable))
			helper.fail("fuel that stacks and leaves something behind would lose it");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void fuelIsOnlyBurntIfNothingElseWorks(GameTestHelper helper)
	{
		ItemStack bag = enable(furnace(helper, new ItemStack(Items.COAL), new ItemStack(Items.IRON_BLOCK),
				new ItemStack(Items.RAW_IRON_BLOCK)), ModBagModules.CRAFTING);
		int bars = RecipeIndex.itemId(Items.IRON_BARS);
		BagCraftingContext crafting = context(helper, bag);

		if (crafting.take(bars, 16).getCount() != 16)
			helper.fail("an iron block is enough for 16 bars");
		expectFuel(helper, bag, Items.COAL, 1, Heat.NONE);
		expectInBag(helper, bag, Items.IRON_BLOCK, 0);

		if (crafting.take(bars, 16).getCount() != 16)
			helper.fail("the raw block should be enough for 16 more");
		expectFuel(helper, bag, Items.AIR, 0, new Heat(1600 - 3 * 400, 1600));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void shiftClickedFuelGoesIntoTheOpenSlot(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_TWO);
		BagMenu menu = open(player, bag);

		shiftClick(menu, player, new ItemStack(Items.OAK_LOG, 2));
		if (fuelSlot(menu).hasItem())
			helper.fail("with the panel closed logs are just blocks");
		expectInBag(helper, bag, Items.OAK_LOG, 2);

		menu.clickMenuButton(player, BagMenu.buttonFor(furnaceIndex(menu), true));
		shiftClick(menu, player, new ItemStack(Items.OAK_LOG, 3));
		shiftClick(menu, player, new ItemStack(Items.COBBLESTONE, 3));
		if (!fuelSlot(menu).getItem().is(Items.OAK_LOG) || fuelSlot(menu).getItem().getCount() != 3)
			helper.fail("the 3 logs should be in the slot, which has " + fuelSlot(menu).getItem());
		expectInBag(helper, bag, Items.COBBLESTONE, 3);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anOpenMenuOnTheClientShowsNewHeat(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack opened = furnace(helper, new ItemStack(Items.COAL, 4), new ItemStack(Items.COBBLESTONE, 64));
		BagMenu menu = open(player, opened);
		menu.clickMenuButton(player, BagMenu.buttonFor(furnaceIndex(menu), true));

		ItemStack sent = opened.copy();
		set(sent, state(sent).withExpanded(false).withSlot(FurnaceModule.FUEL, new ItemStack(Items.COAL, 3))
				.with(Heat.TYPE, new Heat(1000, 1600)));
		player.setItemInHand(InteractionHand.MAIN_HAND, sent);
		menu.updateModuleData(player);

		expectFuel(helper, opened, Items.COAL, 4, new Heat(1000, 1600));
		if (!menu.moduleState(menu.modules().get(furnaceIndex(menu))).equals(state(opened)) || !state(opened).expanded())
			helper.fail("the panel should still be open");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		menu.updateModuleData(player);
		expectFuel(helper, opened, Items.COAL, 4, new Heat(1000, 1600));
		helper.succeed();
	}

	private static void expectFuel(GameTestHelper helper, ItemStack bag, Item item, int count, Heat heat)
	{
		expectFuel(helper, bag, FurnaceAddon.FURNACE, item, count, heat);
	}

	private static void expectFuel(GameTestHelper helper, ItemStack bag, ResourceKey<BagModule> module, Item item, int count,
			Heat heat)
	{
		ModuleState state = BagItem.getModuleStates(bag).get(module);
		ItemStack fuel = state.slot(FurnaceModule.FUEL);
		if (!fuel.is(item) || fuel.getCount() != count || !Heat.of(state).equals(heat))
			helper.fail(module.location() + ": expected " + count + " " + item + " and " + heat + ", got " + state);
	}

	private static ItemStack furnaceOnly(String module, ItemStack fuel)
	{
		ResourceKey<BagModule> key = TestAddon.module(module);
		ItemStack bag = BagItem.create(Holder.direct(new BagType(9, TestSupport.modules(key), Optional.empty(),
				Constants.id("bag/tier_1"), Component.literal("Furnace bag"), 0)));
		BagItem.setContents(bag, List.of(new ItemStack(Items.RAW_IRON, 64)));
		bag.set(ModContent.MODULE_STATES.get(), ModuleStates.EMPTY.with(key,
				ModuleState.DEFAULT.withEnabled(true).withSlot(FurnaceModule.FUEL, fuel)));
		return bag;
	}

	private static ItemStack furnace(GameTestHelper helper, ItemStack fuel, ItemStack... contents)
	{

		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FOUR, contents);
		set(bag, ModuleState.DEFAULT.withEnabled(true).withSlot(FurnaceModule.FUEL, fuel));
		return bag;
	}

	private static ModuleState state(ItemStack bag)
	{
		return BagItem.getModuleStates(bag).get(FurnaceAddon.FURNACE);
	}

	private static void set(ItemStack bag, ModuleState state)
	{
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(FurnaceAddon.FURNACE, state));
	}

	private static int furnaceIndex(BagMenu menu)
	{
		for (int index = 0; index < menu.modules().size(); index++)
			if (menu.modules().get(index).id().equals(FurnaceAddon.FURNACE))
				return index;
		throw new AssertionError("this bag has no furnace");
	}

	private static Slot fuelSlot(BagMenu menu)
	{
		return menu.modules().get(furnaceIndex(menu)).slots().get(FurnaceModule.FUEL);
	}
}
