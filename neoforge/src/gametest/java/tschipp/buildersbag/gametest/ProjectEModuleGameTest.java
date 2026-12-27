// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.proxy.IEMCProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleState;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.crafting.BagCraftingContext;
import tschipp.buildersbag.crafting.index.RecipeIndexCache;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.projecte.ProjectEAddon;
import tschipp.buildersbag.projecte.ProjectEModule;
import tschipp.buildersbag.registry.ModContent;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.context;
import static tschipp.buildersbag.gametest.TestSupport.enable;
import static tschipp.buildersbag.gametest.TestSupport.expectInBag;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ProjectEModuleGameTest
{
	private static final BlockPos FLOOR = new BlockPos(1, 1, 1);

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aStarPaysForWhatIsAskedFor(GameTestHelper helper)
	{
		calculateEmc(helper);
		int obsidian = (int) IEMCProxy.INSTANCE.getValue(Items.OBSIDIAN);
		if (obsidian <= 0 || IEMCProxy.INSTANCE.getValue(Items.OAK_LOG) <= 0)
			helper.fail("ProjectE should have values for obsidian and logs");

		ItemStack bag = enable(enable(bagWithStar(helper, 3 * obsidian + 1), ModBagModules.CRAFTING), ModBagModules.RANDOM);
		BagCraftingContext crafting = context(helper, bag);
		if (crafting.makeable(new ItemStack(Items.OBSIDIAN), 64) != 3)
			helper.fail("the star pays for 3, not " + crafting.makeable(new ItemStack(Items.OBSIDIAN), 64));
		if (crafting.makeable(new ItemStack(Items.REINFORCED_DEEPSLATE), 1) != 0)
			helper.fail("without a value it can't be made");
		if (!crafting.availableBlocks().isEmpty() || !crafting.placementCandidates().isEmpty()
				|| !crafting.availableBlocksByModule().isEmpty())
			helper.fail("neither the wheel nor Random should list what only EMC can make");

		if (crafting.take(new ItemStack(Items.OBSIDIAN), 2).getCount() != 2)
			helper.fail("two should be no problem");
		expectEmc(helper, bag, obsidian + 1);
		if (!crafting.take(new ItemStack(Items.OBSIDIAN), 2).isEmpty())
			helper.fail("only one more can be paid for");
		expectEmc(helper, bag, obsidian + 1);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void theSelectedBlockIsPlacedFromEmc(GameTestHelper helper)
	{
		calculateEmc(helper);
		int obsidian = (int) IEMCProxy.INSTANCE.getValue(Items.OBSIDIAN);
		ItemStack bag = bagWithStar(helper, obsidian, new ItemStack(Items.OBSIDIAN));
		bag.set(ModContent.SELECTED_BLOCK.get(), Items.OBSIDIAN.builtInRegistryHolder());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, bag);

		place(helper, player);
		helper.assertBlockPresent(Blocks.OBSIDIAN, FLOOR.above());
		expectInBag(helper, bag, Items.OBSIDIAN, 0);
		expectEmc(helper, bag, obsidian);

		place(helper, player);
		helper.assertBlockPresent(Blocks.OBSIDIAN, FLOOR.above());
		expectEmc(helper, bag, 0);

		place(helper, player);
		helper.assertBlockNotPresent(Blocks.OBSIDIAN, FLOOR.above());
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void onlyItemsWithEmcFitTheSlot(GameTestHelper helper)
	{
		BagModule module = helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY)
				.getOrThrow(ProjectEAddon.PROJECTE);
		if (!module.slots().getFirst().matches(star(0)) || module.slots().getFirst().matches(new ItemStack(Items.DIAMOND)))
			helper.fail("a Klein Star fits, a diamond doesn't");
		if (context(helper, bagWithStar(helper, 0)).isModuleActive(ProjectEAddon.PROJECTE))
			helper.fail("an empty star can't pay for anything");
		helper.succeed();
	}

	/** ProjectE waits for the first player to join, which no test server has. */
	private static void calculateEmc(GameTestHelper helper)
	{
		if (IEMCProxy.INSTANCE.hasValue(Items.COBBLESTONE))
			return;

		NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), null));
		RecipeIndexCache.invalidateServer();
	}

	private static void place(GameTestHelper helper, Player player)
	{
		helper.setBlock(FLOOR, Blocks.STONE);
		helper.setBlock(FLOOR.above(), Blocks.AIR);
		BlockPos floor = helper.absolutePos(FLOOR);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
	}

	private static ItemStack bagWithStar(GameTestHelper helper, int emc, ItemStack... contents)
	{
		ItemStack bag = bagOf(helper, ModBagTypes.TIER_FIVE, contents);
		bag.set(ModContent.MODULE_STATES.get(), BagItem.getModuleStates(bag).with(ProjectEAddon.PROJECTE,
				ModuleState.DEFAULT.withEnabled(true).withSlot(ProjectEModule.STAR, star(emc))));
		return bag;
	}

	private static ItemStack star(int emc)
	{
		Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("projecte", "klein_star_ein"));
		ItemStack star = new ItemStack(item);
		star.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY).insertEmc(star, emc, EmcAction.EXECUTE);
		return star;
	}

	private static void expectEmc(GameTestHelper helper, ItemStack bag, long expected)
	{
		ItemStack star = BagItem.getModuleStates(bag).get(ProjectEAddon.PROJECTE).slot(ProjectEModule.STAR);
		long left = star.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY).getStoredEmc(star);
		if (left != expected)
			helper.fail("the star should have " + expected + " EMC left, has " + left);
	}
}
