// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.compat;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import tschipp.buildersbag.config.BuiltCategory;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.config.ConfigLoader;
import tschipp.buildersbag.config.PropertyData;
import tschipp.buildersbag.config.annotations.Property;
import tschipp.buildersbag.platform.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ClothConfigCompat
{
	private ClothConfigCompat()
	{
	}

	public static Screen getConfigScreen(Screen parent)
	{
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable("buildersbag.config.title"))
				.setSavingRunnable(() -> ConfigLoader.CONFIGS.forEach(Platform.INSTANCE::saveConfig));

		for (BuiltConfig config : ConfigLoader.CONFIGS)
		{
			ConfigCategory tab = builder.getOrCreateCategory(Component.translatable(config.translation));
			entries(config, builder.entryBuilder()).forEach(tab::addEntry);
		}

		return builder.build();
	}

	@SuppressWarnings("rawtypes")
	private static List<AbstractConfigListEntry> entries(BuiltCategory category, ConfigEntryBuilder builder)
	{
		List<AbstractConfigListEntry> entries = new ArrayList<>();
		for (BuiltCategory child : category.categories)
		{
			Component title = Component.translatable(child.translation);
			entries.add(builder.startSubCategory(title, entries(child, builder)).build());
		}
		for (PropertyData property : category.properties)
			entries.add(entry(property, builder));
		return entries;
	}

	@SuppressWarnings("unchecked")
	private static AbstractConfigListEntry<?> entry(PropertyData property, ConfigEntryBuilder builder)
	{
		Property data = property.getData();
		Component name = Component.translatable("buildersbag.config." + property.getId());
		Component description = Component.literal(data.description());

		return switch (data.type())
		{
			case BOOLEAN -> builder.startBooleanToggle(name, (boolean) property.get())
					.setTooltip(description)
					.setDefaultValue((boolean) property.getDefault())
					.setSaveConsumer(property::set)
					.build();
			case INT -> builder.startIntField(name, (int) property.get())
					.setTooltip(description)
					.setDefaultValue((int) property.getDefault())
					.setMin(data.min())
					.setMax(data.max())
					.setSaveConsumer(property::set)
					.build();
			case DOUBLE -> builder.startDoubleField(name, (double) property.get())
					.setTooltip(description)
					.setDefaultValue((double) property.getDefault())
					.setMin(data.minD())
					.setMax(data.maxD())
					.setSaveConsumer(property::set)
					.build();
			case STRING_ARRAY -> builder.startStrList(name, (List<String>) property.get())
					.setTooltip(description)
					.setInsertInFront(true)
					.setDefaultValue((List<String>) property.getDefault())
					.setCellErrorSupplier(value -> value.matches(data.validationRegex()) ? Optional.empty()
							: Optional.of(Component.literal("Invalid Format")))
					.setSaveConsumer(property::set)
					.build();
			case CATEGORY -> throw new IllegalArgumentException(property.getId() + " is a category");
		};
	}
}
