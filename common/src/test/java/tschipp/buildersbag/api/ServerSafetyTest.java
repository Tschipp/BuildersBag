// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerSafetyTest
{
	private static final List<String> CLIENT_PACKAGES = List.of("net/minecraft/client/", "com/mojang/blaze3d/",
			"tschipp/buildersbag/client/", "tschipp/buildersbag/api/client/");

	@Test
	@DisplayName("The api and the modules mention no client class, so a dedicated server can load them")
	void noClientClasses() throws IOException, URISyntaxException
	{
		Path mod = Path.of(BagModule.class.getProtectionDomain().getCodeSource().getLocation().toURI())
				.resolve("tschipp/buildersbag");
		Path client = mod.resolve("api/client");
		assertTrue(mentionsClient(client.resolve("ModuleRenderer.class")), "the check itself has to work");

		for (String directory : List.of("api", "module"))
			try (Stream<Path> files = Files.walk(mod.resolve(directory)))
			{
				List<Path> classes = files.filter(file -> file.toString().endsWith(".class"))
						.filter(file -> !file.startsWith(client)).toList();
				assertFalse(classes.isEmpty(), "no classes in " + directory);
				for (Path file : classes)
					assertFalse(mentionsClient(file), file + " mentions a client class");
			}
	}

	private static boolean mentionsClient(Path file) throws IOException
	{
		String contents = Files.readString(file, StandardCharsets.ISO_8859_1);
		return CLIENT_PACKAGES.stream().anyMatch(contents::contains);
	}
}
