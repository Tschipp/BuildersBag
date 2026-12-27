// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.RegisterEvent;
import tschipp.buildersbag.BuildersBagEvents;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;
import tschipp.buildersbag.api.ConversionSink;
import tschipp.buildersbag.api.ModuleSettings;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndex;

import java.util.List;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;

/** The JSON is in {@code data/buildersbag_test}. */
@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = Constants.MOD_ID)
public class PackModuleGameTest
{
	private static final ResourceKey<BagType> PACK_BAG = ResourceKey.create(BagType.REGISTRY, id("pack"));
	private static final ResourceKey<BagModule> SUPPLIER = module("supplier");
	private static final ResourceKey<BagModule> RANDOM = module("random");
	private static final ResourceKey<BagModule> SPONGES = module("sponges");

	private static final BagModuleType<SpongeModule> SPONGE_TYPE = new BagModuleType<>(
			ModuleSettings.CODEC.xmap(SpongeModule::new, SpongeModule::settings));

	private record SpongeModule(ModuleSettings settings) implements BagModule
	{
		@Override
		public BagModuleType<? extends BagModule> type()
		{
			return SPONGE_TYPE;
		}

		@Override
		public void addConversions(ConversionSink sink)
		{
			sink.addConversion(List.of(Ingredient.of(Items.DIRT)), new ItemStack(Items.SPONGE, 2));
		}
	}

	@SubscribeEvent
	public static void registerModuleType(RegisterEvent event)
	{
		event.register(BagModuleType.REGISTRY, id("sponges"), () -> SPONGE_TYPE);
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPacksOwnSupplierSupplies(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, PACK_BAG, new ItemStack(Items.COBBLESTONE, 10));
		if (BagCraftingContext.ofSupplier(bag, helper.getLevel()).isPresent())
			helper.fail("the bag should not supply builder tools before the module is on");

		enable(bag, SUPPLIER);
		if (BagCraftingContext.ofSupplier(bag, helper.getLevel()).isEmpty())
			helper.fail("the bag should supply builder tools");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, bag);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
		BuildersBagEvents.onPlaceFromHand(player, InteractionHand.MAIN_HAND, helper.absolutePos(BlockPos.ZERO),
				Direction.UP);

		if (player.getMainHandItem().getCount() != 2)
			helper.fail("the bag should refill the held stack, which has " + player.getMainHandItem().getCount());
		expectInBag(helper, bag, Items.COBBLESTONE, 9);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPacksOwnRandomPicksABlock(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, PACK_BAG, new ItemStack(Items.COBBLESTONE), new ItemStack(Items.DIRT));
		if (!context(helper, bag).placementCandidates().isEmpty())
			helper.fail("nothing should be random before the module is on");

		List<Item> candidates = context(helper, enable(bag, RANDOM)).placementCandidates();
		if (candidates.size() != 2 || !candidates.containsAll(List.of(Items.COBBLESTONE, Items.DIRT)))
			helper.fail("the bag should pick from both its blocks, picks from " + candidates);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anAddonsModuleTypeConverts(GameTestHelper helper)
	{
		ItemStack bag = bagOf(helper, PACK_BAG, new ItemStack(Items.DIRT, 3));
		if (context(helper, bag).availableBlocks().contains(Items.SPONGE))
			helper.fail("the bag should not make sponges before the module is on");

		BagCraftingContext crafting = context(helper, enable(bag, SPONGES));
		if (!List.of(Items.SPONGE).equals(crafting.availableBlocksByModule().get(SPONGES)))
			helper.fail("the wheel should list sponges under the addon's module: " + crafting.availableBlocksByModule());

		ItemStack made = crafting.take(RecipeIndex.itemId(Items.SPONGE), 3);
		if (!made.is(Items.SPONGE) || made.getCount() != 3)
			helper.fail("two dirt should make three sponges with one to spare, got " + made);
		expectInBag(helper, bag, Items.DIRT, 1);
		expectInBag(helper, bag, Items.SPONGE, 1);
		helper.succeed();
	}

	private static ResourceKey<BagModule> module(String path)
	{
		return ResourceKey.create(BagModule.REGISTRY, id(path));
	}

	private static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath("buildersbag_test", path);
	}
}
