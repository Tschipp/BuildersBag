// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.bag.BagLocation;
import tschipp.buildersbag.bag.BagType;
import tschipp.buildersbag.bag.PlayerBags;
import tschipp.buildersbag.data.ModBagTypes;

import java.util.Optional;

import static tschipp.buildersbag.gametest.TestSupport.supplyingBag;
import static tschipp.buildersbag.gametest.TestSupport.survivalPlayer;
import static tschipp.buildersbag.gametest.TestSupport.total;

final class CuriosTestSupport
{
	private static final String BACK = "back";

	private CuriosTestSupport()
	{
	}

	static String wearAndFind(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElse(null);
		if (inventory == null)
			return "a player should have a Curios inventory";

		Optional<ICurioStacksHandler> back = inventory.getStacksHandler(BACK);
		if (back.isEmpty())
			return "players should have a Curios back slot - the bag's entity file gives them one";

		Holder<BagType> type = helper.getLevel().registryAccess()
				.registryOrThrow(BagType.REGISTRY).getHolderOrThrow(ModBagTypes.TIER_ONE);
		inventory.setEquippedCurio(BACK, 0, BagItem.create(type));
		ItemStack worn = back.get().getStacks().getStackInSlot(0);

		Optional<BagLocation> location = PlayerBags.worn(player);
		if (location.isEmpty())
			return "a bag in the Curios back slot should be found";
		if (!location.get().isAccessory() || !location.get().accessorySlot().equals(BACK))
			return "the bag should be found in the back slot, not " + location.get();
		if (location.get().resolve(player) != worn)
			return "the worn location should resolve back to the very stack in the slot, by identity";
		if (PlayerBags.carried(player).filter(BagLocation::isAccessory).isEmpty())
			return "the keybind's lookup should reach the worn bag too";

		return null;
	}

	static String wearAndSupply(GameTestHelper helper)
	{
		Player player = survivalPlayer(helper, ItemStack.EMPTY);
		ICuriosItemHandler inventory = CuriosApi.getCuriosInventory(player).orElse(null);
		if (inventory == null)
			return "a player should have a Curios inventory";

		inventory.setEquippedCurio(BACK, 0, supplyingBag(helper, new ItemStack(Items.STONE, 2)));
		ItemStack worn = inventory.getStacksHandler(BACK).orElseThrow().getStacks().getStackInSlot(0);

		if (!BuildingGadgetsTestSupport.placeOneWearing(player, new ItemStack(Items.STONE)))
			return "the gadget should take stone from a bag worn in the back slot";
		if (total(worn, Items.STONE) != 1)
			return "the worn bag should be down to one stone, holds " + total(worn, Items.STONE);

		return null;
	}
}
