// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import tschipp.buildersbag.Constants;

public class ModLanguageProvider extends LanguageProvider
{
	public ModLanguageProvider(PackOutput output)
	{
		super(output, Constants.MOD_ID, "en_us");
	}

	@Override
	protected void addTranslations()
	{
		add("item.buildersbag.bag", "Builder's Bag");
		add("itemGroup.buildersbag.bags", "Builder's Bag");

		add("bag.buildersbag.tier_one", "Beginner Builder's Bag");
		add("bag.buildersbag.tier_two", "Regular Builder's Bag");
		add("bag.buildersbag.tier_three", "Advanced Builder's Bag");
		add("bag.buildersbag.tier_four", "Masterful Builder's Bag");
		add("bag.buildersbag.tier_five", "Expert Builder's Bag");

		add("module.buildersbag.crafting", "Crafting");
		add("module.buildersbag.stonecutting", "Stonecutting");
		add("module.buildersbag.chiseling", "Chiseling");
		add("module.buildersbag.chipped", "Chipped");
		add("module.buildersbag.rechiseled", "Rechiseled");
		add("module.buildersbag.chisel_reborn", "Chisel");
		add("module.buildersbag.chiselsandbits", "Chisels & Bits");
		add("module.buildersbag.littletiles", "LittleTiles");
		add("module.buildersbag.random", "Random Blocks");
		add("module.buildersbag.palette", "Palette");
		add("module.buildersbag.supplier", "Supplier");

		add("buildersbag.module.click_to_enable", "Click to enable");
		add("buildersbag.module.click_to_disable", "Click to disable");
		add("buildersbag.module.shift_click_to_toggle_slots", "Shift + click to toggle slots");

		add("key.buildersbag.category", "Builder's Bag");
		add("key.buildersbag.open.desc", "Open Builder's Bag");
		add("key.buildersbag.wheel.desc", "Open Selection Wheel");

		add("buildersbag.module.palette", "Palette");
		add("buildersbag.selectionwheel.selectblock", "§5Left click§r to select §6%s§r");
		add("buildersbag.selectionwheel.deselect", "§5Left click§r to deselect");
		add("buildersbag.selectionwheel.addtopalette", "§5Right click§r to §aadd§r §6%s§r to the Palette");
		add("buildersbag.selectionwheel.removefrompalette", "§5Right click§r to §cremove§r §6%s§r from the Palette");
		add("buildersbag.selectionwheel.setfilter", "§5Click§r to set §6%s§r filter");
		add("buildersbag.selectionwheel.allblocks", "§5Click§r to view §6all blocks§r");

		add("buildersbag.cantplace", "Can't place %s here!");
		add("buildersbag.nomaterials", "Not enough materials to place %s!");
		add("buildersbag.noblock", "No block selected!");

		add("buildersbag.compact", "Auto-Compact");
		add("buildersbag.compact.description", "Merge variants of a block into the one you have most of");

		add("buildersbag.config.title", "Builder's Bag");
		add("buildersbag.config.plannerNodeBudget", "Crafting Step Limit");
		add("buildersbag.config.plannerTimeBudgetMs", "Crafting Time Limit (ms)");
		add("buildersbag.config.playFailSounds", "Play Fail Sounds");
		add("buildersbag.config.playPickBlockSounds", "Play Pick Block Sounds");
		add("buildersbag.config.builderToolPreviewBudgetMs", "Preview Counting Time (ms)");
		add("buildersbag.category.crafting", "Crafting");
		add("buildersbag.category.sounds", "Sounds");
		add("buildersbag.category.performance", "Performance");
		add("buildersbag.category.buildersbag-server", "Server");
		add("buildersbag.category.buildersbag-client", "Client");
	}

	@Override
	public String getName()
	{
		return "Builder's Bag Translations";
	}
}
