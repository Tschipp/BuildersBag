// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.client.model;

import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;

/** Has no display transforms, since {@code BagItemRenderer} applies them itself. */
public final class SelectedBlockBagModel extends DelegatingModel
{
	SelectedBlockBagModel(BakedModel bag)
	{
		super(bag);
	}

	public BakedModel bag()
	{
		return model;
	}

	@Override
	public boolean isCustomRenderer()
	{
		return true;
	}

	@Override
	public ItemTransforms getTransforms()
	{
		return ItemTransforms.NO_TRANSFORMS;
	}

	@Override
	public ItemOverrides getOverrides()
	{
		return ItemOverrides.EMPTY;
	}
}
