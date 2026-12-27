// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.model;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import tschipp.buildersbag.bag.BagItem;
import tschipp.buildersbag.client.render.HeldBlockDisplay;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * TODO: remove on 1.21.4+. Set DataComponents.ITEM_MODEL on creation, use item model definition for the selected block. Will replace SelectedBlockBagModel and the item renderer hooks.
 */
public final class BagModelDispatch extends DelegatingModel
{
	/** Scanned for bag models, since the registry isn't known when models load. */
	public static final String MODEL_FOLDER = "models/item/bag";

	private static final String MODEL_PREFIX = "models/";
	private static final String MODEL_SUFFIX = ".json";

	private final ItemOverrides overrides;

	private final Map<BakedModel, SelectedBlockBagModel> showingBlock = new IdentityHashMap<>();

	public BagModelDispatch(BakedModel fallback, Function<ResourceLocation, BakedModel> resolver)
	{
		super(fallback);
		this.overrides = new ItemOverrides()
		{
			@Override
			public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity,
					int seed)
			{
				ResourceLocation id = BagItem.getType(stack).map(type -> type.value().model()).orElse(null);
				if (id == null)
					return model;

				BakedModel resolved = resolver.apply(id);
				BakedModel bag = resolved == null ? model : resolved;

				if (HeldBlockDisplay.displayed(stack, level) == null)
					return bag;

				return showingBlock.computeIfAbsent(bag, SelectedBlockBagModel::new);
			}
		};
	}

	public static List<ResourceLocation> modelIds(ResourceManager resources)
	{
		List<ResourceLocation> ids = new ArrayList<>();

		for (ResourceLocation file : resources.listResources(MODEL_FOLDER, path -> path.getPath().endsWith(MODEL_SUFFIX))
				.keySet())
		{
			String path = file.getPath();
			ids.add(ResourceLocation.fromNamespaceAndPath(file.getNamespace(),
					path.substring(MODEL_PREFIX.length() + "item/".length(), path.length() - MODEL_SUFFIX.length())));
		}

		return ids;
	}

	public static ResourceLocation modelPath(ResourceLocation id)
	{
		return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "item/" + id.getPath());
	}

	@Override
	public ItemOverrides getOverrides()
	{
		return overrides;
	}
}
