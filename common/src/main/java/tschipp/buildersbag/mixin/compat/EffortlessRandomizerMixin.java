// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tschipp.buildersbag.compat.EffortlessBuildingCompat;

import java.util.ArrayList;
import java.util.List;

@Pseudo
@Mixin(targets = { "neoforge.nl.requios.effortlessbuilding.buildpipeline.RandomizerSystem",
		"fabric.nl.requios.effortlessbuilding.buildpipeline.RandomizerSystem" }, remap = false)
public abstract class EffortlessRandomizerMixin
{
	@ModifyVariable(method = "processBlocks", at = @At("STORE"), ordinal = 0, require = 0)
	private ItemStack buildersbag$pickFromHeldBag(ItemStack tool, @Local(argsOnly = true) Player player,
			@Share("blocks") LocalRef<List<Item>> blocks)
	{
		blocks.set(EffortlessBuildingCompat.heldBlocks(player));
		return EffortlessBuildingCompat.asRandomizerTool(player, tool);
	}

	/** The tool has nine slots with a weight each. All the bag's blocks go in the first, with one each. */
	@ModifyExpressionValue(method = "processBlocks", at = @At(value = "INVOKE", target = "getRatios"), require = 0)
	private List<Integer> buildersbag$weighBlocks(List<Integer> ratios, @Share("blocks") LocalRef<List<Item>> blocks)
	{
		if (blocks.get() == null || blocks.get().isEmpty())
			return ratios;

		List<Integer> weights = new ArrayList<>(ratios);
		weights.set(0, blocks.get().size());
		return weights;
	}

	@WrapOperation(method = "processBlocks", at = @At(value = "INVOKE", target = "getChoice"), require = 0)
	private ItemStack buildersbag$chooseBlock(List<ItemStack> slots, List<Integer> ratios, long selection,
			Operation<ItemStack> original, @Share("blocks") LocalRef<List<Item>> blocks)
	{
		return blocks.get() == null || blocks.get().isEmpty() ? original.call(slots, ratios, selection)
				: new ItemStack(blocks.get().get((int) selection));
	}
}
