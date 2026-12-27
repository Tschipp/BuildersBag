// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.data.ModBagModules;
import tschipp.buildersbag.data.ModBagTypes;
import tschipp.buildersbag.registry.ModContent;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.bagOf;
import static tschipp.buildersbag.gametest.TestSupport.enable;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class BagSubtypeGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void everyTierHasItsOwnKey(GameTestHelper helper)
	{
		Registry<BagType> types = helper.getLevel().registryAccess().registryOrThrow(BagType.REGISTRY);
		Set<Optional<ResourceKey<BagType>>> keys = new HashSet<>();
		types.holders().forEach(type -> keys.add(BagItem.getTypeKey(BagItem.create(type))));

		if (keys.size() != types.size() || keys.contains(Optional.empty()))
			helper.fail("expected " + types.size() + " distinct tier keys, got " + keys);

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aBagInUseKeepsTheKeyOfItsTier(GameTestHelper helper)
	{
		ItemStack fresh = bagOf(helper, ModBagTypes.TIER_THREE);
		ItemStack used = bagOf(helper, ModBagTypes.TIER_THREE);
		BagItem.setContents(used, List.of(new ItemStack(Items.OAK_LOG, 16)));
		enable(used, ModBagModules.CRAFTING);
		used.set(ModContent.SELECTED_BLOCK.get(), Items.OAK_PLANKS.builtInRegistryHolder());

		if (ItemStack.isSameItemSameComponents(fresh, used))
			helper.fail("the setup should have given the used bag components the fresh one lacks");
		if (!BagItem.getTypeKey(used).equals(BagItem.getTypeKey(fresh)))
			helper.fail("a filled bag must keep its tier's key: got " + BagItem.getTypeKey(used)
					+ ", expected " + BagItem.getTypeKey(fresh));

		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anUntypedBagHasNoKey(GameTestHelper helper)
	{
		if (BagItem.getTypeKey(new ItemStack(ModContent.BAG.get())).isPresent())
			helper.fail("a bag with no bag_type has no tier to report");

		helper.succeed();
	}
}
