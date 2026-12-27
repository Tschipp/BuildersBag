// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagPalette;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.ModuleStates;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.furnace.FurnaceAddon;
import tschipp.buildersbag.furnace.FurnaceModule;
import tschipp.buildersbag.networking.serverbound.ServerboundModifyPalettePacket;
import tschipp.buildersbag.registry.ModContent;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class SelectionWheelGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBlockJoinsThePaletteOnlyOnce(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = heldBag(helper, player, ModBagTypes.TIER_ONE);

		modify(player, Items.STONE, true);
		modify(player, Items.STONE, true);

		List<Holder<Item>> palette = BagPalette.get(bag);
		if (palette.size() != 1 || palette.getFirst().value() != Items.STONE)
			helper.fail("adding stone twice should leave exactly one stone, got " + palette);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void removingTheLastBlockClearsThePalette(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = heldBag(helper, player, ModBagTypes.TIER_ONE);

		modify(player, Items.STONE, true);
		modify(player, Items.STONE, false);

		if (bag.has(ModContent.PALETTE.get()))
			helper.fail("an emptied palette should drop the component, not keep " + BagPalette.get(bag));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyBlocksJoinThePalette(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bag = heldBag(helper, player, ModBagTypes.TIER_ONE);

		modify(player, Items.DIAMOND, true);

		if (!BagPalette.get(bag).isEmpty())
			helper.fail("a diamond cannot be placed, so it has no business in the palette");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void thePaletteSurvivesAnUpgrade(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_ONE);
		BagPalette.modify(bag, Items.STONE_BRICKS.builtInRegistryHolder(), true);

		CraftingInput input = CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.LEATHER), ItemStack.EMPTY,
				new ItemStack(Items.LEATHER), bag, new ItemStack(Items.LEATHER),
				new ItemStack(Items.IRON_INGOT), new ItemStack(Items.LEATHER), new ItemStack(Items.GOLD_INGOT)));

		ItemStack upgraded = helper.getLevel().getRecipeManager()
				.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(holder -> ((Recipe<CraftingInput>) holder.value()).assemble(input, helper.getLevel().registryAccess()))
				.orElse(ItemStack.EMPTY);

		if (upgraded.isEmpty())
			helper.fail("the beginner bag should upgrade to a regular one");
		if (BagPalette.indexOf(BagPalette.get(upgraded), Items.STONE_BRICKS) < 0)
			helper.fail("the upgraded bag lost its palette: " + BagPalette.get(upgraded));
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aModuleFilterListsOnlyWhatThatModuleAdds(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE);
		BagItem.setContents(bag, List.of(new ItemStack(Items.STONE, 10)));
		enable(bag, ModBagModules.STONECUTTING);

		Map<ResourceKey<BagModule>, List<Item>> byModule = BagCraftingContext.of(bag, helper.getLevel())
				.orElseThrow().availableBlocksByModule();

		List<Item> cut = byModule.get(ModBagModules.STONECUTTING);
		if (cut == null || !cut.contains(Items.STONE_BRICKS))
			helper.fail("stonecutting should offer stone bricks from stone, got " + cut);
		if (cut.contains(Items.STONE))
			helper.fail("stone is already in the bag; it is not something stonecutting adds");
		if (byModule.containsKey(ModBagModules.CRAFTING))
			helper.fail("crafting is switched off and must not get a filter");
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aModuleFilterListsWhatThatModuleFinishes(GameTestHelper helper)
	{
		ItemStack bag = enable(bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.CLAY, 8),
				new ItemStack(Items.CACTUS)), ModBagModules.CRAFTING);
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(FurnaceAddon.FURNACE, states.get(FurnaceAddon.FURNACE)
				.withEnabled(true).withSlot(FurnaceModule.FUEL, new ItemStack(Items.COAL, 8))));

		// Smelted to terracotta and dye, crafted to green terracotta, smelted again.
		Map<ResourceKey<BagModule>, List<Item>> byModule = context(helper, bag).availableBlocksByModule();
		expectBlocks(helper, byModule, FurnaceAddon.FURNACE, Items.TERRACOTTA, Items.GREEN_GLAZED_TERRACOTTA);
		expectBlocks(helper, byModule, ModBagModules.CRAFTING, Items.GREEN_TERRACOTTA);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everyBlockIsInTheBagOrInAFilter(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, new ItemStack(Items.COBBLESTONE, 64),
				new ItemStack(Items.OAK_LOG, 64), new ItemStack(Items.CLAY, 64), new ItemStack(Items.CACTUS, 64),
				new ItemStack(Items.SAND, 64), new ItemStack(Items.ANDESITE, 64), new ItemStack(Items.IRON_BLOCK, 64));
		enable(bag, ModBagModules.CRAFTING);
		enable(bag, ModBagModules.STONECUTTING);
		enable(bag, ModBagModules.CHISELING);
		ModuleStates states = BagItem.getModuleStates(bag);
		bag.set(ModContent.MODULE_STATES.get(), states.with(FurnaceAddon.FURNACE, states.get(FurnaceAddon.FURNACE)
				.withEnabled(true).withSlot(FurnaceModule.FUEL, new ItemStack(Items.COAL, 64))));

		BagCraftingContext crafting = context(helper, bag);
		Set<Item> listed = new HashSet<>(crafting.ownBlocks());
		crafting.availableBlocksByModule().values().forEach(listed::addAll);
		Set<Item> placeable = Set.copyOf(crafting.availableBlocks());
		if (placeable.size() < 50 || !listed.equals(placeable))
		{
			Set<Item> missing = new HashSet<>(placeable);
			missing.removeAll(listed);
			helper.fail("of " + placeable.size() + " blocks, no filter lists " + missing);
		}
		helper.succeed();
	}

	private static void expectBlocks(GameTestHelper helper, Map<ResourceKey<BagModule>, List<Item>> byModule,
			ResourceKey<BagModule> module, Item... expected)
	{
		List<Item> listed = byModule.getOrDefault(module, List.of());
		if (listed.size() != expected.length || !listed.containsAll(List.of(expected)))
			helper.fail("the filter of " + module.location() + " should list " + List.of(expected) + ", got " + listed);
	}

	private static void modify(Player player, Item block, boolean add)
	{
		new ServerboundModifyPalettePacket(block.builtInRegistryHolder(), add).handle(player);
	}

	private static ItemStack heldBag(GameTestHelper helper, Player player, ResourceKey<BagType> type)
	{
		ItemStack bag = bagOf(helper, type);
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);
		return bag;
	}
}
