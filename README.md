
# Builder's Bag [![](http://cf.way2muchnoise.eu/builders-bag.svg)](https://minecraft.curseforge.com/projects/builders-bag) [![](http://cf.way2muchnoise.eu/versions/builders-bag.svg)](https://minecraft.curseforge.com/projects/builders-bag)

To use Builder's Bag in your projects, include this in your build.gradle:
```
repositories {
	maven {
		url "https://maven.blamejared.com/"
	}
}

dependencies {
	// NeoForge
	compileOnly "tschipp.buildersbag:buildersbag-neoforge-MCVERSION:MODVERSION"
	// Fabric
	modCompileOnly("tschipp.buildersbag:buildersbag-fabric-MCVERSION:MODVERSION") { transitive = false }
	// Common code of a multiloader mod
	compileOnly "tschipp.buildersbag:buildersbag-common-MCVERSION:MODVERSION"
}
```
Keep the line you need, and replace `MCVERSION` and `MODVERSION` with the appropriate versions, like `1.21.1` and `2.0.0`.
The API is in the package `tschipp.buildersbag.api`.

## Add-ons

The mods in `addons/` are built and tested together with the bag, but released on their own. They use only the
package `tschipp.buildersbag.api`, like any other mod would.

- `furnace` has code, so it's split into `common`, `fabric` and `neoforge` like the bag itself.
- `projecte` has code too, but ProjectE is only on NeoForge, so `neoforge` is its only project.
- `shulkerbox` is only JSON. It's a single project, and its jar runs on both loaders.

To add another one:
1. Copy the folder of the one that fits, and change the names in its `gradle.properties`, its resources and its code.
2. List its projects in `settings.gradle`.
3. List it in `neoforge/build.gradle` (`addons`) and `fabric/build.gradle` (`localRuntime`), so the dev runs load it.
   To play without any, set `dev_addons=false` in `gradle.properties`.

To release a mod, set its `version`, add a section for it to its own `CHANGELOG.md`, and push its tag: `v2.0.0` for the
bag, `furnace-v1.0.0`, `projecte-v1.0.0` or `shulkerbox-v1.0.0` for the add-ons. The start of the tag is
`release_tag_prefix` in its `gradle.properties`.
