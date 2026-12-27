// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BuiltCategory
{
	public final List<PropertyData> properties = new ArrayList<>();
	public final List<BuiltCategory> categories = new ArrayList<>();

	public final @Nullable String description;
	public final String name;
	public final String translation;

	public BuiltCategory(@Nullable String description, String name, String translation)
	{
		this.description = description;
		this.name = name;
		this.translation = translation;
	}
}
