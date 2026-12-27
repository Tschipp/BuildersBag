// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.ModuleIcon;
import tschipp.buildersbag.data.ModBagModules;

import static tschipp.buildersbag.gametest.TestSupport.EMPTY_TEMPLATE;
import static tschipp.buildersbag.gametest.TestSupport.isMissing;

@GameTestHolder(Constants.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModuleIconGameTest
{
	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aPlainItemIdDecodes(GameTestHelper helper)
	{
		ModuleIcon icon = ModuleIcon.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("minecraft:bundle")).getOrThrow();
		if (!icon.equals(ModuleIcon.item(Items.BUNDLE)))
			helper.fail("\"minecraft:bundle\" should decode to the bundle item, got " + icon);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void aSpriteObjectDecodes(GameTestHelper helper)
	{
		JsonObject json = new JsonObject();
		json.addProperty("sprite", "buildersbag:module/palette");

		ModuleIcon icon = ModuleIcon.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		if (!icon.equals(ModuleIcon.sprite(ModuleIcon.PALETTE_SPRITE)))
			helper.fail("a sprite object should decode to that sprite, got " + icon);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void bothFormsEncodeTheWayTheyDecode(GameTestHelper helper)
	{
		JsonElement item = ModuleIcon.CODEC.encodeStart(JsonOps.INSTANCE, ModuleIcon.item(Items.HOPPER)).getOrThrow();
		if (!item.isJsonPrimitive() || !item.getAsString().equals("minecraft:hopper"))
			helper.fail("an item icon should write as a plain id, wrote " + item);

		JsonElement sprite = ModuleIcon.CODEC.encodeStart(JsonOps.INSTANCE, ModuleIcon.sprite(ModuleIcon.PALETTE_SPRITE))
				.getOrThrow();
		if (!sprite.isJsonObject()
				|| !sprite.getAsJsonObject().get("sprite").getAsString().equals("buildersbag:module/palette"))
			helper.fail("a sprite icon should write as {\"sprite\": ...}, wrote " + sprite);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void anItemOfAMissingModDecodesToo(GameTestHelper helper)
	{
		ModuleIcon icon = ModuleIcon.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("notinstalled:chisel")).getOrThrow();
		if (!(icon instanceof ModuleIcon.OfItem item) || item.item() != Items.PAPER)
			helper.fail("an unknown item should show as paper, got " + icon);

		JsonElement written = ModuleIcon.CODEC.encodeStart(JsonOps.INSTANCE, icon).getOrThrow();
		if (!written.getAsString().equals("notinstalled:chisel"))
			helper.fail("an unknown item should keep its id, wrote " + written);
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void modulesForOtherModsWearAnItemOfThatMod(GameTestHelper helper)
	{
		helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY).holders().forEach(module ->
		{
			String mod = module.value().settings().requiresMod().orElse(null);
			if (!module.key().location().getNamespace().equals(Constants.MOD_ID) || mod == null || isMissing(mod))
				return;

			if (!(module.value().icons().getFirst() instanceof ModuleIcon.OfItem(ResourceLocation id))
					|| !id.getNamespace().equals(mod) || !BuiltInRegistries.ITEM.containsKey(id))
				helper.fail(module.key().location() + " should have an item of " + mod + " as its icon, has "
						+ module.value().icons());
		});
		helper.succeed();
	}

	@GameTest(template = EMPTY_TEMPLATE, batch = "buildersbag")
	public static void thePaletteModuleWearsASpriteThatExists(GameTestHelper helper)
	{
		BagModule palette = helper.getLevel().registryAccess().registryOrThrow(BagModule.REGISTRY)
				.get(ModBagModules.PALETTE);
		if (palette == null || !(palette.icons().getFirst() instanceof ModuleIcon.OfSprite(ResourceLocation sprite)))
		{
			helper.fail("the Palette module should use a sprite icon, has " + (palette == null ? null : palette.icons()));
			return;
		}

		String path = "/assets/" + sprite.getNamespace() + "/textures/gui/sprites/" + sprite.getPath() + ".png";
		if (ModuleIconGameTest.class.getResource(path) == null)
			helper.fail("the Palette module's sprite " + sprite + " has no texture at " + path);
		helper.succeed();
	}
}
