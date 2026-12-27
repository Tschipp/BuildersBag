// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.config.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;
import tschipp.buildersbag.Constants;
import tschipp.buildersbag.config.BuiltCategory;
import tschipp.buildersbag.config.BuiltConfig;
import tschipp.buildersbag.config.PropertyData;
import tschipp.buildersbag.config.annotations.Property;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Entries starting with {@code //} are comments. */
public final class ConfigLoaderImpl
{
	private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

	private ConfigLoaderImpl()
	{
	}

	/** Writes the file again afterwards, so missing and invalid settings get their default. */
	public static void load(BuiltConfig config)
	{
		Path file = file(config);
		try
		{
			if (Files.exists(file))
				read(file, config);
			write(file, config);
		}
		catch (IOException e)
		{
			Constants.LOG.error("Failed to load config file {}", file, e);
		}
	}

	public static void save(BuiltConfig config)
	{
		Path file = file(config);
		try
		{
			write(file, config);
		}
		catch (IOException e)
		{
			Constants.LOG.error("Failed to save config file {}", file, e);
		}
	}

	private static Path file(BuiltConfig config)
	{
		return FabricLoader.getInstance().getConfigDir().resolve(config.fileName + ".json");
	}

	private static void read(Path file, BuiltConfig config) throws IOException
	{
		try
		{
			// Not readString, which fails on files that aren't UTF-8.
			String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			JsonObject json = GSON.fromJson(content, JsonObject.class);
			if (json != null)
				read(json, config);
		}
		catch (JsonParseException e)
		{
			Path backup = file.resolveSibling(file.getFileName() + ".broken");
			Constants.LOG.error("Config file {} is malformed and was reset. The broken file is now {}", file, backup, e);
			Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static void read(JsonObject json, BuiltCategory category)
	{
		for (PropertyData property : category.properties)
		{
			Object value = value(json.get(property.getId()), property.getData());
			if (value != null)
				property.set(value);
		}

		for (BuiltCategory child : category.categories)
			if (json.get(child.name) instanceof JsonObject childJson)
				read(childJson, child);
	}

	private static @Nullable Object value(@Nullable JsonElement json, Property allowed)
	{
		if (json instanceof JsonArray list)
			return switch (allowed.type())
			{
				case STRING_ARRAY -> list.asList().stream()
						.filter(element -> element instanceof JsonPrimitive primitive && primitive.isString())
						.map(JsonElement::getAsString)
						.toList();
				default -> null;
			};

		if (!(json instanceof JsonPrimitive primitive))
			return null;

		return switch (allowed.type())
		{
			case BOOLEAN -> primitive.isBoolean() ? primitive.getAsBoolean() : null;
			case INT -> primitive.isNumber() && inRange(primitive.getAsInt(), allowed.min(), allowed.max())
					? primitive.getAsInt() : null;
			case DOUBLE -> primitive.isNumber() && inRange(primitive.getAsDouble(), allowed.minD(), allowed.maxD())
					? primitive.getAsDouble() : null;
			default -> null;
		};
	}

	private static boolean inRange(double value, double min, double max)
	{
		return value >= min && value <= max;
	}

	private static void write(Path file, BuiltConfig config) throws IOException
	{
		Files.createDirectories(file.getParent());
		Files.writeString(file, GSON.toJson(toJson(config)));
	}

	private static JsonObject toJson(BuiltCategory category)
	{
		JsonObject json = new JsonObject();
		if (category.description != null)
			json.addProperty("//" + category.name, category.description);

		for (PropertyData property : category.properties)
		{
			json.addProperty("//" + property.getId(), property.getData().description());
			json.add(property.getId(), GSON.toJsonTree(property.get()));
		}

		for (BuiltCategory child : category.categories)
			json.add(child.name, toJson(child));
		return json;
	}
}
