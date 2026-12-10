# Hibiscus Lib

The shared library every Hibiscus mod builds on (NeoForge, Minecraft 26.3 and 26.4, Java 25): the inventory button
bar, the GUI toolkit and theme, config/network/SNBT/permission/profile helpers, and the Teams API with its solo-team
fallback.
Hibiscus Teams (`hibiscusteams`) implements the Teams API; Hibiscus Quests (`hibiscusquests`) stores progress per team
through it. Design public pieces for those two consumers.

- Clean room: FTB Library (https://github.com/FTBTeam/FTB-Library) is a behavioural reference only. Never copy its
  code, textures or lang text.
- Package `software.hibiscus.hibiscuslib`. The Teams API lives in its own source set, `src/api/java`
  (`software.hibiscus.hibiscuslib.api`), which can't see the mod's internals; it is also published alone as
  `hibiscuslib-api`. Once 1.0 ships, keep it backwards compatible: add default methods, never change signatures, and
  raise `HibiscusLibApi.API_VERSION` (see docs/API.md).
- Server-authoritative: every mutation goes client → payload → validated on the server (permission, rank, rate
  limit) → saved → synced. Clients never trust their own state for permission checks.
- Dedicated servers: no client classes on the server. Client code lives under `client/` and is only reached from
  `HibiscusLibClient` (`@Mod(dist = Dist.CLIENT)`) or behind `Dist.CLIENT` checks.
- Every user-facing string goes through `assets/hibiscuslib/lang/en_us.json`.
- Comments: a short comment above each class and non-obvious method saying what it's for, as in the code already.
- GUI style: the default theme is flat fills and 1 px bevels, no gradients or noise. Sprites come from
  `tools/gui_sprite_gen.py` (regenerate rather than hand-edit); its colours match
  `assets/hibiscuslib/hibiscus_theme/default.json`, so change both together.
- Minecraft versions: one `src/` tree builds every version in `stonecutter.json` with Stonecutter (docs/VERSIONS.md).
  Each version is a subproject, `:26.3` / `:26.4` in `versions/<v>/`, whose `gradle.properties` has its Minecraft,
  NeoForge and JEI versions; `build.gradle` is shared. Code that differs goes in `//? if >=26.4 {` ... `//?} else {`
  ... `//?}` comments, with the inactive branch inside `/* */`. Commit with 26.3 (the vcs version) active: run
  `./gradlew "Reset active project"` before committing if you switched. Keep conditions in the toolkit's base classes
  so subclasses stay the same on every version (VERSIONS.md lists the patterns), and prefer code that compiles on all
  versions. Check every change on every version: `./gradlew :26.4:compileJava` etc.
- Names: `Identifier` (not ResourceLocation), `GuiGraphicsExtractor` with `extractRenderState` /
  `extractBackground`, `MouseButtonEvent` / `KeyEvent`, `minecraft.gui.setScreen(...)` / `minecraft.gui.screen()`,
  `InputConstants.MOUSE_BUTTON_LEFT` (= 1) and `MOUSE_BUTTON_RIGHT` (= 3). 26.4 reads the mouse from `graphics` rather
  than render-method parameters, and has no GLFW (SDL instead). When unsure, grep a version's decompiled sources
  (`versions/<v>/build/neoForm/neoFormJoined<v>-1/steps/transformSource/transformed/`) or Arcforge.
- NeoForge range: each jar declares every build of its Minecraft version from the first beta (`neo_version_range`)
  while compiling against `neo_version`. To check the oldest (`neo_version_floor`), run the already compiled classes on
  it in a fresh Minecraft workspace: `rm -rf versions/*/build/neoForm` then `./gradlew runGameTestServer -x compileJava
  -x compileApiJava -Pneo_floor -Pno_jei --no-configuration-cache --no-build-cache` (add `runScreenshotClient` for GUI
  changes). Without the fresh workspace, or with the build cache on, the one made for `neo_version` comes back and
  the run fails with a NoClassDefFoundError. Something that differs between builds is looked up by name, as Encoded
  Logistics does for `ModConfig.Type.LOCAL`.
- Tests: `./gradlew build runGameTestServer` (every version). Gametests live in `gametest/` and are registered in
  `HibiscusLibGameTests`.
- GUI checks: `./gradlew runScreenshotClient` (source set `src/screenshots`, never in a jar) opens a flat creative
  world, screenshots the button bar, edit screen and widget gallery at GUI scales 1-4 into
  `run/<v>/screenshotClient/screenshots/`, and quits, on each version. Look at them after any GUI change; the README's
  images come from there (`docs/images/`).
- Item stacks can't be made during mod construction or client setup (data components aren't bound yet): give icons a
  supplier and make the stack on first use.
- Changes go under `## [Unreleased]` in CHANGELOG.md as they're made.
- Consumers: docs/DEPENDING.md has the Gradle setup (GitHub Packages, includeBuild, mavenLocal); docs/API.md the
  Teams API and toolkit. Keep both current when public pieces change.
- Releasing: follow docs/RELEASING.md. A pushed `v<mod_version>` tag (e.g. `v1.5.0`) runs
  `.github/workflows/release.yml`, which builds every Minecraft version and publishes each one's mod and API jars
  (`<version>+<minecraft_version>`) on GitHub, to GitHub Packages, and uploads the mod jars to CurseForge.
