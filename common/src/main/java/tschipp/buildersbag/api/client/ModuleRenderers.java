// Copyright (C) 2026 Tschipp. SPDX-License-Identifier: LGPL-3.0-or-later

package tschipp.buildersbag.api.client;

import org.jetbrains.annotations.ApiStatus;
import tschipp.buildersbag.api.BagModule;
import tschipp.buildersbag.api.BagModuleType;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

public final class ModuleRenderers
{
	private static final ModuleRenderer<BagModule> DEFAULT = new ModuleRenderer<>()
	{
	};

	private static final List<Registration<?>> REGISTRATIONS = new CopyOnWriteArrayList<>();

	private ModuleRenderers()
	{
	}

	public static <T extends BagModule> void register(Supplier<BagModuleType<T>> type, ModuleRenderer<? super T> renderer)
	{
		REGISTRATIONS.add(new Registration<>(type, renderer));
	}

	@ApiStatus.Internal
	@SuppressWarnings("unchecked")
	public static ModuleRenderer<BagModule> of(BagModule module)
	{
		ModuleRenderer<?> renderer = DEFAULT;
		for (Registration<?> registration : REGISTRATIONS)
			if (registration.type.get() == module.type())
				renderer = registration.renderer;
		return (ModuleRenderer<BagModule>) renderer;
	}

	private record Registration<T extends BagModule>(Supplier<BagModuleType<T>> type, ModuleRenderer<? super T> renderer)
	{
	}
}
