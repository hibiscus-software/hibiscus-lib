# Minecraft versions

One branch, one `src/` tree, a jar for each supported Minecraft version. [Stonecutter](https://stonecutter.kikugie.dev/)
builds each version from the same sources, and comments in the code switch the parts that differ between them.

| Minecraft | NeoForge built against | Loads on | JEI |
|---|---|---|---|
| 26.3 | 26.3.0.84 | 26.3.0.0-beta and later | 31.8.0.53 |
| 26.4 | 26.4.0.4-beta | 26.4.0.0-beta and later | 32.2.0.2 |

## How it's laid out

- `stonecutter.json` lists the versions, and `vcs`, the one the committed code is written for (26.3).
- `stonecutter.gradle` is the root project's build script. It holds the **active** version: the one `src/` is
  currently written for, which your IDE compiles and runs.
- Each version is a subproject, `:26.3` and `:26.4`, in `versions/<minecraft_version>/`. Its `gradle.properties` sets
  `minecraft_version`, `minecraft_version_range`, `neo_version`, `neo_version_range`, `neo_version_floor` and
  `jei_version`; everything else is in the root `gradle.properties`.
- `build.gradle` is the build script for every version subproject. The active version compiles `src/` as it is; the
  others compile a copy that Stonecutter writes to `versions/<v>/build/generated/stonecutter/`, with the comments
  switched for that version.
- Jars land in `versions/<v>/build/libs/`, dev runs in `run/<v>/<run>/` (screenshots in
  `run/<v>/screenshotClient/screenshots/`).

## Everyday commands

```sh
./gradlew build runGameTestServer           # every version
./gradlew :26.4:build :26.4:runGameTestServer   # one version
./gradlew :26.4:runClient                   # a dev client on 26.4
./gradlew :26.4:runScreenshotClient         # GUI screenshots on 26.4
./gradlew "Set active project to 26.4"      # switch src/ (and your IDE) to 26.4
./gradlew "Reset active project"            # back to 26.3; do this before committing
```

Commit only with 26.3 active. Switching rewrites the comments in `src/`, so a commit made with 26.4 active would
show every version-specific line as changed. `git diff` after a reset should show only your own changes.

## Writing version-specific code

The comments are Stonecutter's. Code for the version that isn't active sits inside a `/* */` comment, which
Stonecutter adds and removes when you switch:

```java
//? if >=26.4 {
/*box.extractRenderState(graphics);
*///?} else {
box.extractRenderState(graphics, mouseX, mouseY, a);
//?}
```

One line (an import, an annotation) can go without braces:

```java
//? if <26.4
@Override
protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
```

Write the 26.3 branch live and the 26.4 one commented, as above, since 26.3 is the committed version. Then run
"Set active project to 26.4", check it compiles and behaves, and reset.

Keep the conditions few and in the toolkit's base classes, so that code built on the toolkit (Hibiscus Teams,
Hibiscus Quests and the rest of this repository) is the same on every version:

- **Render methods.** 26.4 dropped `mouseX`, `mouseY` and the partial tick from `extractRenderState`,
  `extractWidgetRenderState`, `extractContents` and `extractScrollbar`; they're read from `graphics` instead. Each
  class that overrides one from vanilla keeps the 26.3 signature on every version, and on 26.4 adds a small override of
  the new one that passes `graphics.mouseX()`, `graphics.mouseY()` and `graphics.partialTicks()` on. Subclasses of
  `HibiscusWidget`, `HibiscusButton`, `Panel`, `Popup`, `BaseScreen` and the rest override the same method on both
  versions.
- **Hiding the mouse.** 26.3 passed `-1, -1` to draw something as not hovered (the screen under a popup, children
  scrolled out of a `ScrollPanel`); 26.4 does it with `graphics.extractWithoutMouse(() -> ...)`.
- **Renamed members.** `HibiscusWidget`, `HibiscusButton` and `SidebarButton` have 26.4's `isHighlighted()`,
  `isVisible()` and `setVisible(...)` on 26.3 too (`isHoveredOrFocused()` and the public `visible` field there).
- **Others.** `RenderPipelines.GUI_TEXTURED` is `GuiPipeline.TEXTURED` from 26.4, `FormattedText.visit(consumer,
  style)` is `visitUnbounded`, `KeyEvent` takes a `repeat` flag, and LWJGL's GLFW is gone (26.4 uses SDL).
- Prefer code that compiles on both when there is some: `Math.clamp` instead of `Mth.clamp` (gone in 26.4), for
  example. `Math.clamp` throws when the minimum is above the maximum, which `Mth.clamp` didn't, so guard the bounds.

When unsure what a version calls something, grep its decompiled sources in
`versions/<v>/build/neoForm/neoFormJoined<v>-1/steps/transformSource/transformed/`.

## Checking the oldest NeoForge

Each version's jar declares every NeoForge build from its first beta (`neo_version_range`) while compiling against
`neo_version`. CI runs the already compiled classes on each version's `neo_version_floor`, in a fresh Minecraft
workspace and without the build cache (otherwise the workspace for `neo_version` comes back, and the run fails with a
NoClassDefFoundError):

```sh
rm -rf versions/*/build/neoForm
./gradlew runGameTestServer -x compileJava -x compileApiJava -Pneo_floor -Pno_jei --no-configuration-cache --no-build-cache
```

Add `runScreenshotClient` for GUI changes. Run a plain build afterwards to bring the normal workspaces back.

## Adding a Minecraft version

1. Add it to `versions` in `stonecutter.json`, and give it a `versions/<v>/gradle.properties` (copy the newest one,
   then set the Minecraft, NeoForge and JEI versions).
2. `./gradlew :<v>:compileJava :<v>:compileScreenshotsJava` shows what changed. Fix each difference with a condition,
   or with code that works on every version, as above.
3. `./gradlew build runGameTestServer`, the oldest-NeoForge check, and `runScreenshotClient` on the new version: look
   over the screenshots against an older version's.
4. Add the version to the table at the top, the README, CHANGELOG.md, and check CurseForge knows the game version.
5. Hibiscus Teams and Hibiscus Quests depend on Hibiscus Lib's jar for the same Minecraft version, so they need a
   build for it too.

To drop a version, take it out of `stonecutter.json`, delete its `versions/<v>/` directory, and remove the conditions
only it needed.
