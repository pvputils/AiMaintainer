# AiMaintainer

Each branch targets one Minecraft release. Use 26.3, 26.2 or 1.21.4.
Build from the repository root with JDK 25 and the supplied Gradle wrapper.

    .\gradlew.bat build

On Linux or macOS run ./gradlew build. The composite runs each mod's build
and configuration checks before creating mods/bundle/build/libs/AiMaintainer-<minecraft>.jar.
Install only the matching bundle and Fabric API in the Fabric client mods folder.
Remove duplicate standalone copies first. Each nested mod keeps its own
identifier, settings, assets and license. Individual jars are in each mod's build/libs.

Launch a development client with all four HUD mods from the repository root.

    .\gradlew.bat :bundle:runClient

On Linux or macOS use `./gradlew :bundle:runClient`. The bundle client stores
worlds and configuration in `mods/bundle/run`. Gradle supplies the four HUD
mods and Fabric API, so leave those jars out of the run directory's `mods` folder.

In IntelliJ IDEA, import the root Gradle build and select the shared
**Minecraft Client** configuration for the bundle. It uses the same run directory.
You can also run `:bundle:runClient` from IntelliJ's Gradle tool window.

Build the bundle directly with `.\gradlew.bat :bundle:build`. To build or launch a single mod, use
its own tasks. For example

    .\gradlew.bat :DirectionHUD-fabric:build
    .\gradlew.bat :DirectionHUD-fabric:runClient

Apply shared fixes to each supported branch and run the root build on each.
For new releases branch from the closest version, update all four gradle.properties
files and check fabric.mod.json requirements and mixins. Smoke-test all four
overlays, settings persistence and toggles in a world before release.
